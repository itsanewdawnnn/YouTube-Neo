package com.youtubeneo.app.common.app.models.playback.controllers;

/**
 * Bounded automatic recovery for format-info failures. Failures of the same video inside one
 * window share a small budget, so a broken video can not loop reloads forever or stay dead after
 * a silent ignored error. A new video, a new window or a successful load starts a fresh budget.
 */
public final class FormatErrorRecoveryPolicy {
    public static final int MAX_FIXES = 2;
    public static final long WINDOW_MS = 30_000;

    private String mVideoId;
    private long mWindowStart;
    private int mFixCount;

    /** Returns true when a recovery action may run for this failure. */
    public boolean allowFix(String videoId, long nowMs) {
        boolean sameVideo = videoId == null ? mVideoId == null : videoId.equals(mVideoId);
        boolean sameEpisode = sameVideo && nowMs - mWindowStart < WINDOW_MS;
        if (!sameEpisode) {
            mVideoId = videoId;
            mWindowStart = nowMs;
            mFixCount = 0;
        }
        if (mFixCount >= MAX_FIXES) {
            return false;
        }
        mFixCount++;
        return true;
    }

    /** Format info loaded again: recovery worked, clear the counter for that video. */
    public void onFormatInfoLoaded(String videoId) {
        if (videoId != null && videoId.equals(mVideoId)) {
            mFixCount = 0;
        }
    }

    public int getFixCount() {
        return mFixCount;
    }
}
