package com.youtubeneo.app.mobile.ui.signin;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

import com.youtubeneo.app.mobile.ui.base.MobileActivity;
import com.youtubeneo.app.R;

/**
 * Host for the native portrait sign-in screen (wired in MobileApplication).
 */
public class MobileSignInActivity extends MobileActivity implements MobileSignInFragment.ResolutionHost {
    private static final int REQUEST_GOOGLE_AUTHORIZATION = 0x5941;
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.mobile_signin_activity);

        // Visible way out of the waiting screen. finish() destroys the fragment, whose onDestroy
        // cancels the device-code poll, so closing never leaves a hidden sign-in running.
        findViewById(R.id.signin_close).setOnClickListener(v -> finish());

        if (getSupportFragmentManager().findFragmentById(R.id.mobile_signin_root) == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.mobile_signin_root, new MobileSignInFragment())
                    .commit();
        }
    }

    /**
     * Launches Google's account picker / consent screen. The result returns here and is forwarded
     * to the sign-in fragment, so the user comes straight back to the app signed in.
     */
    @Override
    public void startGoogleAuthorization(PendingIntent pendingIntent) {
        try {
            startIntentSenderForResult(pendingIntent.getIntentSender(),
                    REQUEST_GOOGLE_AUTHORIZATION, null, 0, 0, 0);
        } catch (android.content.IntentSender.SendIntentException e) {
            throw new IllegalStateException("Can't launch Google authorization", e);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_GOOGLE_AUTHORIZATION) {
            androidx.fragment.app.Fragment fragment =
                    getSupportFragmentManager().findFragmentById(R.id.mobile_signin_root);
            if (fragment instanceof MobileSignInFragment) {
                ((MobileSignInFragment) fragment).onGoogleResolutionResult(resultCode, data);
            }
        }
    }
}
