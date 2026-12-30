package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

public class VideoStatsAction extends TwoStateAction {
    public VideoStatsAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_video_stats, com.youtubeneo.app.common.R.drawable.action_video_stats, false);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.player_tweaks);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.player_tweaks);
        setLabels(labels);
    }
}
