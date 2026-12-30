package com.youtubeneo.app.mobile.ui.playback;

import static org.junit.Assert.assertEquals;

import android.app.Activity;
import android.app.Application;
import android.view.View;
import android.widget.FrameLayout;

import com.youtubeneo.app.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.concurrent.atomic.AtomicInteger;

/** Regression tests for the phone player chrome controller. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class PlayerChromeControllerTest {
    private static final class FakeHost implements PlayerChromeController.Host {
        View root;
        View overlayRoot;
        View actionRail;
        View backButton;
        int layoutState;
        boolean modern;
        boolean pip;
        boolean landscape;
        final AtomicInteger toggles = new AtomicInteger();

        @Override public View getRootView() { return root; }
        @Override public View getOverlaySearchRoot() { return overlayRoot; }
        @Override public int getLayoutState() { return layoutState; }
        @Override public boolean isModern() { return modern; }
        @Override public boolean isInPipMode() { return pip; }
        @Override public boolean isLandscape() { return landscape; }
        @Override public void toggleFullscreen() { toggles.incrementAndGet(); }
        @Override public View getShortsActionRail() { return actionRail; }
        @Override public View getShortsBackButton() { return backButton; }
    }

    private static View view(Activity activity, int id) {
        View v = new View(activity);
        v.setId(id);
        return v;
    }

    @Test
    public void shortsChromeShowsRailAndHidesBackArrow() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FakeHost host = new FakeHost();
        host.actionRail = view(activity, R.id.mobile_shorts_action_rail);
        host.backButton = view(activity, R.id.mobile_shorts_back_btn);
        host.layoutState = 2; // Shorts
        PlayerChromeController controller = new PlayerChromeController(host);

        controller.setShortsChrome(false);
        assertEquals(View.VISIBLE, host.actionRail.getVisibility());
        assertEquals(View.INVISIBLE, host.backButton.getVisibility());

        controller.setShortsChrome(true);
        assertEquals(View.VISIBLE, host.actionRail.getVisibility());
        assertEquals(View.INVISIBLE, host.backButton.getVisibility());

        host.layoutState = 0; // landscape full screen: back button is not touched by Shorts chrome
        host.backButton.setVisibility(View.VISIBLE);
        controller.setShortsChrome(false);
        assertEquals(View.INVISIBLE, host.actionRail.getVisibility());
        assertEquals(View.VISIBLE, host.backButton.getVisibility());
    }

    @Test
    public void exitFullscreenButtonShowsOnlyInLandscapeClassicFullscreenAndClicksOnce() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        View button = view(activity, R.id.mobile_exit_fullscreen);
        root.addView(button);

        FakeHost host = new FakeHost();
        host.root = root;
        PlayerChromeController controller = new PlayerChromeController(host);

        controller.updateExitFullscreenButton();
        assertEquals(View.GONE, button.getVisibility());

        host.landscape = true;
        controller.updateExitFullscreenButton();
        assertEquals(View.VISIBLE, button.getVisibility());
        button.performClick();
        assertEquals(1, host.toggles.get());

        controller.updateExitFullscreenButton();
        button.performClick();
        assertEquals(2, host.toggles.get()); // no duplicate listener

        host.pip = true;
        controller.updateExitFullscreenButton();
        assertEquals(View.GONE, button.getVisibility());

        host.pip = false;
        host.modern = true;
        controller.updateExitFullscreenButton();
        assertEquals(View.GONE, button.getVisibility());

        host.modern = false;
        host.layoutState = 1;
        controller.updateExitFullscreenButton();
        assertEquals(View.GONE, button.getVisibility());
    }
}
