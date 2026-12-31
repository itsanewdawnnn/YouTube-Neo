package com.youtubeneo.googleapi.oauth2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.youtubeneo.googlecommon.common.constants.ConstantsService;
import com.youtubeneo.googlecommon.common.constants.data.ConstantsResult;
import com.youtubeneo.googlecommon.common.helpers.RetrofitHelper;
import com.youtubeneo.googlecommon.common.helpers.RetrofitOkHttpHelper;
import com.youtubeneo.googlecommon.common.helpers.tests.ApiKeys;
import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.youtubeapi.test.CredentialTest;

import org.junit.Before;
import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowLog;

import retrofit2.Call;

@RunWith(RobolectricTestRunner.class)
@Category(CredentialTest.class)
public class OAuth2ApiTest {
    private OAuth2Api mService;

    @Before
    public void setUp() {
        System.setProperty("javax.net.ssl.trustStoreType", "JKS");

        ShadowLog.stream = System.out;

        mService = RetrofitHelper.create(OAuth2Api.class);

        RetrofitOkHttpHelper.setDisableCompression(true);
        RetrofitOkHttpHelper.getAuthHeaders().clear();
    }

    @Test
    public void testThatUserCanUpdateAccessToken() {
        Call<AccessToken> wrapper = mService.updateAccessToken(getClientId(), getClientSecret(), OAuth2ApiHelper.GRANT_TYPE_REFRESH, ApiKeys.REFRESH_TOKEN);

        AccessToken token = RetrofitHelper.getWithErrors(wrapper);

        assertEquals("Auth type Bearer", "Bearer", token.getTokenType());
        assertTrue("Token not null", token.getAccessToken().length() > 50);
    }

    private String getClientId() {
        ConstantsResult constants = ConstantsService.getConstants();
        return constants != null ? constants.getClientId() : null;
    }

    private String getClientSecret() {
        ConstantsResult constants = ConstantsService.getConstants();
        return constants != null ? constants.getClientSecret() : null;
    }
}
