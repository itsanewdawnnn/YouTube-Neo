package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

/**
 * An action for toggling horizontal flip (between -1 and 1 scaleX)
 */
public class FlipAction extends TwoStateAction {
    public FlipAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_flip, com.youtubeneo.app.common.R.drawable.action_flip);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.video_flip);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.video_flip);
        setLabels(labels);
    }
}
