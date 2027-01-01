package com.youtubeneo.youtubeapi.auth.V2;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class AuthApiHelperDeviceTest {
    @Test
    public void refreshTokenQuery_hasDeviceGrantAndCredentials() {
        String query = AuthApiHelper.getRefreshTokenQuery(
                "device-code", "client-id.apps.googleusercontent.com", "client-secret");
        assertTrue(query.contains("\"code\":\"device-code\""));
        assertTrue(query.contains("\"client_id\":\"client-id.apps.googleusercontent.com\""));
        assertTrue(query.contains("\"client_secret\":\"client-secret\""));
        assertTrue(query.contains("\"grant_type\":\"http://oauth.net/grant_type/device/1.0\""));
    }

    @Test
    public void accessTokenQuery_hasRefreshGrant() {
        String query = AuthApiHelper.getAccessTokenQuery(
                "refresh-token", "client-id", "client-secret");
        assertTrue(query.contains("\"refresh_token\":\"refresh-token\""));
        assertTrue(query.contains("\"grant_type\":\"refresh_token\""));
    }

    @Test
    public void appScope_isYouTubeReadWriteScope() {
        assertTrue(AuthApiHelper.getAppScope().contains("https://www.googleapis.com/auth/youtube"));
    }
}
