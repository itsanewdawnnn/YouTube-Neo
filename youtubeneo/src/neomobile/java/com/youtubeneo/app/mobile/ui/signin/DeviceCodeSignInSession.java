package com.youtubeneo.app.mobile.ui.signin;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.common.models.auth.UserCode;
import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.youtubeapi.auth.V2.AuthService;
import com.youtubeneo.youtubeapi.service.YouTubeSignInService;
import com.youtubeneo.youtubeapi.service.internal.YouTubeAccountManager;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Runs the Google device-code sign-in flow off the main thread and keeps it alive across
 * activity recreation while the user approves the sign-in in the browser.
 *
 * <p>Google's device page is opened with the user code already filled in, so the user only
 * picks a Google account and approves. The flow uses the OAuth client that the YouTube TV
 * client script already ships (the same method SmartTube uses), so the app does not need its
 * own Android OAuth client in Google Cloud Console.</p>
 */
final class DeviceCodeSignInSession {
    private static final String TAG = DeviceCodeSignInSession.class.getSimpleName();
    static final String DEFAULT_VERIFICATION_URL = "https://www.google.com/device";

    enum State {
        IDLE,
        STARTING,
        WAITING,
        SIGNING_IN,
        SUCCESS,
        ERROR
    }

    enum ErrorKind {
        NETWORK,
        DENIED,
        EXPIRED,
        ACCOUNT,
        BROWSER,
        GENERIC
    }

    interface Listener {
        void onDeviceCodeSignInState(@NonNull State state, @Nullable String browserUrl,
                                     @Nullable ErrorKind errorKind);
    }

    private static DeviceCodeSignInSession sInstance;

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final List<Listener> mListeners = new CopyOnWriteArrayList<>();
    private State mState = State.IDLE;
    private String mBrowserUrl;
    private ErrorKind mErrorKind;
    private boolean mBrowserOpened;
    private int mGeneration;
    private Thread mWorker;

    private DeviceCodeSignInSession() {
    }

    static synchronized DeviceCodeSignInSession instance() {
        if (sInstance == null) {
            sInstance = new DeviceCodeSignInSession();
        }
        return sInstance;
    }

    synchronized State getState() {
        return mState;
    }

    synchronized String getBrowserUrl() {
        return mBrowserUrl;
    }

    synchronized ErrorKind getErrorKind() {
        return mErrorKind;
    }

    synchronized boolean isBrowserOpened() {
        return mBrowserOpened;
    }

    synchronized void setBrowserOpened(boolean opened) {
        mBrowserOpened = opened;
    }

    void addListener(@NonNull Listener listener) {
        State state;
        String url;
        ErrorKind errorKind;
        synchronized (this) {
            if (!mListeners.contains(listener)) {
                mListeners.add(listener);
            }
            state = mState;
            url = mBrowserUrl;
            errorKind = mErrorKind;
        }
        deliver(listener, state, url, errorKind);
    }

    void removeListener(@NonNull Listener listener) {
        mListeners.remove(listener);
    }

    /** Starts a new attempt for a freshly opened sign-in screen, cancelling any old attempt. */
    synchronized void restart() {
        beginLocked();
    }

    /** Starts a flow only when none is active or finished; used when the screen is restored. */
    synchronized void startIfNeeded() {
        if (mState == State.STARTING || mState == State.WAITING
                || mState == State.SIGNING_IN || mState == State.SUCCESS) {
            return;
        }
        beginLocked();
    }

    synchronized void cancel() {
        mGeneration++;
        if (mWorker != null) {
            mWorker.interrupt();
            mWorker = null;
        }
        mBrowserOpened = false;
        mState = State.IDLE;
        mBrowserUrl = null;
        mErrorKind = null;
    }

    private void beginLocked() {
        mGeneration++;
        if (mWorker != null) {
            mWorker.interrupt();
        }
        mBrowserOpened = false;
        final int generation = mGeneration;
        mState = State.STARTING;
        mBrowserUrl = null;
        mErrorKind = null;
        Thread worker = new Thread(() -> runFlow(generation), "device-code-sign-in");
        worker.setDaemon(true);
        mWorker = worker;
        worker.start();
        notifyListeners(mState, null, null);
    }

    private boolean isActive(int generation) {
        return generation == mGeneration && !Thread.currentThread().isInterrupted();
    }

