package com.youtubeneo.app.mobile.offline;

import com.youtubeneo.app.mobile.YouTubeUrls;
import com.youtubeneo.youtubeapi.innertube.utils.AndroidClientConfig;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * The 360p fallback behind {@link OfflineEngineResolver}: one unauthenticated /player call with the
 * Android client, whose muxed MP4 (itag 18) is served as plain ranged HTTP.
 */
public final class OfflineResolver {
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient mClient;

    public OfflineResolver(OkHttpClient client) {
        mClient = client;
    }

    // One shared client: each OkHttpClient owns a connection pool and dispatcher threads.
    private static final OkHttpClient SHARED_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    public static OkHttpClient sharedClient() {
        return SHARED_CLIENT;
    }

    static String requestBody(String videoId) {
        // videoId is validated by OfflineStore.sanitize before it gets here.
        return "{\"context\":{\"client\":{\"clientName\":\"ANDROID\",\"clientVersion\":\"" + AndroidClientConfig.CLIENT_VERSION
                + "\",\"androidSdkVersion\":" + AndroidClientConfig.SDK_VERSION + ",\"osName\":\"Android\",\"osVersion\":\"" + AndroidClientConfig.OS_VERSION + "\","
                + "\"hl\":\"en\",\"gl\":\"US\",\"userAgent\":\"" + AndroidClientConfig.USER_AGENT + "\"}},"
                + "\"videoId\":\"" + videoId + "\",\"racyCheckOk\":true,\"contentCheckOk\":true}";
    }

    public OfflinePlayerResponse resolve(String videoId) throws IOException {
        OfflineStore.sanitize(videoId);
        Request request = new Request.Builder()
                .url(YouTubeUrls.PLAYER_API + AndroidClientConfig.API_KEY + "&prettyPrint=false")
                .header("User-Agent", AndroidClientConfig.USER_AGENT)
                .header("X-YouTube-Client-Name", "3")
                .header("X-YouTube-Client-Version", AndroidClientConfig.CLIENT_VERSION)
                .post(RequestBody.create(JSON, requestBody(videoId)))
                .build();
        Response response = mClient.newCall(request).execute();
        try {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("player HTTP " + response.code());
            }
            return OfflinePlayerResponse.parse(response.body().string());
        } catch (org.json.JSONException e) {
            throw new IOException("bad player response", e);
        } finally {
            response.close();
        }
    }

    public static String userAgent() {
        return AndroidClientConfig.USER_AGENT;
    }
}
