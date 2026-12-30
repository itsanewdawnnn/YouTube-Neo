package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

public class PlaylistAddAction extends TwoStateAction {
    public PlaylistAddAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_playlist_add, com.youtubeneo.app.common.R.drawable.action_playlist_add, false);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = context.getString(com.youtubeneo.app.common.R.string.action_playlist_add);
        labels[INDEX_ON] = context.getString(com.youtubeneo.app.common.R.string.action_playlist_remove);
        setLabels(labels);
    }
}
