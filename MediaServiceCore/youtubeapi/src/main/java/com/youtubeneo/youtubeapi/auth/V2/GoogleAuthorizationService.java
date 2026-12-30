package com.youtubeneo.youtubeapi.auth.V2;

import android.content.Context;
import android.content.Intent;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.auth.api.identity.AuthorizationClient;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.youtubeneo.sharedutils.mylogger.Log;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Official Google Play Services authorization (AuthorizationClient) used for YouTube sign-in.
 *
 * <p>Google shows its own account picker / consent screen through the returned PendingIntent; the
 * user only picks an account and approves. No user code is copied or typed and Google's security
 * checks are never bypassed. Access tokens are short-lived: a later session asks Google again
 * silently while the consent is still valid.</p>
 */
public final class GoogleAuthorizationService {
    private static final String TAG = GoogleAuthorizationService.class.getSimpleName();

    public static final String SCOPE_YOUTUBE = "https://www.googleapis.com/auth/youtube";
    public static final String SCOPE_OPENID = "openid";
    public static final String SCOPE_EMAIL = "email";
    public static final String SCOPE_PROFILE = "profile";

    /** Google access tokens last about an hour. */
    public static final long ACCESS_TOKEN_LIFETIME_MS = 60L * 60L * 1_000L;
    /** Blocking silent refresh never waits longer than this. */
    private static final long SILENT_TIMEOUT_SECONDS = 30L;

    private GoogleAuthorizationService() {}

    @NonNull
    static AuthorizationRequest buildRequest() {
        List<Scope> scopes = Arrays.asList(
                new Scope(SCOPE_YOUTUBE),
                new Scope(SCOPE_OPENID),
                new Scope(SCOPE_EMAIL),
                new Scope(SCOPE_PROFILE));
        return AuthorizationRequest.builder()
                .setRequestedScopes(scopes)
                .build();
    }

    @NonNull
    public static Task<AuthorizationResult> authorize(@NonNull Context context) {
        AuthorizationClient client = Identity.getAuthorizationClient(context);
        return client.authorize(buildRequest());
    }

    @Nullable
    public static AuthorizationResult fromIntent(@NonNull Context context, @Nullable Intent data)
            throws ApiException {
        if (data == null) {
            return null;
        }
        return Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data);
    }

    /**
     * Asks Google for a fresh access token without showing UI. Must be called off the main thread:
     * it blocks while Play Services answers. Returns null when Google needs the user to pick an
     * account / approve again (the caller then shows the consent UI) or on any failure.
     */
    @Nullable
    public static String requestAccessTokenSilently(@Nullable Context context, long timeoutSeconds) {
        if (context == null || timeoutSeconds <= 0) {
            return null;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            // Waiting here could deadlock: Play Services delivers its result on the main thread.
            return null;
        }
        try {
            AuthorizationResult result = Tasks.await(
                    authorize(context.getApplicationContext()), timeoutSeconds, TimeUnit.SECONDS);
            if (result == null || result.hasResolution()) {
                return null;
            }
            return result.getAccessToken();
        } catch (Exception e) {
            Log.w(TAG, "Silent authorization failed: %s", e.getMessage());
            return null;
        }
    }

    /** Friendly classification of Google authorization errors for the sign-in screen. */
    public enum ErrorKind {
        CANCELLED,
        DEVELOPER_ERROR,
        NETWORK,
        OTHER
    }

    public static ErrorKind classify(@Nullable Throwable error) {
        int status = error instanceof ApiException ? ((ApiException) error).getStatusCode() : -1;
        if (status == CommonStatusCodes.CANCELED
                || status == CommonStatusCodes.SIGN_IN_REQUIRED
                || status == 12501) {
            return ErrorKind.CANCELLED;
        }
        if (status == CommonStatusCodes.DEVELOPER_ERROR) {
            return ErrorKind.DEVELOPER_ERROR;
        }
        if (status == CommonStatusCodes.NETWORK_ERROR
                || status == CommonStatusCodes.TIMEOUT
                || error instanceof java.io.IOException) {
            return ErrorKind.NETWORK;
        }
        return ErrorKind.OTHER;
    }
}
