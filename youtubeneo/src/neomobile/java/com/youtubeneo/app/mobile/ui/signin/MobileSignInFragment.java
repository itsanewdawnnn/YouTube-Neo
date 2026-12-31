package com.youtubeneo.app.mobile.ui.signin;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.fragment.app.Fragment;

import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Status;
import com.youtubeneo.app.R;
import com.youtubeneo.app.common.app.presenters.GoogleSignInPresenter;
import com.youtubeneo.app.common.app.presenters.SignInPresenter;
import com.youtubeneo.googleapi.oauth2.impl.GoogleSignInService;
import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.youtubeapi.auth.V2.GoogleAuthorizationService;
import com.youtubeneo.youtubeapi.service.YouTubeSignInService;
import com.youtubeneo.youtubeapi.service.internal.YouTubeAccountManager;

import java.util.function.Consumer;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Plug-and-play Google sign-in screen built on the official Google Play Services
 * {@code AuthorizationClient} (Google Identity authorization for Google user data).
 *
 * <p>The app asks Google for YouTube access. Google itself shows the account picker and, only
 * when needed, the consent screen through the returned PendingIntent. After the user picks an
 * account and approves, Android delivers the result back to this screen, the app loads the
 * account's YouTube channels and closes itself, so the user returns to the app already signed
 * in. There is no user code to copy or type, no browser to switch to, and no Google security
 * step is skipped or changed.</p>
 */
public class MobileSignInFragment extends Fragment {
    private static final String TAG = MobileSignInFragment.class.getSimpleName();
    private static final String STATE_WAITING_FOR_GOOGLE = "waiting_for_google";

    /** Test seam around {@link GoogleAuthorizationService#authorize(Context)}. */
    @VisibleForTesting
    interface AuthorizationStarter {
        void start(@NonNull Context context, @NonNull AuthorizationCallback callback);
    }

    @VisibleForTesting
    interface AuthorizationCallback {
        void onResult(@NonNull AuthorizationResult result);
        void onError(@NonNull ApiException error);
    }

    /** Test seam around launching Google's account picker / consent PendingIntent. */
    @VisibleForTesting
    interface ResolutionStarter {
        boolean launch(@NonNull PendingIntent pendingIntent);
    }

    /** Test seam around the background account fetch + session store. */
    @VisibleForTesting
    interface SignInCompleter {
        void complete(String accessToken, long expiresAtMs, @NonNull Runnable onSuccess,
                      @NonNull Consumer<Throwable> onError);
    }

    private TextView mStatusView;
    private View mWaitBlock;
    private View mErrorBlock;
    private TextView mErrorBody;
    private boolean mWaitingForGoogle;
    private boolean mCompleted;
    private Disposable mCompletionDisposable;

    private AuthorizationStarter mStarter = defaultStarter();
    private SignInCompleter mCompleter = defaultCompleter();
    private ResolutionStarter mResolutionStarter = defaultResolutionStarter();

    /** Host activity that can launch Google's PendingIntent (the project pins old Fragment 1.1). */
    @VisibleForTesting
    interface ResolutionHost {
        void startGoogleAuthorization(@NonNull PendingIntent pendingIntent);
    }

    /** Called by the host activity with the result of Google's account picker / consent UI. */
    public void onGoogleResolutionResult(int resultCode, @Nullable android.content.Intent data) {
        if (!isAdded() || mCompleted) {
            return;
        }
        if (resultCode != Activity.RESULT_OK) {
            mWaitingForGoogle = false;
            showMessageForErrorKind(GoogleAuthorizationService.ErrorKind.CANCELLED, null);
            return;
        }
        AuthorizationResult authorizationResult;
        try {
            authorizationResult = GoogleAuthorizationService.fromIntent(requireContext(), data);
        } catch (ApiException e) {
            showAuthorizationError(e);
            return;
        }
        if (authorizationResult == null) {
            showMessageForErrorKind(GoogleAuthorizationService.ErrorKind.OTHER, null);
        } else if (authorizationResult.hasResolution()) {
            launchResolution(authorizationResult.getPendingIntent());
        } else {
            completeAuthorization(authorizationResult);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_WAITING_FOR_GOOGLE, mWaitingForGoogle);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.mobile_signin_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mStatusView = view.findViewById(R.id.signin_status);
        mWaitBlock = view.findViewById(R.id.signin_wait_block);
        mErrorBlock = view.findViewById(R.id.signin_error_block);
        mErrorBody = view.findViewById(R.id.signin_error_body);
        view.findViewById(R.id.signin_retry_button).setOnClickListener(v -> startAuthorization());

        if (savedInstanceState != null && savedInstanceState.getBoolean(STATE_WAITING_FOR_GOOGLE, false)) {
            // Google's picker/consent screen was open; its result is still delivered to
            // mResolutionLauncher when this screen is recreated.
            mWaitingForGoogle = true;
            setStatus(R.string.mobile_signin_continue);
            return;
        }
        if (savedInstanceState != null && mCompleted) {
            close();
            return;
        }
        startAuthorization();
    }

