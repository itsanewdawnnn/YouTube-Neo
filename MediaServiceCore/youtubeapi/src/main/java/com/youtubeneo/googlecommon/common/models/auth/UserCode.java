package com.youtubeneo.googlecommon.common.models.auth;

import com.youtubeneo.googlecommon.common.converters.jsonpath.JsonPath;

/**
 * Response of the OAuth 2.0 device authorization endpoint.
 * https://developers.google.com/identity/protocols/oauth2/limited-input-device#device-authorization-response
 */
public class UserCode extends ErrorResponse {
    @JsonPath("$.device_code")
    private String mDeviceCode;

    /** Code the user confirms on the verification page. Example: XWY-QRL-MNH */
    @JsonPath("$.user_code")
    private String mUserCode;

    @JsonPath("$.expires_in")
    private int mExpiresIn;

    /** Seconds between token polls requested by the server. */
    @JsonPath("$.interval")
    private int mInterval;

    @JsonPath("$.verification_url")
    private String mVerificationUrl;

    public String getDeviceCode() {
        return mDeviceCode;
    }

    public String getUserCode() {
        return mUserCode != null ? mUserCode.trim() : null;
    }

    public String getVerificationUrl() {
        return mVerificationUrl;
    }

    public int getInterval() {
        return mInterval;
    }

    public int getExpiresIn() {
        return mExpiresIn;
    }
}
