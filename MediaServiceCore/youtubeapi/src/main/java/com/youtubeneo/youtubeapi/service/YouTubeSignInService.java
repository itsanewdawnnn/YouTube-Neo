package com.youtubeneo.youtubeapi.service;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.youtubeneo.mediaserviceinterfaces.SignInService;
import com.youtubeneo.mediaserviceinterfaces.oauth.Account;
import com.youtubeneo.sharedutils.helpers.Helpers;
import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.sharedutils.prefs.GlobalPreferences;
import com.youtubeneo.youtubeapi.auth.V2.AuthService;
import com.youtubeneo.youtubeapi.auth.V2.GoogleAuthorizationService;
import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.common.models.auth.AuthHeader;
import com.youtubeneo.googlecommon.common.helpers.RetrofitOkHttpHelper;
import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount;
import com.youtubeneo.youtubeapi.service.internal.KeptTokens;
import com.youtubeneo.youtubeapi.service.internal.YouTubeAccountManager;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class YouTubeSignInService implements SignInService {
    private static final String TAG = YouTubeSignInService.class.getSimpleName();
    private static YouTubeSignInService sInstance;
    private final YouTubeAccountManager mAccountManager;
    private volatile AuthHeader mAuthHeader;
    private boolean mPendingAuthorizationSignIn;
    private long mLastUnauthorizedRefreshMs;
    private String mLastUnauthorizedRejectedHeader;
    private final AtomicBoolean mSilentRefreshInFlight = new AtomicBoolean(false);

    private YouTubeSignInService() {
        mAccountManager = YouTubeAccountManager.instance(this);

        GlobalPreferences.setOnInit(() -> {
            mAccountManager.init();
            try {
                updateAuthHeadersIfNeeded();
            } catch (Exception e) {
                // Host not found
                e.printStackTrace();
            }
        });
    }

    public static synchronized YouTubeSignInService instance() {
        if (sInstance == null) {
            sInstance = new YouTubeSignInService();
        }

        return sInstance;
    }

    /**
     * Completes sign-in with the refresh token returned by the OAuth device-code flow. Loads the
     * Google account's YouTube channels and stores a durable session that refreshes itself.
     */
    public void signInWithRefreshToken(String refreshToken) {
        mAccountManager.signInWithRefreshToken(refreshToken);
    }

    /** Uses the freshly returned access token for the account-list request during sign-in. */
    public synchronized void beginAuthorizationSignIn(String accessToken, long expiresAtMs) {
        long nowMs = System.currentTimeMillis();
        mPendingAuthorizationSignIn = true;
        mAuthHeader = new AuthHeader("Bearer " + accessToken, nowMs, expiresAtMs);
        syncWithRetrofit();
        Log.i(TAG, "Sign-in authorization header ready=%s",
                RetrofitOkHttpHelper.getAuthHeaders().containsKey("Authorization"));
    }

    public void checkAuth() {
        updateAuthHeadersIfNeeded();
    }

    private synchronized void updateAuthHeadersIfNeeded() {
        if (mAuthHeader != null && mAuthHeader.isFresh()
                && Helpers.equals(mAuthHeader.header, RetrofitOkHttpHelper.getAuthHeaders().get("Authorization"))) {
            return;
        }

        updateAuthHeaders();
    }

    private void updateAuthHeaders() {
        updateAuthHeaders(false);
    }

    private void updateAuthHeaders(boolean forceRefresh) {
        Account account = mAccountManager.getSelectedAccount();
        YouTubeAccount googleAccount = account instanceof YouTubeAccount ? (YouTubeAccount) account : null;

        // New plug-and-play Google sign-in (AuthorizationClient): the account has a short-lived
        // Google access token instead of a refresh token. Rebuild its header and ask Google for a
        // new token silently when it gets old (off the main thread only, to avoid deadlock).
        if (googleAccount != null && googleAccount.isGoogleAuthorizationAccount()) {
            updateAuthorizationAccountHeaders(googleAccount, forceRefresh);
            return;
        }

        String refreshToken = googleAccount != null ? googleAccount.getRefreshToken() : null;

        // Reuse a fresh access token kept from the previous process (encrypted at rest) to avoid
        // a mandatory network refresh at startup, so a signed-in session also works offline.
        mAuthHeader = forceRefresh ? null : loadKeptAuthHeader(refreshToken);

        if (mAuthHeader == null) {
            // get or create authorization on fly
            try {
                AccessToken token = obtainAccessToken(refreshToken);
                if (token != null && token.getError() != null) {
                    Log.e(TAG, "Access token refresh failed: %s", token.getError());
                }
                mAuthHeader = token != null && token.getError() == null
                        ? AuthHeader.from(token, System.currentTimeMillis()) : null;
            } catch (RuntimeException e) {
                // Invalid/revoked refresh tokens and temporary network failures must not crash the
                // app. Drop the stale header so the next checkAuth() retries instead of reusing an
                // expired token for up to an hour.
                Log.e(TAG, "Access token refresh failed: %s", e.getMessage());
                mAuthHeader = null;
                if (isInvalidRefreshToken(e)) {
                    // Google revoked/expired the refresh token: this session can't be recovered.
                    // Remove its accounts so the UI asks the user to sign in again instead of
                    // silently browsing as an anonymous user while still showing a profile.
                    removeAccountsWithRefreshToken(refreshToken);
                }
            }
        }

        if (mAuthHeader != null && refreshToken != null) {
            storeKeptAuthHeader(refreshToken, mAuthHeader);
        }

        syncWithRetrofit();
        if (mAuthHeader != null && !forceRefresh) {
            try {
                mAccountManager.syncStorage();
            } catch (RuntimeException e) {
                Log.e(TAG, "Account sync failed: %s", e.getMessage());
            }
        }
    }

    private void updateAuthorizationAccountHeaders(YouTubeAccount account, boolean forceRefresh) {
        long nowMs = System.currentTimeMillis();
        String previousToken = account.getAccessToken();
        mAuthHeader = forceRefresh ? null : authHeaderFromStoredToken(account, nowMs);
        boolean refreshed = false;
        if (mAuthHeader == null) {
            String token = GoogleAuthorizationService.requestAccessTokenSilently(
                    GlobalPreferences.context(), 30L);
            boolean rejectedTokenReturned = forceRefresh
                    && Helpers.equals(token, previousToken);
            if (token != null && !token.isEmpty() && !rejectedTokenReturned) {
                long expiresAtMs = nowMs + GoogleAuthorizationService.ACCESS_TOKEN_LIFETIME_MS;
                account.setAccessToken(token, expiresAtMs);
                mAccountManager.updateSelectedAccessToken(token, expiresAtMs);
                mAuthHeader = new AuthHeader("Bearer " + token, nowMs, expiresAtMs);
                refreshed = true;
            } else if (forceRefresh && previousToken != null) {
                account.setAccessToken(previousToken, 0L);
                mAccountManager.updateSelectedAccessToken(previousToken, 0L);
            }
            Log.i(TAG, "Silent Google token refresh after rejection=%s", refreshed);
        }

        syncWithRetrofit();
        if (mAuthHeader != null && !forceRefresh && !refreshed) {
            try {
                mAccountManager.syncStorage();
            } catch (RuntimeException e) {
                Log.e(TAG, "Account sync failed: %s", e.getMessage());
            }
        }
    }

    @Nullable
    private static AuthHeader authHeaderFromStoredToken(YouTubeAccount account, long nowMs) {
        String token = account.getAccessToken();
        long expiresAtMs = account.getAccessTokenExpiresAtMs();
        if (token == null || token.isEmpty() || expiresAtMs <= nowMs) {
            return null;
        }
        return new AuthHeader("Bearer " + token, nowMs, expiresAtMs);
    }

    /** True when a signed-in account needs Google consent/refresh before more requests. */
    public boolean needsAuthorization() {
        Account account = mAccountManager.getSelectedAccount();
        if (!(account instanceof YouTubeAccount)) {
            return false;
        }
        YouTubeAccount googleAccount = (YouTubeAccount) account;
        if (!googleAccount.isGoogleAuthorizationAccount()) {
            return false;
        }
        return !googleAccount.hasFreshAccessToken(System.currentTimeMillis());
    }

    /**
     * Asks Google for a fresh access token without showing UI, then stores it for the selected
     * account. Runs safely off the main thread; returns false when the consent UI is needed.
     */
    public synchronized boolean refreshAccessTokenSilently() {
        Account account = mAccountManager.getSelectedAccount();
        if (!(account instanceof YouTubeAccount)) {
            return false;
        }
        YouTubeAccount googleAccount = (YouTubeAccount) account;
        if (!googleAccount.isGoogleAuthorizationAccount()) {
            return false;
        }
        if (!mSilentRefreshInFlight.compareAndSet(false, true)) {
            return false;
        }
        try {
            long nowMs = System.currentTimeMillis();
            String previousToken = googleAccount.getAccessToken();
            String token = GoogleAuthorizationService.requestAccessTokenSilently(
                    GlobalPreferences.context(), 30L);
            if (token == null || token.isEmpty() || Helpers.equals(token, previousToken)) {
                return false;
            }
            long expiresAtMs = nowMs + GoogleAuthorizationService.ACCESS_TOKEN_LIFETIME_MS;
            googleAccount.setAccessToken(token, expiresAtMs);
            mAccountManager.updateSelectedAccessToken(token, expiresAtMs);
            mAuthHeader = new AuthHeader("Bearer " + token, nowMs, expiresAtMs);
            syncWithRetrofit();
            return true;
        } finally {
            mSilentRefreshInFlight.set(false);
        }
    }

    /** Stores an access token returned by Google Play Services for the selected account. */
    public synchronized void applyAccessToken(@Nullable String accessToken, long expiresAtMs) {
        Account account = mAccountManager.getSelectedAccount();
        if (!(account instanceof YouTubeAccount) || accessToken == null || accessToken.isEmpty()) {
            return;
        }
        long nowMs = System.currentTimeMillis();
        YouTubeAccount googleAccount = (YouTubeAccount) account;
        googleAccount.setAccessToken(accessToken, expiresAtMs);
        mAccountManager.updateSelectedAccessToken(accessToken, expiresAtMs);
        mAuthHeader = new AuthHeader("Bearer " + accessToken, nowMs, expiresAtMs);
        syncWithRetrofit();
    }

    @Override
    public boolean isSigned() {
        // Condition created for the case when a device in offline mode.
        return mAccountManager.getSelectedAccount() != null;
    }

    @Override
    public List<Account> getAccounts() {
        return mAccountManager.getAccounts();
    }

    @Nullable
    @Override
    public Account getSelectedAccount() {
        return mAccountManager.getSelectedAccount();
    }

    public synchronized void invalidateCache() {
        mPendingAuthorizationSignIn = false;
        mAuthHeader = null;
        mLastUnauthorizedRejectedHeader = null;
        syncWithRetrofit();
        try {
            KeptTokens.clearStoredAuthHeader();
        } catch (RuntimeException e) {
            Log.e(TAG, "Can't clear kept auth header: %s", e.getMessage());
        }
    }

    @Nullable
    public synchronized String refreshAuthHeader(@Nullable String rejectedHeader) {
        if (rejectedHeader == null || mPendingAuthorizationSignIn) {
            return null;
        }
        try {
            KeptTokens.clearAuthHeader(rejectedHeader);
        } catch (RuntimeException e) {
            Log.e(TAG, "Can't clear rejected auth header: %s", e.getMessage());
        }
        if (mAuthHeader != null && mAuthHeader.isFresh()
                && !Helpers.equals(mAuthHeader.header, rejectedHeader)
                && Helpers.equals(rejectedHeader, mLastUnauthorizedRejectedHeader)
                && Helpers.equals(mAuthHeader.header, RetrofitOkHttpHelper.getAuthHeaders().get("Authorization"))) {
            return mAuthHeader.header;
        }
        Account selectedAccount = mAccountManager.getSelectedAccount();
        if (selectedAccount == null) {
            return null;
        }
        long nowMs = System.currentTimeMillis();
        if (nowMs - mLastUnauthorizedRefreshMs < AuthHeader.MIN_UNAUTHORIZED_INTERVAL_MS) {
            return null;
        }
        mLastUnauthorizedRefreshMs = nowMs;
        if (selectedAccount instanceof YouTubeAccount) {
            YouTubeAccount googleAccount = (YouTubeAccount) selectedAccount;
            if (googleAccount.isGoogleAuthorizationAccount()) {
                String rejectedToken = GoogleAuthorizationService.extractBearerToken(rejectedHeader);
                GoogleAuthorizationService.clearCachedToken(GlobalPreferences.context(), rejectedToken);
                Log.w(TAG, "Cleared rejected Google authorization token after HTTP 401");
            }
        }
        invalidateCache();
        mLastUnauthorizedRejectedHeader = rejectedHeader;
        updateAuthHeaders(true);
        return mAuthHeader != null ? mAuthHeader.header : null;
    }

    private AuthHeader loadKeptAuthHeader(String refreshToken) {
        if (refreshToken == null) {
            return null;
        }
        try {
            return KeptTokens.loadAuthHeader(refreshToken);
        } catch (RuntimeException e) {
            Log.e(TAG, "Can't load kept auth header: %s", e.getMessage());
            return null;
        }
    }

    private void storeKeptAuthHeader(String refreshToken, AuthHeader authHeader) {
        try {
            KeptTokens.storeAuthHeader(refreshToken, authHeader);
        } catch (RuntimeException e) {
            Log.e(TAG, "Can't store auth header: %s", e.getMessage());
        }
    }

    // Fix empty content when quickly switch accounts???
    @Override
    public synchronized void selectAccount(Account account) {
        mAccountManager.selectAccount(account);
    }

    @Override
    public synchronized void removeAccount(Account account) {
        mAccountManager.removeAccount(account);
    }

    @Override
    public String printDebugInfo() {
        String name = "none";
        String header = "none";
        String token = "none";

        if (mAuthHeader != null) {
            header = "ok";
        }

        Account account = getSelectedAccount();

        if (account instanceof YouTubeAccount) {
            if (account.getName() != null) {
                name = "ok";
            }
            if (((YouTubeAccount) account).isGoogleAuthorizationAccount()
                    || ((YouTubeAccount) account).getRefreshToken() != null) {
                token = "ok";
            }
        }

        return String.format("name=%s;header=%s;token=%s", name, header, token);
    }

    private static boolean isInvalidRefreshToken(Throwable error) {
        String message = error != null ? error.getMessage() : null;
        return message != null && (message.contains("invalid_grant") || message.contains("invalid_token"));
    }

    private void removeAccountsWithRefreshToken(String refreshToken) {
        if (refreshToken == null) {
            return;
        }
        List<Account> accounts = mAccountManager.getAccounts();
        if (accounts == null) {
            return;
        }
        for (Account account : accounts.toArray(new Account[0])) {
            if (account instanceof YouTubeAccount
                    && Helpers.equals(((YouTubeAccount) account).getRefreshToken(), refreshToken)) {
                mAccountManager.removeAccount(account);
            }
        }
    }

    private AccessToken obtainAccessToken(String refreshToken) {
        // We don't have context, so can't create instance here.
        // Let's hope someone already created one for us.
        if (GlobalPreferences.sInstance == null) {
            Log.e(TAG, "GlobalPreferences is null!");
            return null;
        }

        AccessToken token = null;

        if (refreshToken != null) {
            token = getAuthService().updateAccessToken(refreshToken);
        }

        return token;
    }

    private void syncWithRetrofit() {
        if (Helpers.isJUnitTest()) {
            return;
        }

        applyAuthorizationHeaders(RetrofitOkHttpHelper.getAuthHeaders(), mAuthHeader,
                getSelectedAccount(), mPendingAuthorizationSignIn);
    }

    static void applyAuthorizationHeaders(@NonNull Map<String, String> headers,
                                           @Nullable AuthHeader authHeader,
                                           @Nullable Account selectedAccount,
                                           boolean pendingAuthorizationSignIn) {
        headers.clear();
        if (authHeader == null) {
            return;
        }
        headers.put("Authorization", authHeader.header);
        if (!pendingAuthorizationSignIn && selectedAccount instanceof YouTubeAccount) {
            String pageIdToken = ((YouTubeAccount) selectedAccount).getPageIdToken();
            if (pageIdToken != null) {
                headers.put("X-Goog-Pageid", pageIdToken);
            }
        }
    }

    @Override
    public void addOnAccountChange(OnAccountChange listener) {
        mAccountManager.addOnAccountChange(listener);
    }

    @NonNull
    private static AuthService getAuthService() {
        return AuthService.instance();
    }
}
