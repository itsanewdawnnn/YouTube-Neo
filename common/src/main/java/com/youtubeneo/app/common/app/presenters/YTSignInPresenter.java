package com.youtubeneo.app.common.app.presenters;

import android.annotation.SuppressLint;
import android.content.Context;

public class YTSignInPresenter extends SignInPresenter {
    @SuppressLint("StaticFieldLeak")
    private static YTSignInPresenter sInstance;

    private YTSignInPresenter(Context context) {
        super(context);
    }

    public static YTSignInPresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new YTSignInPresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    @Override
    public void unhold() {
        sInstance = null;
    }
}
