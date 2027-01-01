package com.youtubeneo.youtubeapi.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.youtubeneo.googlecommon.common.models.auth.AuthHeader;
import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

public class YouTubeSignInServiceTest {

    private static final long NOW_MS = 1_000_000L;

    private static AuthHeader header(String token) {
        return new AuthHeader("Bearer " + token, NOW_MS, NOW_MS + 60L * 60L * 1_000L);
    }

    private static YouTubeAccount accountWithPageId(String pageId) throws Exception {
        YouTubeAccount account = YouTubeAccount.fromToken("refresh-token");
        Field pageIdField = YouTubeAccount.class.getDeclaredField("mPageIdToken");
        pageIdField.setAccessible(true);
        pageIdField.set(account, pageId);
        return account;
    }

    @Test
    public void freshInstallSignInSendsAuthorizationWithoutSelectedAccount() {
        Map<String, String> headers = new HashMap<>();

        YouTubeSignInService.applyAuthorizationHeaders(headers, header("new-token"), null, true);

        assertEquals("Bearer new-token", headers.get("Authorization"));
        assertFalse(headers.containsKey("X-Goog-Pageid"));
    }

    @Test
    public void pendingSignInDoesNotReuseOldAccountPageId() throws Exception {
        Map<String, String> headers = new HashMap<>();
        YouTubeAccount oldAccount = accountWithPageId("old-page");

        YouTubeSignInService.applyAuthorizationHeaders(headers, header("new-token"), oldAccount, true);

        assertEquals("Bearer new-token", headers.get("Authorization"));
        assertFalse(headers.containsKey("X-Goog-Pageid"));
    }

    @Test
    public void normalSessionIncludesAccountPageId() throws Exception {
        Map<String, String> headers = new HashMap<>();
        YouTubeAccount account = accountWithPageId("page-1");

        YouTubeSignInService.applyAuthorizationHeaders(headers, header("session-token"), account, false);

        assertEquals("Bearer session-token", headers.get("Authorization"));
        assertEquals("page-1", headers.get("X-Goog-Pageid"));
    }

    @Test
    public void missingAuthHeaderClearsStaleHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer old-token");
        headers.put("X-Goog-Pageid", "old-page");

        YouTubeSignInService.applyAuthorizationHeaders(headers, null, null, false);

        assertTrue(headers.isEmpty());
    }
}
