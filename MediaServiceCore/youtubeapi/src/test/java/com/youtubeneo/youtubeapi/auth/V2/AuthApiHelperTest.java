package com.youtubeneo.youtubeapi.auth.V2;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AuthApiHelperTest {
    @Test
    public void appScopeUsesCurrentYouTubeScope() {
        assertEquals("https://www.googleapis.com/auth/youtube", AuthApiHelper.APP_SCOPE);
    }

    @Test
    public void appScopeDoesNotUseRetiredPaidContentScope() {
        assertFalse(AuthApiHelper.APP_SCOPE.contains("youtube-paid-content"));
    }

    @Test
    public void refreshTokenQueryIncludesAllParameters() {
        String query = AuthApiHelper.getRefreshTokenQuery(
                "device-code", "client-id", "client-secret");

        assertTrue(query.contains("\"code\":\"device-code\""));
        assertTrue(query.contains("\"client_id\":\"client-id\""));
        assertTrue(query.contains("\"client_secret\":\"client-secret\""));
        assertTrue(query.contains("\"grant_type\":\"http://oauth.net/grant_type/device/1.0\""));
    }
}
