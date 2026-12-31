package com.youtubeneo.app.common.app.presenters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;

import com.youtubeneo.app.common.app.presenters.base.BasePresenter;
import com.youtubeneo.app.common.app.views.SignInView;

public class SignInPresenter extends BasePresenter<SignInView> {
    public static final String EXTRA_SIGN_IN_SCOPE = "com.youtubeneo.app.extra.SIGN_IN_SCOPE";
    public static final String SIGN_IN_SCOPE_DRIVE = "drive";
    @SuppressLint("StaticFieldLeak")
    private static SignInPresenter sInstance;

    protected SignInPresenter(Context context) {
        super(context);
    }

    public static SignInPresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new SignInPresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    public void unhold() {
        sInstance = null;
    }

    @Override
    public void onViewDestroyed() {
        super.onViewDestroyed();
        unhold();
    }

    public void start() {
        start(null);
    }

    protected void start(String scope) {
        Intent extras = new Intent();
        if (scope != null) {
            extras.putExtra(EXTRA_SIGN_IN_SCOPE, scope);
        }
        getViewManager().startView(SignInView.class, extras);
    }
}
