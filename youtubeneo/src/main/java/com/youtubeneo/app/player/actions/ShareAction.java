package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.app.R;

/**
 * An action for sharing a video link.
 */
public class ShareAction extends PlayerAction {
    public ShareAction(Context context) {
        super(com.youtubeneo.app.common.R.id.action_share);
        Drawable uncoloredDrawable = ContextCompat.getDrawable(context, com.youtubeneo.app.common.R.drawable.action_share);

        setIcon(uncoloredDrawable);
        setLabel1(context.getString(
                com.youtubeneo.app.common.R.string.share_link));
    }
}
