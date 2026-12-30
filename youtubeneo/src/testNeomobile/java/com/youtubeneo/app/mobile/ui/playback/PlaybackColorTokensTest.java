package com.youtubeneo.app.mobile.ui.playback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.widget.ProgressBar;

import androidx.core.content.ContextCompat;

import com.youtubeneo.app.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.lang.reflect.Field;

/** Regression: spinners follow the theme token and video progress uses the red watched token. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class PlaybackColorTokensTest {

    @Test
    public void lightThemeUsesBlueSpinnerAndRedVideoProgress() {
        assertThemeColors(false);
    }

    @Test
    @Config(qualifiers = "night")
    public void nightThemeUsesBlueSpinnerAndRedVideoProgress() {
        assertThemeColors(true);
    }

    private static void assertThemeColors(boolean night) {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Context themed = new ContextThemeWrapper(activity, R.style.Theme_YouTubeNeo_Mobile);
        boolean isNight = (themed.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        assertEquals("night qualifier should select values-night colors", night, isNight);

        int spinner = ContextCompat.getColor(themed, R.color.yn_spinner);
        assertEquals(night ? 0xFF3EA6FF : 0xFF065FD4, spinner);
        assertEquals(ContextCompat.getColor(themed, R.color.yn_control_accent), spinner);

        int videoProgress = ContextCompat.getColor(themed, R.color.yn_video_progress);
        assertEquals(0xFFFF0000, videoProgress);

        // Plain XML/programmatic spinners inherit the colour from the theme (SSOT).
        ProgressBar spinnerView = new ProgressBar(themed);
        ColorStateList tint = spinnerView.getIndeterminateTintList();
        assertNotNull("spinner should inherit theme colorControlActivated", tint);
        assertEquals(spinner, tint.getDefaultColor());

        ModernSeekBar seekBar = new ModernSeekBar(themed);
        assertEquals(videoProgress, readInt(seekBar, "mProgressColor"));

        ShortsProgressBar shortsBar = new ShortsProgressBar(themed);
        assertEquals(videoProgress, readInt(shortsBar, "mPlayedColor"));
    }

    private static int readInt(Object target, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.getInt(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Missing field " + fieldName, e);
        }
    }
}
