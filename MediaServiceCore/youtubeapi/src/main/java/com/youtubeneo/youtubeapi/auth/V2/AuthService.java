package com.youtubeneo.youtubeapi.auth.V2;

import androidx.annotation.Nullable;

import com.youtubeneo.googlecommon.common.helpers.RetrofitHelper;
import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.common.models.auth.UserCode;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountInt;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountsList;
import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.youtubeapi.app.AppService;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

/**
 * OAuth client for Google accounts on YouTube. The device-code flow uses the OAuth client
 * that YouTube's own TV app ships in its client script (the same approach SmartTube uses),
 * so sign-in does not need a separately registered Android OAuth client.
 */
public class AuthService {
    private static final String TAG = AuthService.class.getSimpleName();
    private static AuthService sInstance;
    private final AuthApi mAuthApi;
    private final AppService mAppService;

    private AuthService() {
        mAuthApi = RetrofitHelper.create(AuthApi.class);
        mAppService = AppService.instance();
    }

    public static AuthService instance() {
        if (sInstance == null) {
            sInstance = new AuthService();
        }

        return sInstance;
    }

    /**
     * Returns the device code and the user code that Google's device page asks the user to
     * confirm. The caller opens the verification page with the code already filled in.
     */
    public UserCode getUserCode() {
        String clientId = getClientId();
        if (clientId == null || clientId.isEmpty()) {
            throw new IllegalStateException("Google sign-in is unavailable");
        }

        Call<UserCode> wrapper = mAuthApi.getUserCode(AuthApiHelper.getUserCodeQuery(clientId));
        UserCode userCode = RetrofitHelper.get(wrapper);
        if (userCode == null || userCode.getDeviceCode() == null || userCode.getDeviceCode().isEmpty()
                || userCode.getUserCode() == null || userCode.getUserCode().isEmpty()) {
            String error = userCode != null ? userCode.getError() : null;
            throw new IllegalStateException(error != null ? error : "Google sign-in is unavailable");
        }
        return userCode;
    }

    /**
     * Exchanges the device code for tokens once the user approved it. Pending and terminal OAuth
     * errors are returned in the error field of the result instead of throwing.
     */
    public AccessToken getAccessToken(String deviceCode) {
        String clientId = getClientId();
        String clientSecret = getClientSecret();
        if (clientId == null || clientSecret == null) {
            throw new IllegalStateException("Google sign-in is unavailable");
        }

        Call<AccessToken> wrapper = mAuthApi.getAccessToken(
                AuthApiHelper.getRefreshTokenQuery(deviceCode, clientId, clientSecret)
        );
        Response<AccessToken> response = RetrofitHelper.getResponse(wrapper);
        if (response == null) {
            return null;
        }
        if (response.isSuccessful() && response.body() != null) {
            return response.body();
        }

        // OAuth token errors (authorization_pending, access_denied, expired_token, slow_down)
        // may arrive as HTTP 4xx JSON in the error body. Retrofit leaves body() null there, so
        // read the OAuth error field explicitly to let polling decide what to do next.
        if (response.errorBody() != null) {
            try (ResponseBody errorBody = response.errorBody()) {
                Type mapType = new TypeToken<Map<String, Object>>() {}.getType();
                Map<String, Object> data = new Gson().fromJson(errorBody.string(), mapType);
                Object error = data != null ? data.get("error") : null;
                if (error instanceof String) {
                    AccessToken token = new AccessToken();
                    token.setError((String) error);
                    return token;
                }
            } catch (Exception e) {
                Log.e(TAG, "Can't parse token error: %s", e.getMessage());
            }
        }

        return response.body();
    }

    /** Returns a fresh access token for a stored refresh token. */
    public AccessToken updateAccessToken(String refreshToken) {
        Call<AccessToken> wrapper = mAuthApi.updateAccessToken(
                AuthApiHelper.getAccessTokenQuery(refreshToken, getClientId(), getClientSecret())
        );
        return RetrofitHelper.getWithErrors(wrapper);
    }

