package com.youtubeneo.youtubeapi.auth.V2;

/**
 * Pure decision rules for polling the OAuth device-code token endpoint (RFC 8628).
 */
public final class DeviceCodePollPolicy {
    public static final String ERROR_AUTHORIZATION_PENDING = "authorization_pending";
    public static final String ERROR_SLOW_DOWN = "slow_down";
    public static final String ERROR_ACCESS_DENIED = "access_denied";
    public static final String ERROR_EXPIRED_TOKEN = "expired_token";

    public static final int DEFAULT_INTERVAL_SECONDS = 5;
    public static final int SLOW_DOWN_INCREMENT_SECONDS = 5;
    public static final int DEFAULT_POLL_SECONDS = 10 * 60;
    public static final int MAX_POLL_SECONDS = 30 * 60;

    public enum Decision {
        SUCCESS,
        PENDING,
        DENIED,
        EXPIRED,
        FAILED
    }

    private DeviceCodePollPolicy() {
    }

    public static Decision decide(String refreshToken, String error) {
        if (refreshToken != null && !refreshToken.isEmpty()) {
            return Decision.SUCCESS;
        }
        if (error == null || error.isEmpty() || ERROR_AUTHORIZATION_PENDING.equals(error)
                || ERROR_SLOW_DOWN.equals(error)) {
            return Decision.PENDING;
        }
        if (ERROR_ACCESS_DENIED.equals(error)) {
            return Decision.DENIED;
        }
        if (ERROR_EXPIRED_TOKEN.equals(error)) {
            return Decision.EXPIRED;
        }
        return Decision.FAILED;
    }

    public static int initialIntervalSeconds(int serverIntervalSeconds) {
        return serverIntervalSeconds > 0 ? serverIntervalSeconds : DEFAULT_INTERVAL_SECONDS;
    }

    public static int slowDownIntervalSeconds(int currentIntervalSeconds) {
        return Math.max(currentIntervalSeconds, 1) + SLOW_DOWN_INCREMENT_SECONDS;
    }

    public static long deadlineMs(long startMs, int expiresInSeconds) {
        long maxSeconds = expiresInSeconds > 0 ? expiresInSeconds : DEFAULT_POLL_SECONDS;
        maxSeconds = Math.min(maxSeconds, MAX_POLL_SECONDS);
        return startMs + maxSeconds * 1000L;
    }

    public static String terminalError(Decision decision, String error) {
        if (decision == Decision.DENIED) {
            return ERROR_ACCESS_DENIED;
        }
        if (decision == Decision.EXPIRED) {
            return ERROR_EXPIRED_TOKEN;
        }
        return error != null && !error.isEmpty() ? error : "Sign-in failed";
    }
}
