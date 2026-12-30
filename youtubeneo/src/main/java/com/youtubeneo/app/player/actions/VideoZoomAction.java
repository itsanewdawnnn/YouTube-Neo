package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.app.R;

/**
 * An action for displaying a channel icon.
 */
public class VideoZoomAction extends PlayerAction {
    public VideoZoomAction(Context context) {
        super(com.youtubeneo.app.common.R.id.action_video_zoom);
        Drawable uncoloredDrawable = ContextCompat.getDrawable(context, com.youtubeneo.app.common.R.drawable.action_video_zoom);

        setIcon(uncoloredDrawable);
        setLabel1(context.getString(
                com.youtubeneo.app.common.R.string.video_aspect));
    }
}
