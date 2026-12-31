package com.youtubeneo.youtubeapi.auth.V2;

import androidx.annotation.Nullable;

import com.youtubeneo.googlecommon.common.constants.ConstantsService;
import com.youtubeneo.googlecommon.common.constants.data.ConstantsResult;
import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountInt;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountsList;
import com.youtubeneo.googlecommon.common.helpers.RetrofitHelper;
import retrofit2.Call;

import java.util.List;

public class AuthService {
    private static AuthService sInstance;
    private final AuthApi mAuthApi;

    private AuthService() {
        mAuthApi = RetrofitHelper.create(AuthApi.class);
    }

    public static AuthService instance() {
        if (sInstance == null) {
            sInstance = new AuthService();
        }

        return sInstance;
    }

    public AccessToken updateAccessToken(String refreshToken) {
        Call<AccessToken> wrapper = mAuthApi.updateAccessToken(
                AuthApiHelper.getAccessTokenQuery(refreshToken,
                        getClientId(),
                        getClientSecret())
        );
        return RetrofitHelper.getWithErrors(wrapper);
    }

    public AccessToken updateAccessTokenRaw(String rawJsonAuthData) {
        Call<AccessToken> wrapper = mAuthApi.updateAccessToken(rawJsonAuthData);
        return RetrofitHelper.get(wrapper);
    }

    /**
     * NOTE: Requires the auth header to be set before the call
     */
    @Nullable
    public List<AccountInt> getAccounts() {
        Call<AccountsList> wrapper = mAuthApi.getAccountsList(AuthApiHelper.getAccountsListQuery());

        AccountsList accountsList = RetrofitHelper.get(wrapper);

        return accountsList != null ? accountsList.getAccounts() : null;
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
