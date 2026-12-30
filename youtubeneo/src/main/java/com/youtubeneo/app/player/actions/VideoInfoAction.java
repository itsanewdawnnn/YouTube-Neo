package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.app.R;

/**
 * An action for displaying a PIP icon.
 */
public class VideoInfoAction extends PlayerAction {
    public VideoInfoAction(Context context) {
        super(com.youtubeneo.app.common.R.id.action_info);
        Drawable uncoloredDrawable = ContextCompat.getDrawable(context, com.youtubeneo.app.common.R.drawable.action_info);

        setIcon(uncoloredDrawable);
        setLabel1(context.getString(
                com.youtubeneo.app.common.R.string.action_video_info));
    }
}
