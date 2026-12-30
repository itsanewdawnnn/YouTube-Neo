package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

public class ThumbsDownAction extends TwoStateAction {
    public ThumbsDownAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_thumbs_down, R.drawable.ic_shorts_dislike, false);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.action_dislike);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.action_dislike);
        setLabels(labels);
    }
}
