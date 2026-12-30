package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

/**
 * An action for toggle between 0 and 90 degrees rotation.
 */
public class RotateAction extends TwoStateAction {
    public RotateAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_rotate, com.youtubeneo.app.common.R.drawable.action_rotate);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.video_rotate);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.video_rotate);
        setLabels(labels);
    }
}
