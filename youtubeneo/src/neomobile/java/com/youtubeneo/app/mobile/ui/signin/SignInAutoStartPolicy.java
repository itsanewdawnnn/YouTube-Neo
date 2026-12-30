package com.youtubeneo.app.mobile.ui.signin;

/**
 * Decides whether Home should open the Google sign-in flow by itself when the app launches.
 *
 * Plug-and-play rule: on a fresh install the user opens the app and sign-in starts without any
 * tap. Once that first attempt was made (signed in, cancelled, or failed), the app never starts
 * another one on launch, so a user who chose to stay signed out is not asked again.
 */
public final class SignInAutoStartPolicy {
    private SignInAutoStartPolicy() {
    }

    public static boolean shouldAutoStart(boolean signedIn, boolean attemptedBefore,
                                          boolean pendingSignIn) {
        return !signedIn && !attemptedBefore && !pendingSignIn;
    }
}
