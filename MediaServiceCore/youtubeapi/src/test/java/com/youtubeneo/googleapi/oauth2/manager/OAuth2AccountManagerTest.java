package com.youtubeneo.googleapi.oauth2.manager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount;
import com.youtubeneo.sharedutils.prefs.GlobalPreferences;
import com.youtubeneo.sharedutils.security.TokenCipher;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.security.KeyPair;
import java.security.KeyPairGenerator;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class OAuth2AccountManagerTest {

    private static final class TestKeyProvider implements TokenCipher.KeyProvider {
        private final SecretKey mAesKey;

        TestKeyProvider() throws Exception {
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(256);
            mAesKey = generator.generateKey();
        }

        @Override
        public boolean useAesGcm() {
            return true;
        }

        @Override
        public SecretKey aesKey() {
            return mAesKey;
        }

        @Override
        public KeyPair rsaKey() throws Exception {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        }
    }

    @Before
    public void setUp() throws Exception {
        TokenCipher.setKeyProviderForTests(new TestKeyProvider());
        GlobalPreferences.sInstance = null;
        GlobalPreferences.instance(RuntimeEnvironment.getApplication());
        GlobalPreferences.sInstance.putString("oauth2_account_data", null);
        Field instance = OAuth2AccountManager.class.getDeclaredField("sInstance");
        instance.setAccessible(true);
        instance.set(null, null);
    }

    @After
    public void tearDown() {
        TokenCipher.resetKeyProviderForTests();
    }

    @Test
    public void driveAccessTokenSignInPersistsSelectedAccount() throws Exception {
        OAuth2AccountManager manager = OAuth2AccountManager.instance();
        manager.signInWithAccessToken("drive-access-token", 123456789L);

        YouTubeAccount selected = (YouTubeAccount) manager.getSelectedAccount();
        assertNotNull(selected);
        assertTrue(selected.isGoogleAuthorizationAccount());
        assertNull(selected.getRefreshToken());
        assertEquals("drive-access-token", selected.getAccessToken());
        assertEquals(123456789L, selected.getAccessTokenExpiresAtMs());

        Field instance = OAuth2AccountManager.class.getDeclaredField("sInstance");
        instance.setAccessible(true);
        instance.set(null, null);
        OAuth2AccountManager restoredManager = OAuth2AccountManager.instance();
        restoredManager.init();

        YouTubeAccount restored = (YouTubeAccount) restoredManager.getSelectedAccount();
        assertNotNull(restored);
        assertEquals("drive-access-token", restored.getAccessToken());
        assertEquals(123456789L, restored.getAccessTokenExpiresAtMs());
        assertFalse(restored.hasFreshAccessToken(200000000L));
    }

    @Test
    public void driveSignInRejectsBlankAccessToken() {
        OAuth2AccountManager manager = OAuth2AccountManager.instance();
        try {
            manager.signInWithAccessToken("", 123456789L);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertNull(manager.getSelectedAccount());
        }
    }
}
