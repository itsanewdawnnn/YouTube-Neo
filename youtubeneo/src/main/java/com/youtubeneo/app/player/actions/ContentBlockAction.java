package com.youtubeneo.app.player.actions;

import android.content.Context;
import com.youtubeneo.app.R;

/**
 * An action for enable/disable sponsored content.
 */
public class ContentBlockAction extends TwoStateAction {
    public ContentBlockAction(Context context) {
        super(context, com.youtubeneo.app.common.R.id.action_content_block, com.youtubeneo.app.common.R.drawable.action_content_block);

        String label = context.getString(com.youtubeneo.app.common.R.string.content_block_provider);
        String[] labels = new String[2];
        // Note, labels denote the action taken when clicked
        labels[INDEX_OFF] = label;
        labels[INDEX_ON] = label;
        setLabels(labels);
    }
}
