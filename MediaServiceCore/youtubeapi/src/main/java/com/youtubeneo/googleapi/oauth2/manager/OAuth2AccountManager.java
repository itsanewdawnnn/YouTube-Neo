package com.youtubeneo.googleapi.oauth2.manager;

import androidx.annotation.Nullable;

import com.youtubeneo.googleapi.oauth2.OAuth2Service;
import com.youtubeneo.googlecommon.common.helpers.RetrofitOkHttpHelper;
import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount;
import com.youtubeneo.mediaserviceinterfaces.oauth.Account;
import com.youtubeneo.sharedutils.helpers.Helpers;
import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.sharedutils.prefs.GlobalPreferences;
import com.youtubeneo.sharedutils.rx.RxHelper;
import com.youtubeneo.youtubeapi.auth.V2.GoogleAuthorizationService;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class OAuth2AccountManager extends OAuth2AccountManagerBase {
    private static final String TAG = OAuth2AccountManager.class.getSimpleName();
    private static final long UNAUTHORIZED_REFRESH_INTERVAL_MS = 60L * 1_000L;
    private static OAuth2AccountManager sInstance;
    private final OAuth2Service mOAuth2Service;
    private Runnable mOnChange;
    private long mLastUnauthorizedRefreshMs;
    /**
     * Fix ConcurrentModificationException when using {@link #getSelectedAccount()}
     */
    private final List<Account> mAccounts = new CopyOnWriteArrayList<Account>() {
        @Override
        public boolean add(Account account) {
            if (account == null) {
                return false;
            }

            merge(account);

            // Don't remove these lines or you won't be able to enter to the account.
            while (contains(account)) {
                remove(account);
            }

            return super.add(account);
        }

        private void merge(Account account) {
            int index = indexOf(account);

            if (index != -1) {
                Account matched = get(index);
                ((YouTubeAccount) account).merge(matched);
                remove(matched);
            }
        }
    };

    private OAuth2AccountManager() {
        mOAuth2Service = OAuth2Service.instance();

        GlobalPreferences.setOnInit(() -> {
            init();
            try {
                updateAuthHeadersIfNeeded();
            } catch (Exception e) {
                // Host not found
                e.printStackTrace();
            }
        });
    }

    public static OAuth2AccountManager instance() {
        if (sInstance == null) {
            sInstance = new OAuth2AccountManager();
        }

        return sInstance;
    }

    public List<Account> getAccounts() {
        return mAccounts;
    }

    public void signInWithAccessToken(String accessToken, long expiresAtMs) {
        if (accessToken == null || accessToken.isEmpty()) {
            throw new IllegalArgumentException("Missing Google access token");
        }

        YouTubeAccount account = YouTubeAccount.fromToken(null);
        account.setAccessToken(accessToken, expiresAtMs);
        addAccount(account);
    }

    private void addAccount(Account newAccount) {
        if (newAccount.isSelected()) {
            for (Account account : mAccounts) {
                ((YouTubeAccount) account).setSelected(false);
            }
        }

        mAccounts.add(newAccount);

        persistAccounts();
    }

    public void selectAccount(Account newAccount) {
        if (Helpers.equals(newAccount, getSelectedAccount())) {
            return;
        }

        for (Account account : mAccounts) {
            ((YouTubeAccount) account).setSelected(newAccount != null && newAccount.equals(account));
        }

        persistAccounts();
    }

    public void removeAccount(Account account) {
        if (account != null && mAccounts.contains(account)) {
            mAccounts.remove(account);
            persistAccounts();
        }
    }

    @Override
    public Account getSelectedAccount() {
        for (Account account : mAccounts) {
            if (account != null && account.isSelected()) {
                return account;
            }
        }

        return null;
    }

    private void persistAccounts() {
        setAccountManagerData(Helpers.mergeArray(mAccounts.toArray()));

        invalidateCache();

        if (mOnChange != null) {
            // Fix sign in bug
            RxHelper.runUser(mOnChange);
        }
    }

    private void restoreAccounts() {
        String data = getAccountManagerData();

        if (data != null) {
            String[] split = Helpers.splitArray(data);
            mAccounts.clear();

            for (String spec : split) {
                mAccounts.add(YouTubeAccount.from(spec));
            }
        }

        if (mOnChange != null) {
            mOnChange.run();
        }
    }

    private void setAccountManagerData(String data) {
        // We don't have context, so can't create instance here.
        // Let's hope someone already created one for us.
        if (GlobalPreferences.sInstance == null) {
            Log.e(TAG, "GlobalPreferences is null!");
            return;
        }

        GlobalPreferences.sInstance.setOAuth2AccountData(data);
    }

    private String getAccountManagerData() {
        // We don't have context, so can't create instance here.
        // Let's hope someone already created one for us.
        if (GlobalPreferences.sInstance == null) {
            Log.e(TAG, "GlobalPreferences is null!");
            return null;
        }

        return GlobalPreferences.sInstance.getOAuth2AccountData();
    }

    public void init() {
        restoreAccounts();
    }

    public void setOnChange(Runnable onChange) {
        mOnChange = onChange;
    }

    /**
     * Fix situations when there is no selected account<br/>
     * Mark first one as selected.
     */
    private void fixSelectedAccount() {
        if (mAccounts.isEmpty()) {
            return;
        }

        if (getSelectedAccount() == null) {
            selectAccount(mAccounts.get(0));
        }
    }

    @Override
    protected String createAuthorizationHeader(YouTubeAccount account) {
        long now = System.currentTimeMillis();
        if (account.hasFreshAccessToken(now)) {
            return "Bearer " + account.getAccessToken();
        }
        if (GlobalPreferences.sInstance == null) {
            Log.e(TAG, "GlobalPreferences is null!");
            return null;
        }
        if (account.isGoogleAuthorizationAccount()) {
            String previousToken = account.getAccessToken();
            String accessToken = GoogleAuthorizationService.requestDriveAccessTokenSilently(
                    GlobalPreferences.context(), 30L);
            if (accessToken != null && !accessToken.isEmpty() && !Helpers.equals(accessToken, previousToken)) {
                account.setAccessToken(accessToken, now + GoogleAuthorizationService.ACCESS_TOKEN_LIFETIME_MS);
                setAccountManagerData(Helpers.mergeArray(mAccounts.toArray()));
                return "Bearer " + accessToken;
            }
            if (previousToken != null && account.getAccessTokenExpiresAtMs() > now) {
                return "Bearer " + previousToken;
            }
            return null;
        }
        String refreshToken = account.getRefreshToken();
        if (refreshToken == null) {
            return null;
        }
        AccessToken token = mOAuth2Service.updateAccessToken(refreshToken);
        if (token == null || token.getAccessToken() == null) {
            return null;
        }
        String tokenType = token.getTokenType() != null ? token.getTokenType() : "Bearer";
        return tokenType + " " + token.getAccessToken();
    }

    @Nullable
    public synchronized String refreshAuthHeader(@Nullable String rejectedHeader) {
        if (rejectedHeader == null) {
            return null;
        }
        Account selected = getSelectedAccount();
        if (!(selected instanceof YouTubeAccount)) {
            return null;
        }
        YouTubeAccount account = (YouTubeAccount) selected;
        long nowMs = System.currentTimeMillis();
        if (!account.isGoogleAuthorizationAccount()) {
            if (nowMs - mLastUnauthorizedRefreshMs < UNAUTHORIZED_REFRESH_INTERVAL_MS) {
                return null;
            }
            mLastUnauthorizedRefreshMs = nowMs;
            invalidateCache();
            checkAuth();
            return RetrofitOkHttpHelper.getAuthHeaders().get("Authorization");
        }
        String currentHeader = "Bearer " + account.getAccessToken();
        if (!Helpers.equals(currentHeader, rejectedHeader)) {
            return Helpers.equals(RetrofitOkHttpHelper.getAuthHeaders().get("Authorization"), currentHeader)
                    ? currentHeader : null;
        }
        if (nowMs - mLastUnauthorizedRefreshMs < UNAUTHORIZED_REFRESH_INTERVAL_MS) {
            return null;
        }
        mLastUnauthorizedRefreshMs = nowMs;
        String rejectedToken = GoogleAuthorizationService.extractBearerToken(rejectedHeader);
        GoogleAuthorizationService.clearCachedToken(GlobalPreferences.context(), rejectedToken);
        String accessToken = GoogleAuthorizationService.requestDriveAccessTokenSilently(
                GlobalPreferences.context(), 30L);
        if (accessToken == null || accessToken.isEmpty()
                || Helpers.equals(accessToken, account.getAccessToken())) {
            return null;
        }
        account.setAccessToken(accessToken, nowMs + GoogleAuthorizationService.ACCESS_TOKEN_LIFETIME_MS);
        setAccountManagerData(Helpers.mergeArray(mAccounts.toArray()));
        String refreshedHeader = "Bearer " + accessToken;
        setAuthorizationHeader(refreshedHeader);
        return refreshedHeader;
    }
}
