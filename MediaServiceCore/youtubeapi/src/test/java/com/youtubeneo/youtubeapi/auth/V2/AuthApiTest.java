package com.youtubeneo.youtubeapi.auth.V2;

import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountInt;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountsList;
import com.youtubeneo.googlecommon.common.helpers.RetrofitHelper;
import com.youtubeneo.googlecommon.common.helpers.RetrofitOkHttpHelper;
import com.youtubeneo.googlecommon.common.helpers.tests.TestHelpers;
import com.youtubeneo.youtubeapi.test.CredentialTest;
import org.junit.Before;
import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowLog;
import retrofit2.Call;
import retrofit2.Response;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Category(CredentialTest.class)
public class AuthApiTest {
    private static final String RAW_JSON_AUTH_DATA = "{\"client_id\":\"test-client-id.apps.googleusercontent.com\"," +
            "\"client_secret\":\"test-client-secret\"," +
            "\"refresh_token\":\"test-refresh-token\"," +
            "\"grant_type\":\"refresh_token\"}";
    private static final String CLIENT_ID = "test-client-id.apps.googleusercontent.com";
    private static final String CLIENT_SECRET = "test-client-secret";
    private static final String REFRESH_TOKEN = "test-refresh-token";
    private AuthApi mService;

    @Before
    public void setUp() {
        System.setProperty("javax.net.ssl.trustStoreType", "JKS");

        ShadowLog.stream = System.out;

        mService = RetrofitHelper.create(AuthApi.class);

        RetrofitOkHttpHelper.getAuthHeaders().put("Authorization", TestHelpers.getAuthorization());
    }

    @Test
    public void testThatUserIsAuthenticated() throws IOException {
        Call<AccessToken> wrapper = mService.updateAccessToken(RAW_JSON_AUTH_DATA);

        Response<AccessToken> execute = wrapper.execute();

        AccessToken token = execute.body();

        assertEquals("Auth type Bearer", "Bearer", token.getTokenType());
        assertTrue("Token not null", token.getAccessToken().length() > 50);
    }

    @Test
    public void testThatUserCanRefreshToken() throws IOException {
        Call<AccessToken> wrapper = mService.updateAccessToken(
                AuthApiHelper.getAccessTokenQuery(REFRESH_TOKEN, CLIENT_ID, CLIENT_SECRET)
        );

        Response<AccessToken> execute = wrapper.execute();

        AccessToken token = execute.body();

        assertEquals("Auth type Bearer", "Bearer", token.getTokenType());
        assertTrue("Token not null", token.getAccessToken().length() > 50);
    }

    @Test
    public void testThatAccountsListNotEmpty() {
        Call<AccountsList> wrapper = mService.getAccountsList(AuthApiHelper.getAccountsListQuery());

        AccountsList accountsList = RetrofitHelper.get(wrapper);

        AccountInt selectedAccount = null;

        for (AccountInt account : accountsList.getAccounts()) {
            if (account.isSelected()) {
                selectedAccount = account;
                break;
            }
        }

        assertNotNull("Account not null", selectedAccount);
        assertNotNull("Account contains Name", selectedAccount.getName());
        assertNotNull("Account contains Thumbnails", selectedAccount.getThumbnails());
    }

}
