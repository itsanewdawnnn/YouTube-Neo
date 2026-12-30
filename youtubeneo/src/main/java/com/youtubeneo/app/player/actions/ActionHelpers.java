package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;

/** Small colour/tint helpers for the player action icons. */
public class ActionHelpers {
    public static int getIconHighlightColor(Context context) {
        return 0xFF3EA6FF;
    }

    public static int getIconGrayedOutColor(Context context) {
        return ContextCompat.getColor(context, com.stfalcon.chatkit.R.color.gray);
    }

    public static Drawable createDrawable(Context context, Drawable source, int color) {
        if (source == null) {
            return null;
        }
        Drawable result = source.mutate();
        result.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        return result;
    }
}
