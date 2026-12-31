package com.youtubeneo.googleapi.oauth2;

import com.youtubeneo.googlecommon.common.constants.ConstantsService;
import com.youtubeneo.googlecommon.common.constants.data.ConstantsResult;
import com.youtubeneo.googlecommon.common.helpers.RetrofitHelper;
import com.youtubeneo.googlecommon.common.models.auth.AccessToken;

import retrofit2.Call;

public class OAuth2Service {
    private static OAuth2Service sInstance;
    private final OAuth2Api mOAuth2Api;

    private OAuth2Service() {
        mOAuth2Api = RetrofitHelper.create(OAuth2Api.class);
    }

    public static OAuth2Service instance() {
        if (sInstance == null) {
            sInstance = new OAuth2Service();
        }

        return sInstance;
    }

    public AccessToken updateAccessToken(String refreshToken) {
        Call<AccessToken> wrapper = mOAuth2Api.updateAccessToken(getClientId(), getClientSecret(), OAuth2ApiHelper.GRANT_TYPE_REFRESH, refreshToken);
        return RetrofitHelper.getWithErrors(wrapper);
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
