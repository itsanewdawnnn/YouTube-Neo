package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

/**
 * An action for displaying chat/comments.
 */
public class ChatAction extends TwoStateAction {
    public ChatAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_chat, com.youtubeneo.app.common.R.drawable.action_chat);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.open_chat);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.open_chat);
        setLabels(labels);
    }
}
