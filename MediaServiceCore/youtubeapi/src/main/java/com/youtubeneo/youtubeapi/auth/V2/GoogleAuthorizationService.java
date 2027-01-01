package com.youtubeneo.youtubeapi.auth.V2;

import android.content.Context;
import android.content.Intent;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.auth.api.identity.AuthorizationClient;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.ClearTokenRequest;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.youtubeneo.sharedutils.mylogger.Log;

import java.util.Collections;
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
    public static final String SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file";

    /** Google access tokens last about an hour. */
    public static final long ACCESS_TOKEN_LIFETIME_MS = 60L * 60L * 1_000L;
    /** Blocking silent refresh never waits longer than this. */
    private static final long SILENT_TIMEOUT_SECONDS = 30L;

    private GoogleAuthorizationService() {}

    @NonNull
    static AuthorizationRequest buildRequest(String... scopeNames) {
        List<Scope> scopes = new java.util.ArrayList<>();
        for (String scopeName : scopeNames) {
            scopes.add(new Scope(scopeName));
        }
        return AuthorizationRequest.builder()
                .setRequestedScopes(scopes)
                .build();
    }

    @NonNull
    public static Task<AuthorizationResult> authorize(@NonNull Context context) {
        AuthorizationClient client = Identity.getAuthorizationClient(context);
        return client.authorize(buildRequest(SCOPE_YOUTUBE));
    }

    @NonNull
    public static Task<AuthorizationResult> authorizeDrive(@NonNull Context context) {
        AuthorizationClient client = Identity.getAuthorizationClient(context);
        return client.authorize(buildRequest(SCOPE_DRIVE_FILE));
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
        return requestAccessTokenSilently(context, timeoutSeconds, SCOPE_YOUTUBE);
    }

    @Nullable
    public static String requestDriveAccessTokenSilently(@Nullable Context context, long timeoutSeconds) {
        return requestAccessTokenSilently(context, timeoutSeconds, SCOPE_DRIVE_FILE);
    }

    @Nullable
    private static String requestAccessTokenSilently(@Nullable Context context, long timeoutSeconds,
                                                     String scopeName) {
        if (context == null || timeoutSeconds <= 0) {
            return null;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return null;
        }
        try {
            AuthorizationClient client = Identity.getAuthorizationClient(context.getApplicationContext());
            AuthorizationResult result = Tasks.await(
                    client.authorize(buildRequest(scopeName)), timeoutSeconds, TimeUnit.SECONDS);
            if (result == null || result.hasResolution() || !hasRequiredScope(result, scopeName)) {
                return null;
            }
            return result.getAccessToken();
        } catch (Exception e) {
            if (e instanceof ApiException) {
                Log.w(TAG, "Silent authorization failed: status=%s",
                        ((ApiException) e).getStatusCode());
            } else {
                Log.w(TAG, "Silent authorization failed: %s", e.getClass().getSimpleName());
            }
            return null;
        }
    }

    @Nullable
    public static String extractBearerToken(@Nullable String authorizationHeader) {
        if (authorizationHeader == null) {
            return null;
        }
        String trimmed = authorizationHeader.trim();
        if (!trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = trimmed.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    public static void clearCachedToken(@Nullable Context context, @Nullable String accessToken) {
        if (context == null || accessToken == null || accessToken.isEmpty()) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return;
        }
        try {
            AuthorizationClient client = Identity.getAuthorizationClient(context.getApplicationContext());
            Tasks.await(client.clearToken(ClearTokenRequest.builder().setToken(accessToken).build()),
                    SILENT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            if (e instanceof ApiException) {
                Log.w(TAG, "Clear cached authorization token failed: status=%s",
                        ((ApiException) e).getStatusCode());
            } else {
                Log.w(TAG, "Clear cached authorization token failed: %s", e.getClass().getSimpleName());
            }
        }
    }

    public static boolean hasRequiredScope(@Nullable AuthorizationResult result, @NonNull String scopeName) {
        if (result == null) {
            return false;
        }
        List<String> grantedScopes = result.getGrantedScopes();
        return grantedScopes != null && grantedScopes.contains(scopeName);
    }

    /** Friendly classification of Google authorization errors for the sign-in screen. */
    public enum ErrorKind {
        CANCELLED,
        DEVELOPER_ERROR,
        NETWORK,
        PERMISSION_DENIED,
        SIGN_IN_REQUIRED,
        PLAY_SERVICES,
        OTHER
    }

    public static ErrorKind classify(@Nullable Throwable error) {
        int status = error instanceof ApiException ? ((ApiException) error).getStatusCode() : -1;
        if (status == CommonStatusCodes.DEVELOPER_ERROR || status == 12500
                || isUnregisteredOnApiConsole(error)) {
            return ErrorKind.DEVELOPER_ERROR;
        }
        if (status == CommonStatusCodes.CANCELED || status == 12501) {
            return isConfigurationCancellation(error)
                    ? ErrorKind.DEVELOPER_ERROR : ErrorKind.CANCELLED;
        }
        if (status == CommonStatusCodes.NETWORK_ERROR
                || status == CommonStatusCodes.TIMEOUT
                || error instanceof java.io.IOException) {
            return ErrorKind.NETWORK;
        }
        if (status == CommonStatusCodes.SIGN_IN_REQUIRED) {
            return ErrorKind.SIGN_IN_REQUIRED;
        }
        if (status == ConnectionResult.SERVICE_MISSING
                || status == ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED
                || status == ConnectionResult.SERVICE_DISABLED
                || status == ConnectionResult.SERVICE_INVALID) {
            return ErrorKind.PLAY_SERVICES;
        }
        return ErrorKind.OTHER;
    }

    /**
     * Google Play services reports an Android OAuth client whose package name and signing
     * certificate SHA-1 are missing from the Cloud console as status 8 with the detail
     * UNREGISTERED_ON_API_CONSOLE. That is a configuration error, not a generic failure.
     */
    private static boolean isUnregisteredOnApiConsole(@Nullable Throwable error) {
        if (!(error instanceof ApiException) || error.getMessage() == null) {
            return false;
        }
        String message = error.getMessage().toUpperCase(java.util.Locale.US);
        return message.contains("UNREGISTERED_ON_API_CONSOLE")
                || message.contains("UNREGISTERED ON API CONSOLE");
    }

    private static boolean isConfigurationCancellation(@Nullable Throwable error) {
        if (!(error instanceof ApiException) || error.getMessage() == null) {
            return false;
        }
        String message = error.getMessage().toLowerCase(java.util.Locale.US);
        return message.contains("reauth failed")
                || message.contains("not registered")
                || message.contains("sha-1")
                || message.contains("sha1")
                || message.contains("developer console")
                || message.contains("developer_error")
                || message.contains("oauth2.0");
    }
}
