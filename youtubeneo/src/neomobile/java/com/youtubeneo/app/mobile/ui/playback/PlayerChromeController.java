package com.youtubeneo.app.mobile.ui.playback;

import android.view.View;

import com.youtubeneo.app.R;

/**
 * Owns the phone player's chrome helpers. The legacy transport row is gone, so the
 * transport-row/dock hooks are no-ops; the modern chrome and the phone layouts own all visible
 * controls.
 */
final class PlayerChromeController {
    interface Host {
        View getRootView();

        View getOverlaySearchRoot();

        int getLayoutState();

        boolean isModern();

        boolean isInPipMode();

        boolean isLandscape();

        void toggleFullscreen();

        View getShortsActionRail();

        View getShortsBackButton();
    }

    private final Host mHost;

    PlayerChromeController(Host host) {
        mHost = host;
    }

    void setShortsControlsVisible(boolean visible) {
        // No transport control row.
    }

    void hideShortsTransportRow() {
        // No transport control row.
    }

    void applyShortsDocks() {
        // No transport docks.
    }

    void applyOverlayDecorVisibility(boolean strip) {
        // Overlay metadata lived in the removed transport row.
    }

    /**
     * Classic style's exit-full-screen button. Kept for layout compatibility; modern styles use
     * their own button.
     */
    void updateExitFullscreenButton() {
        View root = mHost.getRootView();
        if (root == null) {
            return;
        }
        View button = root.findViewById(R.id.mobile_exit_fullscreen);
        if (button == null) {
            return;
        }
        int visibility = PlayerChromePolicy.exitFullscreenVisible(mHost.isLandscape(),
                mHost.getLayoutState() == 0, mHost.isModern(), mHost.isInPipMode())
                ? View.VISIBLE : View.GONE;
        if (button.getVisibility() != visibility) {
            button.setVisibility(visibility);
        }
        if (!button.hasOnClickListeners()) {
            button.setOnClickListener(v -> mHost.toggleFullscreen());
        }
    }

    void setShortsChrome(boolean visible) {
        boolean shorts = mHost.getLayoutState() == 2;
        View actionRail = mHost.getShortsActionRail();
        if (actionRail != null) {
            actionRail.setVisibility(shorts ? View.VISIBLE : View.INVISIBLE);
        }
        View backButton = mHost.getShortsBackButton();
        if (backButton != null && shorts) {
            backButton.setVisibility(View.INVISIBLE);
        }
    }
}
