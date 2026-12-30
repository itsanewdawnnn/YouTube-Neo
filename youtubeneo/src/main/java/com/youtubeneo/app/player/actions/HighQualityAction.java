package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.app.common.R;

public class HighQualityAction extends PlayerAction {
    public HighQualityAction(Context context) {
        super(R.id.lb_control_high_quality);
        Drawable icon = ContextCompat.getDrawable(context, R.drawable.settings_hq);
        setIcon(icon);
        setLabel1(context.getString(R.string.playback_settings));
    }
}
