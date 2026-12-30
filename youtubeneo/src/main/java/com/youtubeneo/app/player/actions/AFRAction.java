package com.youtubeneo.app.player.actions;

import android.content.Context;

import com.youtubeneo.app.R;

public class AFRAction extends TwoStateAction {
    public AFRAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_afr, com.youtubeneo.app.common.R.drawable.action_afr);

        String label = context.getString(com.youtubeneo.app.common.R.string.auto_frame_rate);
        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = label;
        labels[INDEX_ON] = label;
        setLabels(labels);
    }
}