    private void startAuthorization() {
        if (!isAdded() || mCompleted) {
            return;
        }
        hideError();
        mWaitingForGoogle = true;
        setStatus(R.string.mobile_signin_opening);

        mStarter.start(requireContext(), new AuthorizationCallback() {
            @Override
            public void onResult(@NonNull AuthorizationResult result) {
                if (!isAdded() || mCompleted) {
                    return;
                }
                if (result.hasResolution()) {
                    launchResolution(result.getPendingIntent());
                } else {
                    completeAuthorization(result);
                }
            }

            @Override
            public void onError(@NonNull ApiException error) {
                if (!isAdded() || mCompleted) {
                    return;
                }
                showAuthorizationError(error);
            }
        });
    }

    private boolean launchResolution(@Nullable PendingIntent pendingIntent) {
        if (pendingIntent == null) {
            showMessageForErrorKind(GoogleAuthorizationService.ErrorKind.OTHER, null);
            return false;
        }
        try {
            mWaitingForGoogle = true;
            setStatus(R.string.mobile_signin_continue);
            return mResolutionStarter.launch(pendingIntent);
        } catch (RuntimeException e) {
            Log.e(TAG, "Google sign-in resolution failed to launch: %s", e.getMessage());
            mWaitingForGoogle = false;
            showMessageForErrorKind(GoogleAuthorizationService.ErrorKind.OTHER, null);
            return false;
        }
    }

    private void completeAuthorization(@NonNull AuthorizationResult result) {
        String accessToken = result.getAccessToken();
        if (accessToken == null || accessToken.isEmpty()) {
            mWaitingForGoogle = false;
            showMessageForErrorKind(GoogleAuthorizationService.ErrorKind.OTHER, null);
            return;
        }
        mWaitingForGoogle = false;
        hideError();
        setStatus(R.string.mobile_signin_signing_in);
        setRetryEnabled(false);
        long expiresAtMs = System.currentTimeMillis()
                + GoogleAuthorizationService.ACCESS_TOKEN_LIFETIME_MS;
        mCompleter.complete(accessToken, expiresAtMs, this::onSignInCompleted, this::onSignInFailed);
    }

    private void onSignInCompleted() {
        if (mCompleted) {
            return;
        }
        mCompleted = true;
        close();
    }

    private void onSignInFailed(Throwable error) {
        if (!isAdded() || mCompleted) {
            return;
        }
        String message = error != null ? String.valueOf(error.getMessage()) : "";
        if (message.contains(YouTubeAccountManager.ACCOUNTS_LOAD_FAILED)) {
            showErrorText(getString(R.string.mobile_signin_error_account));
        } else if (message.contains("java.net.") || message.contains("javax.net.ssl.")
                || message.contains("Unable to resolve host") || message.contains("timeout")) {
            showErrorText(getString(R.string.mobile_signin_error_network));
        } else {
            showErrorText(getString(R.string.mobile_signin_error_generic));
        }
    }

    private void showAuthorizationError(@NonNull ApiException error) {
        mWaitingForGoogle = false;
        showMessageForErrorKind(GoogleAuthorizationService.classify(error), error);
    }

    private void showMessageForErrorKind(GoogleAuthorizationService.ErrorKind kind,
                                         @Nullable Throwable error) {
        if (!isAdded()) {
            return;
        }
        if (error != null) {
            Log.e(TAG, "Google sign-in failed: %s", error.getMessage());
        }
        switch (kind) {
            case CANCELLED:
                showErrorText(getString(R.string.mobile_signin_error_cancelled));
                break;
            case NETWORK:
                showErrorText(getString(R.string.mobile_signin_error_network));
                break;
            case DEVELOPER_ERROR:
                showErrorText(getString(R.string.mobile_signin_error_config));
                break;
            default:
                showErrorText(getString(R.string.mobile_signin_error_generic));
                break;
        }
    }

