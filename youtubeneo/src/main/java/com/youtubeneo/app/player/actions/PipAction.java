package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.app.R;

/**
 * An action for displaying a PIP icon.
 */
public class PipAction extends PlayerAction {
    public PipAction(Context context) {
        super(com.youtubeneo.app.common.R.id.action_pip);
        Drawable uncoloredDrawable = ContextCompat.getDrawable(context, com.youtubeneo.app.common.R.drawable.action_pip);

        setIcon(uncoloredDrawable);
        setLabel1(context.getString(
                com.youtubeneo.app.common.R.string.run_in_background));
    }
}
