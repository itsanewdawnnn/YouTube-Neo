package com.youtubeneo.app.player.previewtimebar;

import android.content.Context;
import com.youtubeneo.app.common.app.models.data.Video;

public class StoryboardSeekDataProvider {
    private final StoryboardManager mStoryboardManager;

    public StoryboardSeekDataProvider(Context context) {
        mStoryboardManager = new StoryboardManager(context);
    }

    public void init(Video video, long lengthMs) {
        mStoryboardManager.init(video, lengthMs);
    }

    public long[] getSeekPositions() {
        return mStoryboardManager.getSeekPositions();
    }

    public void getThumbnail(int index, ResultCallback callback) {
        mStoryboardManager.getBitmap(index, bitmap -> callback.onThumbnailLoaded(bitmap, index));
    }

    public interface ResultCallback {
        void onThumbnailLoaded(android.graphics.Bitmap bitmap, int index);
    }
}
