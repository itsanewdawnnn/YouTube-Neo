package com.youtubeneo.app.common.app.presenters;

import android.annotation.SuppressLint;
import android.content.Context;

public class GoogleSignInPresenter extends SignInPresenter {
    @SuppressLint("StaticFieldLeak")
    private static GoogleSignInPresenter sInstance;
    private Runnable mCallback;

    private GoogleSignInPresenter(Context context) {
        super(context);
    }

    public static GoogleSignInPresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new GoogleSignInPresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    @Override
    public void unhold() {
        sInstance = null;
    }

    @Override
    public void start() {
        start((Runnable) null);
    }

    public void start(Runnable onSuccess) {
        mCallback = onSuccess;
        start(SIGN_IN_SCOPE_DRIVE);
    }

    public static void completeDriveSignIn() {
        if (sInstance == null) {
            return;
        }
        Runnable callback = sInstance.mCallback;
        sInstance.mCallback = null;
        if (callback != null) {
            callback.run();
        }
    }
}
