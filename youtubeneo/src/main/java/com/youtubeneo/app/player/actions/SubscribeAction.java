package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

/**
 * An action for displaying subscribe states.
 */
public class SubscribeAction extends TwoStateAction {
    public SubscribeAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_subscribe, com.youtubeneo.app.common.R.drawable.action_subscribe);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.unsubscribed_from_channel);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.subscribed_to_channel);
        setLabels(labels);
    }
}