    private void update(int generation, State state, @Nullable String url,
                        @Nullable ErrorKind errorKind) {
        synchronized (this) {
            if (generation != mGeneration) {
                return;
            }
            mState = state;
            mBrowserUrl = url;
            mErrorKind = errorKind;
            if (state == State.STARTING || state == State.WAITING) {
                // A new code was issued; allow the new verification page to open once.
                if (state == State.STARTING) {
                    mBrowserOpened = false;
                }
            }
        }
        notifyListeners(state, url, errorKind);
    }

    private void notifyListeners(State state, @Nullable String url,
                                 @Nullable ErrorKind errorKind) {
        List<Listener> snapshot;
        synchronized (this) {
            snapshot = new ArrayList<>(mListeners);
        }
        for (Listener listener : snapshot) {
            deliver(listener, state, url, errorKind);
        }
    }

    private void deliver(Listener listener, State state, @Nullable String url,
                         @Nullable ErrorKind errorKind) {
        mMainHandler.post(() -> listener.onDeviceCodeSignInState(state, url, errorKind));
    }

    private void runFlow(int generation) {
        try {
            AuthService authService = AuthService.instance();
            UserCode userCode = authService.getUserCode();
            if (!isActive(generation)) {
                return;
            }

            String signInUrl = buildSignInUrl(userCode.getVerificationUrl(), userCode.getUserCode());
            update(generation, State.WAITING, signInUrl, null);

            AccessToken token = authService.getAccessTokenWait(
                    userCode.getDeviceCode(), userCode.getInterval(), userCode.getExpiresIn(),
                    () -> !isActive(generation));
            if (!isActive(generation)) {
                return;
            }

            String refreshToken = token != null ? token.getRefreshToken() : null;
            if (refreshToken == null || refreshToken.isEmpty()) {
                String error = token != null ? token.getError() : null;
                update(generation, State.ERROR, null, classifyErrorText(error));
                return;
            }

            update(generation, State.SIGNING_IN, null, null);
            YouTubeSignInService.instance().signInWithRefreshToken(refreshToken);
            if (!isActive(generation)) {
                return;
            }
            update(generation, State.SUCCESS, null, null);
        } catch (InterruptedException e) {
            // Cancelled by a newer attempt or by leaving the screen.
        } catch (RuntimeException e) {
            if (!isActive(generation)) {
                return;
            }
            Log.e(TAG, "Google sign-in failed: %s", e.getClass().getSimpleName());
            update(generation, State.ERROR, null, classifyError(e));
        }
    }

    /**
     * Builds the Google verification page URL with the code prefilled. The user does not need to
     * type the code; they only choose an account and approve.
     */
    static String buildSignInUrl(@Nullable String verificationUrl, @Nullable String userCode) {
        String base = verificationUrl != null && !verificationUrl.trim().isEmpty()
                ? verificationUrl.trim() : DEFAULT_VERIFICATION_URL;
        if (userCode == null || userCode.trim().isEmpty()) {
            return base;
        }
        String encoded;
        try {
            encoded = URLEncoder.encode(userCode.trim(), "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            encoded = userCode.trim();
        }
        return base + (base.contains("?") ? "&" : "?") + "user_code=" + encoded;
    }

    private static ErrorKind classifyErrorText(@Nullable String error) {
        if (error == null) {
            return ErrorKind.GENERIC;
        }
        if (error.contains("access_denied")) {
            return ErrorKind.DENIED;
        }
        if (error.contains("expired_token")) {
            return ErrorKind.EXPIRED;
        }
        return ErrorKind.GENERIC;
    }

    private static ErrorKind classifyError(@NonNull Throwable error) {
        String message = String.valueOf(error.getMessage());
        if (message.contains(YouTubeAccountManager.ACCOUNTS_LOAD_FAILED)) {
            return ErrorKind.ACCOUNT;
        }
        if (message.contains("access_denied")) {
            return ErrorKind.DENIED;
        }
        if (message.contains("expired_token")) {
            return ErrorKind.EXPIRED;
        }
        if (hasIOException(error) || message.contains("java.net.") || message.contains("javax.net.")
                || message.contains("Unable to resolve host") || message.contains("timeout")
                || message.contains("Failed to connect")) {
            return ErrorKind.NETWORK;
        }
        return ErrorKind.GENERIC;
    }

    private static boolean hasIOException(@Nullable Throwable error) {
        Throwable cause = error;
        int depth = 0;
        while (cause != null && depth++ < 8) {
            if (cause instanceof IOException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
