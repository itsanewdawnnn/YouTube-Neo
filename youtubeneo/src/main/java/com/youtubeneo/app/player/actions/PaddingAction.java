package com.youtubeneo.app.player.actions;


/**
 * An action for displaying smaller icon.
 */
public class PaddingAction extends PlayerAction {
    private int mPadding;

    public PaddingAction(long id) {
        super(id);
    }

    /**
     * Padding in px
     */
    public int getPadding() {
        return mPadding;
    }

    /**
     * Padding in px
     */
    public void setPadding(int padding) {
        mPadding = padding;
    }
}