    private void setStatus(int stringRes) {
        if (mStatusView != null) {
            mStatusView.setText(stringRes);
            mStatusView.setVisibility(View.VISIBLE);
        }
        if (mWaitBlock != null) {
            mWaitBlock.setVisibility(View.VISIBLE);
        }
    }

    private void setRetryEnabled(boolean enabled) {
        if (getView() != null) {
            getView().findViewById(R.id.signin_retry_button).setEnabled(enabled);
        }
    }

    private void hideError() {
        if (mErrorBlock != null) {
            mErrorBlock.setVisibility(View.GONE);
        }
        if (getView() != null) {
            View title = getView().findViewById(R.id.signin_title);
            if (title != null) {
                title.setVisibility(View.VISIBLE);
            }
            setRetryEnabled(true);
        }
    }

    private void showErrorText(String text) {
        if (mErrorBody == null || mErrorBlock == null) {
            return;
        }
        mErrorBody.setText(text);
        if (mWaitBlock != null) {
            mWaitBlock.setVisibility(View.GONE);
        }
        mErrorBlock.setVisibility(View.VISIBLE);
        if (getView() != null) {
            View title = getView().findViewById(R.id.signin_title);
            if (title != null) {
                title.setVisibility(View.GONE);
            }
            setRetryEnabled(true);
        }
    }

    /** Closes the sign-in screen; the user is back in the app, already signed in. */
    private void close() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        activity.setResult(Activity.RESULT_OK);
        activity.finish();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mCompletionDisposable != null) {
            mCompletionDisposable.dispose();
            mCompletionDisposable = null;
        }
        mStatusView = null;
        mWaitBlock = null;
        mErrorBlock = null;
        mErrorBody = null;
    }

    @VisibleForTesting
    void setAuthorizationStarter(@NonNull AuthorizationStarter starter) {
        mStarter = starter;
    }

    @VisibleForTesting
    void setSignInCompleter(@NonNull SignInCompleter completer) {
        mCompleter = completer;
    }

    @VisibleForTesting
    void startAuthorizationForTest() {
        startAuthorization();
    }

    @VisibleForTesting
    boolean isDriveSignInForTest() {
        return isDriveSignIn();
    }

    @VisibleForTesting
    void setResolutionStarter(@NonNull ResolutionStarter starter) {
        mResolutionStarter = starter;
    }

    private ResolutionStarter defaultResolutionStarter() {
        return pendingIntent -> {
            Activity activity = getActivity();
            if (activity instanceof ResolutionHost) {
                ((ResolutionHost) activity).startGoogleAuthorization(pendingIntent);
                return true;
            }
            return false;
        };
    }

    private boolean isDriveSignIn() {
        Activity activity = getActivity();
        return activity != null && activity.getIntent() != null
                && SignInPresenter.SIGN_IN_SCOPE_DRIVE.equals(
                        activity.getIntent().getStringExtra(SignInPresenter.EXTRA_SIGN_IN_SCOPE));
    }

    private AuthorizationStarter defaultStarter() {
        return (context, callback) -> {
            Task<AuthorizationResult> task = isDriveSignIn()
                    ? GoogleAuthorizationService.authorizeDrive(context)
                    : GoogleAuthorizationService.authorize(context);
            task.addOnSuccessListener(callback::onResult)
                    .addOnFailureListener(error -> {
                        if (error instanceof ApiException) {
                            callback.onError((ApiException) error);
                        } else {
                            callback.onError(new ApiException(Status.RESULT_INTERNAL_ERROR));
                        }
                    });
        };
    }

    private SignInCompleter defaultCompleter() {
        return (accessToken, expiresAtMs, onSuccess, onError) -> {
            boolean driveSignIn = isDriveSignIn();
            if (mCompletionDisposable != null) {
                mCompletionDisposable.dispose();
            }
            Completable completion = Completable.fromAction(() -> {
                if (driveSignIn) {
                    GoogleSignInService.instance().completeAuthorization(accessToken, expiresAtMs);
                } else {
                    YouTubeSignInService.instance().signInWithAccessToken(accessToken, expiresAtMs);
                }
            });
            mCompletionDisposable = completion
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(() -> {
                        if (driveSignIn) {
                            GoogleSignInPresenter.completeDriveSignIn();
                        }
                        onSuccess.run();
                    }, onError::accept);
        };
    }
}
