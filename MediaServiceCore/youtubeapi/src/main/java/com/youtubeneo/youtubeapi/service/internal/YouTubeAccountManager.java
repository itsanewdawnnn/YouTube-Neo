package com.youtubeneo.youtubeapi.service.internal;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.youtubeneo.mediaserviceinterfaces.SignInService.OnAccountChange;
import com.youtubeneo.mediaserviceinterfaces.oauth.Account;
import com.youtubeneo.sharedutils.helpers.Helpers;
import com.youtubeneo.sharedutils.misc.WeakHashSet;
import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.sharedutils.prefs.GlobalPreferences;
import com.youtubeneo.youtubeapi.app.AppService;
import com.youtubeneo.youtubeapi.auth.V2.AuthService;
import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountInt;
import com.youtubeneo.sharedutils.rx.RxHelper;
import com.youtubeneo.youtubeapi.service.YouTubeSignInService;
import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount;
import com.youtubeneo.googlecommon.common.helpers.YouTubeHelper;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class YouTubeAccountManager {
    private static final String TAG = YouTubeAccountManager.class.getSimpleName();
    private static YouTubeAccountManager sInstance;
    /** Error message when Google approved the code but the account couldn't be read afterwards */
    public static final String ACCOUNTS_LOAD_FAILED = "Google approved the sign-in, but your account couldn't be loaded. Please try again.";
    private static final int ACCOUNTS_ATTEMPTS = 3;
    private static final long ACCOUNTS_ATTEMPT_INTERVAL_MS = 2_000;
    private volatile boolean mInitialized;
    private volatile boolean mStorageSynced;
    private volatile boolean mStorageSyncing;
    private volatile int mStorageSyncGeneration;
    private final YouTubeSignInService mSignInService;
    private final WeakHashSet<OnAccountChange> mListeners = new WeakHashSet<>();
    /**
     * Fix ConcurrentModificationException when using {@link #getSelectedAccount()}
     */
    private final List<Account> mAccounts = new CopyOnWriteArrayList<Account>() {
        @Override
        public boolean add(Account account) {
            if (account == null) {
                return false;
            }

            mergeAndRemove(account);

            return super.add(account);
        }

        private void mergeAndRemove(Account account) {
            int index = indexOf(account);

            if (index != -1) {
                Account matched = get(index);

                // Don't remove these lines or you won't be able to enter to the account.
                while (contains(account)) {
                    remove(account);
                }

                // Do merge after the remove not before!!!
                ((YouTubeAccount) account).merge(matched);
            }
        }
    };

    private YouTubeAccountManager(YouTubeSignInService signInService) {
        mSignInService = signInService;
    }

    public static YouTubeAccountManager instance(YouTubeSignInService signInService) {
        if (sInstance == null) {
            sInstance = new YouTubeAccountManager(signInService);
        }

        return sInstance;
    }

    @Nullable
    public List<Account> getAccounts() {
        init();
        return mAccounts;
    }

    /**
     * Completes sign-in with the refresh token returned by the OAuth device-code flow. Uses a
     * short-lived access token for the initial account request, then stores the durable refresh
     * token so later sessions refresh silently through the YouTube OAuth endpoint.
     */
    public synchronized void signInWithRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new IllegalArgumentException("Missing Google refresh token");
        }
        init();
        Account previousAccount = getSelectedAccount();

        AccessToken token;
        try {
            token = getAuthService().updateAccessToken(refreshToken);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Token refresh failed", e);
        }
        String accessToken = token != null ? token.getAccessToken() : null;
        if (accessToken == null || accessToken.isEmpty()) {
            String error = token != null ? token.getError() : null;
            throw new IllegalStateException(error != null ? error : ACCOUNTS_LOAD_FAILED);
        }
        long lifetimeMs = token.getExpiresIn() > 0 ? token.getExpiresIn() * 1_000L : 60 * 60 * 1_000L;
        long expiresAtMs = System.currentTimeMillis() + lifetimeMs;
        mSignInService.beginAuthorizationSignIn(accessToken, expiresAtMs);

        List<AccountInt> accountsInt;
        try {
            accountsInt = loadAccountsWithAuthorizationHeader();
        } catch (RuntimeException e) {
            if (previousAccount != null) {
                ((YouTubeAccount) previousAccount).setSelected(true);
            }
            mSignInService.invalidateCache();
            throw e;
        }

        for (Account account : mAccounts) {
            ((YouTubeAccount) account).setSelected(false);
        }
        for (AccountInt accountInt : accountsInt) {
            YouTubeAccount account = YouTubeAccount.from(accountInt);
            account.setRefreshToken(refreshToken);
            addAccount(account);
        }

        fixSelectedAccount();
        persistAccounts();
        onAccountChanged(previousAccount);
        mStorageSynced = true;
        mSignInService.invalidateCache();
        mSignInService.checkAuth();
    }

    @NonNull
    public List<AccountInt> loadAccountsWithAuthorizationHeader() {
        IllegalStateException lastError = null;

        for (int i = 0; i < ACCOUNTS_ATTEMPTS; i++) {
            if (i > 0) {
                try {
                    Thread.sleep(ACCOUNTS_ATTEMPT_INTERVAL_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ACCOUNTS_LOAD_FAILED, e);
                }
            }

            try {
                List<AccountInt> accounts = getAuthService().getAccounts();
                if (accounts != null && !accounts.isEmpty()) {
                    Log.i(TAG, "YouTube accounts loaded: %s", accounts.size());
                    return accounts;
                }
                Log.e(TAG, "Account list is empty, attempt %s", i + 1);
            } catch (IllegalStateException e) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new IllegalStateException(ACCOUNTS_LOAD_FAILED, e);
                }
                Log.e(TAG, "Account list failed, attempt %s: %s", i + 1, e.getMessage());
                lastError = e;
            }
        }

        throw new IllegalStateException(ACCOUNTS_LOAD_FAILED, lastError);
    }

    /** Persists a refreshed access token for the selected Google-authorization account. */
    public synchronized void updateSelectedAccessToken(String accessToken, long expiresAtMs) {
        init();
        Account selected = getSelectedAccount();
        if (selected instanceof YouTubeAccount) {
            ((YouTubeAccount) selected).setAccessToken(accessToken, expiresAtMs);
            persistAccounts();
        }
    }

    private void addAccount(Account newAccount) {
        if (newAccount.isSelected()) {
            for (Account account : mAccounts) {
                ((YouTubeAccount) account).setSelected(false);
            }
        }

        mAccounts.add(newAccount);
    }

    public void selectAccount(Account newAccount) {
        init();
        Account previousAccount = getSelectedAccount();
        if (Helpers.equals(newAccount, previousAccount)) {
            return;
        }

        for (Account account : mAccounts) {
            ((YouTubeAccount) account).setSelected(newAccount != null && newAccount.equals(account));
        }

        persistAccounts();

        onAccountChanged(previousAccount);
        scheduleStorageSync();
    }

    public void removeAccount(Account account) {
        init();
        if (account != null && mAccounts.contains(account)) {
            Account previousAccount = getSelectedAccount();
            mAccounts.remove(account);
            persistAccounts();
            if (!Helpers.equals(previousAccount, getSelectedAccount())) {
                onAccountChanged(previousAccount);
                scheduleStorageSync();
            } else {
                // Removing a non-selected account changes only the account list. The selected
                // account and its auth header stay valid, so no token refresh or profile sync.
                notifyListeners();
            }
        }
    }

    public Account getSelectedAccount() {
        init();
        for (Account account : mAccounts) {
            if (account != null && account.isSelected()) {
                return account;
            }
        }

        return null;
    }

    private void persistAccounts() {
        setAccountManagerData(Helpers.mergeArray(mAccounts.toArray()));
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

        //notifyListeners();
    }

    private void setAccountManagerData(String data) {
        // We don't have context, so can't create instance here.
        // Let's hope someone already created one for us.
        if (GlobalPreferences.sInstance == null) {
            Log.e(TAG, "GlobalPreferences is null!");
            return;
        }

        GlobalPreferences.sInstance.setMediaServiceAccountData(data);
    }

    private String getAccountManagerData() {
        // We don't have context, so can't create instance here.
        // Let's hope someone already created one for us.
        if (GlobalPreferences.sInstance == null) {
            Log.e(TAG, "GlobalPreferences is null!");
            return null;
        }

        return GlobalPreferences.sInstance.getMediaServiceAccountData();
    }

    public synchronized void init() {
        if (mInitialized || GlobalPreferences.sInstance == null) {
            return;
        }

        restoreAccounts();
        mInitialized = true;
    }

    public void addOnAccountChange(OnAccountChange listener) {
        if (!mListeners.contains(listener)) {
            if (listener instanceof MediaServicePrefs) {
                mListeners.add(0, listener);
            } else {
                mListeners.add(listener);
            }
        }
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

    private void onAccountChanged(Account previousSelected) {
        Account selected = getSelectedAccount();
        if (!Helpers.equals(previousSelected, selected)) {
            mSignInService.invalidateCache();
            AppService.instance().invalidateCache(); // regenerate visitor data
            FormatInfoWrapper.resetClient();
            mStorageSyncGeneration++;
            mStorageSynced = false;
            // Only the newly selected avatar needs a fresh fetch; all other cached avatars stay.
            if (selected != null) {
                YouTubeHelper.invalidateAvatarCache(selected.getAvatarImageUrl());
            }
        }

        notifyListeners();
    }

    /**
     * Refresh the selected account's profile without waiting for the next screen request.
     * Runs off the main thread; checkAuth rebuilds the auth header for the newly selected
     * account before syncStorage talks to Google, so old-account data is never mixed in.
     */
    private void scheduleStorageSync() {
        final int generation = ++mStorageSyncGeneration;
        RxHelper.runAsync(() -> {
            if (generation != mStorageSyncGeneration || mStorageSynced || mStorageSyncing) {
                return;
            }
            try {
                // Rebuild the auth header for the selected account. When checkAuth refreshes the
                // token it also calls syncStorage() once; the second call below is then a no-op.
                mSignInService.checkAuth();
                syncStorage(generation);
            } catch (RuntimeException e) {
                Log.e(TAG, "Storage sync failed: %s", e.getMessage());
                mStorageSynced = false;
            }
        });
    }

    /**
     * Sync avatars, names and emails
     */
    public void syncStorage() {
        syncStorage(mStorageSyncGeneration);
    }

    private synchronized void syncStorage(int generation) {
        if (mStorageSynced || mStorageSyncing || generation != mStorageSyncGeneration) {
            return;
        }

        mStorageSyncing = true;
        boolean updated = false;
        try {
            Account selectedBefore = getSelectedAccount();
            List<Account> storedAccounts = getAccounts();

            if (storedAccounts != null && !storedAccounts.isEmpty()) {
                List<AccountInt> newAccounts = getAuthService().getAccounts();

                if (generation != mStorageSyncGeneration) {
                    return; // account changed while request was in flight
                }

                if (newAccounts != null) {
                    for (AccountInt newAccount : newAccounts) {
                        YouTubeAccount account = YouTubeAccount.from(newAccount);
                        boolean selected = account.equals(selectedBefore);
                        account.setSelected(selected);
                        int oldIndex = mAccounts.indexOf(account);
                        Account oldAccount = oldIndex >= 0 ? mAccounts.get(oldIndex) : null;
                        String oldAvatar = oldAccount != null ? oldAccount.getAvatarImageUrl() : null;
                        String oldName = oldAccount != null ? oldAccount.getName() : null;
                        boolean avatarChanged = oldAccount != null
                                && !Helpers.equals(oldAvatar, account.getAvatarImageUrl());
                        boolean profileChanged = oldAccount == null
                                || avatarChanged
                                || !Helpers.equals(oldName, account.getName());
                        addAccount(account);
                        if (profileChanged) {
                            updated = true;
                            // Refresh only the avatar of the account whose profile changed. Other
                            // cached avatars (and all video thumbnails) stay in Glide's cache.
                            if (account.getAvatarImageUrl() != null) {
                                YouTubeHelper.invalidateAvatarCache(account.getAvatarImageUrl());
                            }
                        }
                    }
                    if (updated) {
                        persistAccounts();
                    }
                }
            }

            if (generation == mStorageSyncGeneration) {
                mStorageSynced = true;
            }
        } finally {
            mStorageSyncing = false;
        }

        if (updated) {
            notifyListeners();
        }
    }

    private void notifyListeners() {
        Account account = getSelectedAccount();

        // Fix sign in bug
        mListeners.forEach(listener -> {
            if (listener instanceof MediaServicePrefs) {
                listener.onAccountChanged(account);
            } else {
                RxHelper.runUser(() -> listener.onAccountChanged(account));
            }
        });
    }

    @NonNull
    private static AuthService getAuthService() {
        return AuthService.instance();
    }
}