    public AccessToken updateAccessTokenRaw(String rawJsonAuthData) {
        Call<AccessToken> wrapper = mAuthApi.updateAccessToken(rawJsonAuthData);
        return RetrofitHelper.get(wrapper);
    }

    /** Lets the caller cancel a waiting poll promptly when the user leaves the sign-in screen. */
    public interface Cancellation {
        boolean isCancelled();
    }

    /**
     * Polls Google until the user approves or denies the device code, the code expires, or the
     * bounded wait ends. A denial or expiry ends the poll immediately.
     */
    public AccessToken getAccessTokenWait(String deviceCode, int intervalSeconds, int expiresInSeconds,
                                          @Nullable Cancellation cancellation)
            throws InterruptedException {
        long startMs = System.currentTimeMillis();
        int interval = DeviceCodePollPolicy.initialIntervalSeconds(intervalSeconds);
        long deadlineMs = DeviceCodePollPolicy.deadlineMs(startMs, expiresInSeconds);
        AccessToken tokenResult = null;
        String lastError = null;

        while (true) {
            checkCancelled(cancellation);

            long remainingMs = deadlineMs - System.currentTimeMillis();
            if (remainingMs <= 0) {
                break;
            }

            sleepInterruptibly(Math.min(interval * 1000L, remainingMs), cancellation);
            checkCancelled(cancellation);

            try {
                tokenResult = getAccessToken(deviceCode);
            } catch (IllegalStateException e) {
                // RetrofitHelper wraps IOException. A failed poll (e.g. a short network drop
                // while the browser is in front) must not end the wait: the user may have
                // already approved.
                checkCancelled(cancellation);
                Log.e(TAG, "Token poll failed, retrying: %s", e.getMessage());
                continue;
            }
            checkCancelled(cancellation);

            lastError = tokenResult != null ? tokenResult.getError() : null;
            DeviceCodePollPolicy.Decision decision = DeviceCodePollPolicy.decide(
                    tokenResult != null ? tokenResult.getRefreshToken() : null,
                    lastError);

            if (decision == DeviceCodePollPolicy.Decision.SUCCESS) {
                return tokenResult;
            }
            if (decision == DeviceCodePollPolicy.Decision.PENDING) {
                if (DeviceCodePollPolicy.ERROR_SLOW_DOWN.equals(lastError)) {
                    interval = DeviceCodePollPolicy.slowDownIntervalSeconds(interval);
                }
                continue;
            }

            String error = DeviceCodePollPolicy.terminalError(decision, lastError);
            Log.e(TAG, "Sign-in stopped: %s", error);
            throw new IllegalStateException(error);
        }

        Log.e(TAG, "Sign-in code expired before approval");
        throw new IllegalStateException(DeviceCodePollPolicy.ERROR_EXPIRED_TOKEN);
    }

    private static void checkCancelled(@Nullable Cancellation cancellation) throws InterruptedException {
        if (Thread.currentThread().isInterrupted()
                || (cancellation != null && cancellation.isCancelled())) {
            throw new InterruptedException("Sign-in cancelled");
        }
    }

    /** Sleeps in short chunks so cancellation stops the poll without waiting a full interval. */
    private static void sleepInterruptibly(long totalMs, @Nullable Cancellation cancellation)
            throws InterruptedException {
        long remaining = totalMs;
        while (remaining > 0) {
            checkCancelled(cancellation);
            long chunk = Math.min(remaining, 100L);
            Thread.sleep(chunk);
            remaining -= chunk;
        }
    }

    /**
     * NOTE: Requires the auth header to be set before the call
     */
    @Nullable
    public List<AccountInt> getAccounts() {
        Call<AccountsList> wrapper = mAuthApi.getAccountsList(AuthApiHelper.getAccountsListQuery());

        AccountsList accountsList = RetrofitHelper.getWithErrors(wrapper);

        return accountsList != null ? accountsList.getAccounts() : null;
    }

    private String getClientId() {
        return mAppService.getClientId();
    }

    private String getClientSecret() {
        return mAppService.getClientSecret();
    }
}
