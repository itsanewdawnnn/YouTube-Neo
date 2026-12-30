package com.youtubeneo.app.player.actions;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.youtubeneo.sharedutils.helpers.Helpers;

public class TwoStateAction extends MultiAction {
    /** Action index for the outline icon. */
    public static final int INDEX_OFF = 0;

    /** Action index for the solid/active icon. */
    public static final int INDEX_ON = 1;

    private TwoStateAction mBoundAction;
    private final boolean mEnableLongPressMsg;

    public TwoStateAction(Context context, int actionId, int offIconResId) {
        this(context, actionId, offIconResId, true);
    }

    public TwoStateAction(Context context, int actionId, int offIconResId, boolean enableLongPressMsg) {
        this(context, actionId, offIconResId, ActionHelpers.getIconHighlightColor(context), enableLongPressMsg);
    }

    public TwoStateAction(Context context, int actionId, int offIconResId, int highlightColor) {
        this(context, actionId, offIconResId, highlightColor, true);
    }

    public TwoStateAction(Context context, int actionId, int offIconResId, int highlightColor, boolean enableLongPressMsg) {
        super(actionId);

        Drawable[] drawables = new Drawable[2];
        Drawable offDrawable = ContextCompat.getDrawable(context, offIconResId);
        drawables[INDEX_OFF] = offDrawable;
        drawables[INDEX_ON] = ActionHelpers.createDrawable(context, offDrawable, highlightColor);
        setDrawables(drawables);

        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        String simpleName = Helpers.getSimpleClassName(getClass().getSimpleName());
        labels[INDEX_OFF] = simpleName + " Off";
        labels[INDEX_ON] = simpleName + " On";
        setLabels(labels);

        setIndex(INDEX_OFF); // default state

        mEnableLongPressMsg = enableLongPressMsg;
    }

    @Override
    public void setIndex(int index) {
        super.setIndex(index);

        if (index == INDEX_ON && mBoundAction != null) {
            mBoundAction.setIndex(INDEX_OFF);
        }
    }

    public TwoStateAction getBoundAction() {
        return mBoundAction;
    }

    public void setBoundAction(TwoStateAction boundAction) {
        mBoundAction = boundAction;
    }
}
