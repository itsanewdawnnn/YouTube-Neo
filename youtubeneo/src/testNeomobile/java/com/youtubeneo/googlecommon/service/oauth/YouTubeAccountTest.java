package com.youtubeneo.googlecommon.service.oauth;

import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class YouTubeAccountTest {
    @Test
    public void mergeCopiesMissingProfileFields() throws Exception {
        YouTubeAccount target = YouTubeAccount.fromToken("token");
        YouTubeAccount origin = YouTubeAccount.fromToken("token");
        set(origin, "mName", "Alice");
        set(origin, "mImageUrl", "https://yt4.ggpht.com/avatar");
        set(origin, "mChannelName", "Alice Channel");

        target.merge(origin);

        assertEquals("Alice", target.getName());
        assertEquals("https://yt4.ggpht.com/avatar", target.getAvatarImageUrl());
        assertEquals("Alice Channel", target.getChannelName());
    }

    @Test
    public void mergeKeepsExistingProfileFields() throws Exception {
        YouTubeAccount target = YouTubeAccount.fromToken("token");
        YouTubeAccount origin = YouTubeAccount.fromToken("token");
        set(target, "mName", "Target");
        set(target, "mImageUrl", "https://yt4.ggpht.com/target");
        set(origin, "mName", "Origin");
        set(origin, "mImageUrl", "https://yt4.ggpht.com/origin");

        target.merge(origin);

        assertEquals("Target", target.getName());
        assertEquals("https://yt4.ggpht.com/target", target.getAvatarImageUrl());
    }

    @Test
    public void mergeFillsEmptyAvatarFromOrigin() throws Exception {
        YouTubeAccount target = YouTubeAccount.fromToken("token");
        YouTubeAccount origin = YouTubeAccount.fromToken("token");
        set(target, "mImageUrl", "");
        set(origin, "mImageUrl", "https://yt4.ggpht.com/avatar");

        target.merge(origin);

        assertEquals("https://yt4.ggpht.com/avatar", target.getAvatarImageUrl());
    }

    @Test
    public void fromStringFixesAvatarHost() throws Exception {
        YouTubeAccount source = YouTubeAccount.fromToken("token");
        set(source, "mName", "Alice");
        set(source, "mImageUrl", "https://yt3.ggpht.com/avatar");

        YouTubeAccount parsed = YouTubeAccount.from(source.toString());

        assertEquals("https://yt4.ggpht.com/avatar", parsed.getAvatarImageUrl());
    }

    @Test
    public void fromTokenHasNoAvatar() {
        assertNull(YouTubeAccount.fromToken("token").getAvatarImageUrl());
    }

    @Test
    public void persistedAccountRoundTripKeepsRefreshTokenAndSelection() throws Exception {
        YouTubeAccount source = YouTubeAccount.fromToken("refresh-token");
        set(source, "mId", 7);
        set(source, "mName", "Alice");
        set(source, "mEmail", "alice@example.com");
        set(source, "mPageIdToken", "page-id");

        YouTubeAccount restored = YouTubeAccount.from(source.toString());

        assertEquals("refresh-token", restored.getRefreshToken());
        assertEquals("Alice", restored.getName());
        assertEquals("alice@example.com", restored.getEmail());
        assertEquals("page-id", restored.getPageIdToken());
        assertEquals(true, restored.isSelected());
        assertEquals(7, restored.getId());
    }

    @Test
    public void persistedGoogleAuthorizationAccountRoundTripKeepsAccessToken() throws Exception {
        YouTubeAccount source = YouTubeAccount.fromToken(null);
        source.setAccessToken("access-token", 123456789L);
        set(source, "mName", "Alice");
        set(source, "mEmail", "alice@example.com");

        YouTubeAccount restored = YouTubeAccount.from(source.toString());

        assertEquals("access-token", restored.getAccessToken());
        assertEquals(123456789L, restored.getAccessTokenExpiresAtMs());
        assertNull(restored.getRefreshToken());
        assertEquals("Alice", restored.getName());
        assertEquals("alice@example.com", restored.getEmail());
        assertEquals(true, restored.isGoogleAuthorizationAccount());
    }

    @Test
    public void googleAuthorizationAccountsCompareByIdentityNotEphemeralToken() throws Exception {
        YouTubeAccount first = YouTubeAccount.fromToken(null);
        first.setAccessToken("token-a", 1000L);
        set(first, "mName", "A");
        set(first, "mEmail", "a@example.com");
        set(first, "mPageIdToken", "page-1");
        YouTubeAccount refreshed = YouTubeAccount.fromToken(null);
        refreshed.setAccessToken("token-b", 2000L);
        set(refreshed, "mName", "A");
        set(refreshed, "mEmail", "a@example.com");
        set(refreshed, "mPageIdToken", "page-1");

        assertEquals(first, refreshed);

        YouTubeAccount otherChannel = YouTubeAccount.fromToken(null);
        otherChannel.setAccessToken("token-c", 3000L);
        set(otherChannel, "mName", "A");
        set(otherChannel, "mEmail", "a@example.com");
        set(otherChannel, "mPageIdToken", "page-2");
        org.junit.Assert.assertNotEquals(first, otherChannel);

        YouTubeAccount firstOwner = YouTubeAccount.fromToken(null);
        firstOwner.setAccessToken("token-d", 4000L);
        set(firstOwner, "mName", "Owner One");
        set(firstOwner, "mEmail", "one@example.com");
        YouTubeAccount otherOwner = YouTubeAccount.fromToken(null);
        otherOwner.setAccessToken("token-e", 5000L);
        set(otherOwner, "mName", "Owner Two");
        set(otherOwner, "mEmail", "two@example.com");
        org.junit.Assert.assertNotEquals(firstOwner, otherOwner);
    }

    @Test
    public void freshAccessTokenHonorsRefreshMargin() throws Exception {
        YouTubeAccount account = YouTubeAccount.fromToken(null);
        account.setAccessToken("token", 1_000_000L);

        assertEquals(true, account.hasFreshAccessToken(100_000L));
        assertEquals(false, account.hasFreshAccessToken(800_000L));
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
