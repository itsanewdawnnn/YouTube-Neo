package com.youtubeneo.app.player.actions;

import android.content.Context;

import com.youtubeneo.app.R;

public class SoundOffAction extends TwoStateAction {
    public SoundOffAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_sound_off, com.youtubeneo.app.common.R.drawable.action_sound_off);

        String label = context.getString(com.youtubeneo.app.common.R.string.action_sound_off);
        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = label;
        labels[INDEX_ON] = label;
        setLabels(labels);
    }
}
