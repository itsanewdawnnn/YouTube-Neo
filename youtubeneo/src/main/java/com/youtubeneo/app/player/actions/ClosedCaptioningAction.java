package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

/**
 * An action for displaying a CC (Closed Captioning) icon.
 */
public class ClosedCaptioningAction extends TwoStateAction {
    public ClosedCaptioningAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.lb_control_closed_captioning, R.drawable.ic_modern_cc);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.lb_playback_controls_closed_captioning_enable);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.lb_playback_controls_closed_captioning_disable);
        setLabels(labels);
    }
}
