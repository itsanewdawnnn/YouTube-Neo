package com.youtubeneo.app.player.actions;

import android.graphics.drawable.Drawable;

/**
 * Lightweight, framework-independent player action model used by the phone player
 * controls and the shared playback controllers.
 */
public class PlayerAction {
    private final long mId;
    private Drawable mIcon;
    private CharSequence mLabel1;
    private CharSequence mLabel2;
    private String[] mLabels;
    private Drawable[] mDrawables;
    private int mIndex;
    private boolean mEnabled = true;

    public PlayerAction(long id) {
        mId = id;
    }

    public PlayerAction(long id, CharSequence label) {
        mId = id;
        mLabel1 = label;
    }

    public long getId() {
        return mId;
    }

    public Drawable getIcon() {
        return mIcon;
    }

    public void setIcon(Drawable icon) {
        mIcon = icon;
    }

    public CharSequence getLabel1() {
        return mLabel1;
    }

    public void setLabel1(CharSequence label) {
        mLabel1 = label;
    }

    public CharSequence getLabel2() {
        return mLabel2;
    }

    public void setLabel2(CharSequence label) {
        mLabel2 = label;
    }

    public int getIndex() {
        return mIndex;
    }

    public void setIndex(int index) {
        mIndex = index;
        syncCurrentState();
    }

    public void nextIndex() {
        int count = getActionCount();
        if (count > 0) {
            setIndex((mIndex + 1) % count);
        }
    }

    public int getActionCount() {
        if (mDrawables != null) {
            return mDrawables.length;
        }
        return mLabels != null ? mLabels.length : 0;
    }

    public void setLabels(String[] labels) {
        mLabels = labels;
        syncCurrentState();
    }

    public String[] getLabels() {
        return mLabels;
    }

    public void setDrawables(Drawable[] drawables) {
        mDrawables = drawables;
        syncCurrentState();
    }

    public Drawable[] getDrawables() {
        return mDrawables;
    }

    public boolean isEnabled() {
        return mEnabled;
    }

    public void setEnabled(boolean enabled) {
        mEnabled = enabled;
    }

    /** Applies the current index to the visible icon and label. */
    protected void syncCurrentState() {
        if (mDrawables != null && mIndex >= 0 && mIndex < mDrawables.length) {
            mIcon = mDrawables[mIndex];
        }
        if (mLabels != null && mIndex >= 0 && mIndex < mLabels.length) {
            mLabel1 = mLabels[mIndex];
        }
    }
}
