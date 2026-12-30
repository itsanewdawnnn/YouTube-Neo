package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

public class VideoSpeedAction extends TwoStateAction {
    public VideoSpeedAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_video_speed, com.youtubeneo.app.common.R.drawable.action_video_speed);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(R.string.action_video_speed);
        labels[INDEX_ON] = context.getString(R.string.action_video_speed);
        setLabels(labels);
    }
}
