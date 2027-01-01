package com.youtubeneo.app.mobile.ui.signin;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.browser.customtabs.CustomTabsIntent;
import androidx.fragment.app.Fragment;

import com.youtubeneo.app.R;

/**
 * Google sign-in screen. The device-code flow starts on its own and opens Google's
 * verification page in a browser with the code already filled in. The user only chooses a
 * Google account and approves; the app polls in the background, stores the resulting session
 * and closes this screen when done.
 */
public class MobileSignInFragment extends Fragment implements DeviceCodeSignInSession.Listener {
    private static final String STATE_BROWSER_LAUNCHED = "browser_launched";

    private TextView mStatusView;
    private View mWaitBlock;
    private View mErrorBlock;
    private TextView mErrorBody;
    private boolean mBrowserLaunched;
    private boolean mCompleted;
    private DeviceCodeSignInSession mSession;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            mBrowserLaunched = savedInstanceState.getBoolean(STATE_BROWSER_LAUNCHED, false);
        }
        mSession = DeviceCodeSignInSession.instance();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_BROWSER_LAUNCHED, mBrowserLaunched);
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
        view.findViewById(R.id.signin_retry_button).setOnClickListener(v -> retry());

        showWaiting(R.string.mobile_signin_opening);
        mSession.addListener(this);
        if (savedInstanceState == null) {
            // Fresh screen: begin a new code instead of reusing an abandoned earlier one.
            mSession.restart();
        } else {
            // Recreated while the browser is open: keep the running session and poll.
            mSession.startIfNeeded();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mSession.getState() == DeviceCodeSignInSession.State.WAITING && mBrowserLaunched
                && mErrorBlock != null && mErrorBlock.getVisibility() != View.VISIBLE) {
            setStatus(R.string.mobile_signin_checking);
        }
        maybeOpenBrowser();
    }

    @Override
    public void onDestroyView() {
        mSession.removeListener(this);
        if (!mCompleted && getActivity() != null && getActivity().isFinishing()) {
            mSession.cancel();
        }
        mStatusView = null;
        mWaitBlock = null;
        mErrorBlock = null;
        mErrorBody = null;
        super.onDestroyView();
    }

    @Override
    public void onDeviceCodeSignInState(@NonNull DeviceCodeSignInSession.State state,
                                        @Nullable String browserUrl,
                                        @Nullable DeviceCodeSignInSession.ErrorKind errorKind) {
        if (!isAdded()) {
            return;
        }
        switch (state) {
            case STARTING:
                showWaiting(R.string.mobile_signin_opening);
                break;
            case WAITING:
                showWaiting(mBrowserLaunched
                        ? R.string.mobile_signin_continue : R.string.mobile_signin_opening);
                maybeOpenBrowser();
                break;
            case SIGNING_IN:
                showWaiting(R.string.mobile_signin_signing_in);
                break;
            case SUCCESS:
                mCompleted = true;
                close();
                break;
            case ERROR:
                showError(errorKind != null ? errorKind : DeviceCodeSignInSession.ErrorKind.GENERIC);
                break;
            case IDLE:
            default:
                break;
        }
    }

    private void retry() {
        if (!isAdded()) {
            return;
        }
        mBrowserLaunched = false;
        mCompleted = false;
        showWaiting(R.string.mobile_signin_opening);
        mSession.restart();
    }

    private void maybeOpenBrowser() {
        if (mBrowserLaunched || mCompleted || !isAdded()) {
            return;
        }
        if (mSession.getState() != DeviceCodeSignInSession.State.WAITING) {
            return;
        }
        String url = mSession.getBrowserUrl();
        if (url == null || url.isEmpty()) {
            return;
        }
        mBrowserLaunched = true;
        mSession.setBrowserOpened(true);
        openBrowser(url);
    }

    private void openBrowser(String url) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        Uri uri = Uri.parse(url);
        try {
            new CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .build()
                    .launchUrl(context, uri);
        } catch (RuntimeException customTabError) {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (RuntimeException browserError) {
                mBrowserLaunched = false;
                mSession.setBrowserOpened(false);
                showError(DeviceCodeSignInSession.ErrorKind.BROWSER);
            }
        }
    }

    private void showWaiting(int statusRes) {
        if (!isAdded()) {
            return;
        }
        if (mErrorBlock != null) {
            mErrorBlock.setVisibility(View.GONE);
        }
        if (mWaitBlock != null) {
            mWaitBlock.setVisibility(View.VISIBLE);
        }
        setStatus(statusRes);
    }

    private void setStatus(int statusRes) {
        if (mStatusView != null) {
            mStatusView.setText(statusRes);
        }
    }

    private void showError(DeviceCodeSignInSession.ErrorKind kind) {
        if (!isAdded()) {
            return;
        }
        mBrowserLaunched = false;
        if (mWaitBlock != null) {
            mWaitBlock.setVisibility(View.GONE);
        }
        if (mErrorBlock != null) {
            mErrorBlock.setVisibility(View.VISIBLE);
        }
        if (mErrorBody != null) {
            mErrorBody.setText(errorMessage(kind));
        }
    }

    private int errorMessage(DeviceCodeSignInSession.ErrorKind kind) {
        switch (kind) {
            case DENIED:
                return R.string.mobile_signin_error_cancelled;
            case EXPIRED:
                return R.string.mobile_signin_error_expired;
            case NETWORK:
                return R.string.mobile_signin_error_network;
            case ACCOUNT:
                return R.string.mobile_signin_error_account;
            case BROWSER:
                return R.string.mobile_signin_error_browser;
            case GENERIC:
            default:
                return R.string.mobile_signin_error_generic;
        }
    }

    private void close() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}
