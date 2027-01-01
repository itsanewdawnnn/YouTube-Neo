package com.youtubeneo.youtubeapi.service.internal;

import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount;
import com.youtubeneo.mediaserviceinterfaces.oauth.Account;
import com.youtubeneo.sharedutils.prefs.GlobalPreferences;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.File;
import java.lang.reflect.Field;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class YouTubeAccountManagerInitTest {
    @Before
    public void setUp() throws Exception {
        GlobalPreferences.sInstance = null;
        GlobalPreferences.instance(RuntimeEnvironment.getApplication());
        Field instance = YouTubeAccountManager.class.getDeclaredField("sInstance");
        instance.setAccessible(true);
        instance.set(null, null);
        File data = new File(RuntimeEnvironment.getApplication().getFilesDir(),
                "global_prefs/media_service_account_data");
        if (data.exists()) {
            data.delete();
        }
        GlobalPreferences.sInstance.putString("media_service_account_data", null);
    }

    private static void storeAccounts(String data) {
        GlobalPreferences.sInstance.putString("media_service_account_data", data);
    }

    @Test
    public void restoredAccountIsVisibleBeforeAsyncInitRuns() {
        String data = YouTubeAccount.fromToken("refresh-1").toString();
        storeAccounts(data);
        assertEquals(data, GlobalPreferences.sInstance.getMediaServiceAccountData());

        YouTubeAccountManager manager = YouTubeAccountManager.instance(null);

        Account selected = manager.getSelectedAccount();
        assertNotNull(selected);
        assertEquals("refresh-1", ((YouTubeAccount) selected).getRefreshToken());
    }

    @Test
    public void initDoesNotEraseAccountsAddedAtRuntime() {
        storeAccounts(YouTubeAccount.fromToken("refresh-1").toString());
        YouTubeAccountManager manager = YouTubeAccountManager.instance(null);

        Account selected = manager.getSelectedAccount();
        storeAccounts(YouTubeAccount.fromToken("refresh-2").toString());
        manager.init();

        assertEquals("refresh-1", ((YouTubeAccount) manager.getSelectedAccount()).getRefreshToken());
        assertEquals(selected, manager.getSelectedAccount());
    }

    @Test
    public void noAccountMeansSignedOut() {
        YouTubeAccountManager manager = YouTubeAccountManager.instance(null);

        assertNull(manager.getSelectedAccount());
    }

    @Test
    public void restoredGoogleAuthorizationSessionKeepsAccessToken() {
        YouTubeAccount account = YouTubeAccount.fromToken(null);
        account.setAccessToken("google-access-token", 123456789L);
        storeAccounts(account.toString());

        YouTubeAccountManager manager = YouTubeAccountManager.instance(null);
        YouTubeAccount selected = (YouTubeAccount) manager.getSelectedAccount();

        assertNotNull(selected);
        assertNull(selected.getRefreshToken());
        assertTrue(selected.isGoogleAuthorizationAccount());
        assertEquals("google-access-token", selected.getAccessToken());
        assertEquals(123456789L, selected.getAccessTokenExpiresAtMs());
        assertTrue(selected.hasFreshAccessToken(100000L));
        assertFalse(selected.hasFreshAccessToken(123456789L));
    }

    @Test
    public void restoredLegacyRefreshTokenAccountRemainsCompatible() {
        storeAccounts(YouTubeAccount.fromToken("legacy-refresh-token").toString());

        YouTubeAccountManager manager = YouTubeAccountManager.instance(null);
        YouTubeAccount selected = (YouTubeAccount) manager.getSelectedAccount();

        assertNotNull(selected);
        assertEquals("legacy-refresh-token", selected.getRefreshToken());
        assertFalse(selected.isGoogleAuthorizationAccount());
    }
}
