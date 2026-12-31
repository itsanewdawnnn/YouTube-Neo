package com.youtubeneo.youtubeapi.auth.V2;

import com.youtubeneo.youtubeapi.common.helpers.PostDataHelper;
import com.youtubeneo.youtubeapi.service.internal.MediaServiceData;

public class AuthApiHelper {
    private static final String ACCESS_TOKEN = "{\"refresh_token\":\"%s\",\"client_id\":\"%s\",\"client_secret\":\"%s\",\"grant_type\":\"%s\"}";
    private static final String GRANT_TYPE_REFRESH = "refresh_token";

    public static String getAccountsListQuery() {
        return PostDataHelper.createQueryTV("\"accountReadMask\":{\"returnOwner\":true,\"returnBrandAccounts\":true,\"returnPersonaAccounts\":false}");
    }

    public static String getAccessTokenQuery(String refreshToken, String clientId, String clientSecret) {
        return String.format(ACCESS_TOKEN, refreshToken, clientId, clientSecret, GRANT_TYPE_REFRESH);
    }
}
