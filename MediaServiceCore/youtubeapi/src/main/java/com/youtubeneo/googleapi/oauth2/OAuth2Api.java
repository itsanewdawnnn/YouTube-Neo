package com.youtubeneo.googleapi.oauth2;

import com.youtubeneo.googlecommon.common.models.auth.AccessToken;
import com.youtubeneo.googlecommon.common.converters.jsonpath.WithJsonPath;

import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.POST;

/**
 * https://developers.google.com/identity/protocols/oauth2/limited-input-device
 */
@WithJsonPath
interface OAuth2Api {
    @FormUrlEncoded
    @POST("https://oauth2.googleapis.com/token")
    Call<AccessToken> updateAccessToken(@Field("client_id") String clientId, @Field("client_secret") String clientSecret,
                                        @Field("grant_type") String grantType, @Field("refresh_token") String refreshToken);
}
