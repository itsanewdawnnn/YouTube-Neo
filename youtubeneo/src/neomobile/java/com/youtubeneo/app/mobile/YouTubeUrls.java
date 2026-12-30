package com.youtubeneo.app.mobile;

public final class YouTubeUrls {
    public static final String WATCH = "https://www.youtube.com/watch?v=";
    public static final String SHORTS = "https://www.youtube.com/shorts/";
    public static final String SHORT_LINK = "https://youtu.be/";
    public static final String PLAYER_API = "https://www.youtube.com/youtubei/v1/player?key=";
    public static final String ACCOUNTS = "https://accounts.google.com/";
    public static final String LOUNGE_BIND = "https://www.youtube.com/api/lounge/bc/bind";
    public static final String LOUNGE_GET_SCREEN = "https://www.youtube.com/api/lounge/pairing/get_screen";
    public static final String LOUNGE_TOKEN = "https://www.youtube.com/api/lounge/pairing/get_lounge_token_batch";

    private YouTubeUrls() {
    }

    public static String thumbnailHq(String videoId) {
        return "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg";
    }

    public static String thumbnailMq(String videoId) {
        return "https://i.ytimg.com/vi/" + videoId + "/mqdefault.jpg";
    }
}
