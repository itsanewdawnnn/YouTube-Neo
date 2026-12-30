package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.app.R;

/**
 * An action for displaying a PIP icon.
 */
public class PlaybackQueueAction extends PlayerAction {
    public PlaybackQueueAction(Context context) {
        super(com.youtubeneo.app.common.R.id.action_playback_queue);
        Drawable uncoloredDrawable = ContextCompat.getDrawable(context, com.youtubeneo.app.common.R.drawable.action_queue);

        setIcon(uncoloredDrawable);
        setLabel1(context.getString(
                com.youtubeneo.app.common.R.string.action_playback_queue));
    }
}
