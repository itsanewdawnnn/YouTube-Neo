package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.app.R;

/**
 * An action for sharing a video link.
 */
public class SeekIntervalAction extends PlayerAction {
    public SeekIntervalAction(Context context) {
        super(com.youtubeneo.app.common.R.id.action_seek_interval);
        Drawable uncoloredDrawable = ContextCompat.getDrawable(context, com.youtubeneo.app.common.R.drawable.action_seek_interval);

        setIcon(uncoloredDrawable);
        setLabel1(context.getString(
                com.youtubeneo.app.common.R.string.seek_interval));
    }
}
