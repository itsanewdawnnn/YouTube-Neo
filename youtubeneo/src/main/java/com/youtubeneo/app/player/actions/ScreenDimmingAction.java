package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

public class ScreenDimmingAction extends TwoStateAction {
    public ScreenDimmingAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_screen_dimming, com.youtubeneo.app.common.R.drawable.action_screen_timeout_on);

        String label = context.getString(com.youtubeneo.app.common.R.string.screen_dimming);
        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = label;
        labels[INDEX_ON] = label;
        setLabels(labels);
    }
}
