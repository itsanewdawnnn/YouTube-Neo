package com.youtubeneo.app.player.other;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.KeyEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.youtubeneo.app.common.app.models.data.Video;
import com.youtubeneo.app.common.app.models.playback.ui.LiveStateProvider;
import com.youtubeneo.app.common.app.models.playback.ui.SeekBarSegment;
import com.youtubeneo.app.common.exoplayer.controller.PlayerView;
import com.youtubeneo.app.common.prefs.GeneralData;
import com.youtubeneo.app.common.prefs.PlayerTweaksData;
import com.youtubeneo.app.R;
import com.youtubeneo.app.player.actions.AFRAction;
import com.youtubeneo.app.player.actions.ActionHelpers;
import com.youtubeneo.app.player.actions.ChannelAction;
import com.youtubeneo.app.player.actions.ChatAction;
import com.youtubeneo.app.player.actions.ClosedCaptioningAction;
import com.youtubeneo.app.player.actions.ContentBlockAction;
import com.youtubeneo.app.player.actions.FlipAction;
import com.youtubeneo.app.player.actions.HighQualityAction;
import com.youtubeneo.app.player.actions.MultiAction;
import com.youtubeneo.app.player.actions.PipAction;
import com.youtubeneo.app.player.actions.PlaybackModeAction;
import com.youtubeneo.app.player.actions.PlaybackQueueAction;
import com.youtubeneo.app.player.actions.PlaylistAddAction;
import com.youtubeneo.app.player.actions.PlayerAction;
import com.youtubeneo.app.player.actions.RotateAction;
import com.youtubeneo.app.player.actions.ScreenDimmingAction;
import com.youtubeneo.app.player.actions.SearchAction;
import com.youtubeneo.app.player.actions.SeekIntervalAction;
import com.youtubeneo.app.player.actions.ShareAction;
import com.youtubeneo.app.player.actions.SoundOffAction;
import com.youtubeneo.app.player.actions.SubscribeAction;
import com.youtubeneo.app.player.actions.ThumbsDownAction;
import com.youtubeneo.app.player.actions.ThumbsUpAction;
import com.youtubeneo.app.player.actions.VideoInfoAction;
import com.youtubeneo.app.player.actions.VideoSpeedAction;
import com.youtubeneo.app.player.actions.VideoStatsAction;
import com.youtubeneo.app.player.actions.VideoZoomAction;
import com.youtubeneo.app.player.previewtimebar.StoryboardSeekDataProvider;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Phone player action/state holder. It keeps the action set, button states and callbacks
 * that {@code MobilePlaybackFragment}, the modern chrome and the shared playback controllers
 * use.
 */
public class VideoPlayerGlue implements PlayerView {
    private static final long TEN_SECONDS = TimeUnit.SECONDS.toMillis(10);

    /** Minimal playback surface needed by the glue. */
    public interface PlayerConnection {
        boolean isPlaying();

        long getCurrentPosition();

        long getDuration();

        void seekTo(long positionMs);

        void play();

        void pause();

        boolean isSeekBlocked();
    }

    private final Context mContext;
    private final PlayerConnection mConnection;
    private final OnActionClickedListener mActionListener;
    private final PlayerTweaksData mPlayerTweaksData;
    private final GeneralData mGeneralData;
    private final Map<Integer, PlayerAction> mActions = new HashMap<>();
    private final PlayerAction mPlayPauseAction;
    private final PlayerAction mSkipPreviousAction;
    private final PlayerAction mSkipNextAction;
    private final PlayerAction mFastForwardAction;
    private final PlayerAction mRewindAction;
    private final List<PlayerAction> mPrimaryActions = new ArrayList<>();
    private final List<PlayerAction> mSecondaryActions = new ArrayList<>();
    private boolean mCompactControls;
    private boolean mControlsVisible = true;
    private boolean mSeekEnabled = true;
    private boolean mIsSeeking;
    private LiveStateProvider mLiveStateProvider;
    private StoryboardSeekDataProvider mSeekProvider;
    private Video mVideo;
    private CharSequence mTitle;
    private CharSequence mSubtitle;
    private List<SeekBarSegment> mSeekBarSegments;
    private int mPreviousAction = KeyEvent.ACTION_UP;

    public VideoPlayerGlue(Context context, PlayerConnection connection, OnActionClickedListener actionListener) {
        mContext = context;
        mConnection = connection;
        mActionListener = actionListener;
        mPlayerTweaksData = PlayerTweaksData.instance(context);
        mGeneralData = GeneralData.instance(context);

        mPlayPauseAction = new PlayerAction(com.youtubeneo.app.common.R.id.player_action_play_pause);
        mPlayPauseAction.setLabel1("Play");
        syncPlayPauseAction();

        mSkipPreviousAction = new PlayerAction(com.youtubeneo.app.common.R.id.player_action_skip_previous);
        mSkipPreviousAction.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_player_skip_previous));
        mSkipPreviousAction.setLabel1(context.getString(com.youtubeneo.app.common.R.string.lb_playback_controls_skip_previous));

        mSkipNextAction = new PlayerAction(com.youtubeneo.app.common.R.id.player_action_skip_next);
        mSkipNextAction.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_player_skip_next));
        mSkipNextAction.setLabel1(context.getString(com.youtubeneo.app.common.R.string.lb_playback_controls_skip_next));

        mFastForwardAction = new PlayerAction(com.youtubeneo.app.common.R.id.player_action_fast_forward);
        mFastForwardAction.setLabel1("Fast forward");
        mRewindAction = new PlayerAction(com.youtubeneo.app.common.R.id.player_action_rewind);
        mRewindAction.setLabel1("Rewind");

        ThumbsUpAction thumbsUpAction = new ThumbsUpAction(context);
        ThumbsDownAction thumbsDownAction = new ThumbsDownAction(context);
        thumbsUpAction.setBoundAction(thumbsDownAction);
        thumbsDownAction.setBoundAction(thumbsUpAction);
        putAction(thumbsUpAction);
        putAction(thumbsDownAction);

        putAction(new HighQualityAction(context));
        putAction(new PlaybackModeAction(context));
        putAction(new ChannelAction(context));
        putAction(new ClosedCaptioningAction(context));
        putAction(new PlaylistAddAction(context));
        putAction(new SubscribeAction(context));
        putAction(new VideoInfoAction(context));
        putAction(new VideoSpeedAction(context));
        putAction(new VideoStatsAction(context));
        putAction(new SearchAction(context));
        putAction(new PipAction(context));
        putAction(new AFRAction(context));
        putAction(new ScreenDimmingAction(context));
        putAction(new ChatAction(context));
        putAction(new PlaybackQueueAction(context));
        putAction(new ContentBlockAction(context));
        putAction(new ShareAction(context));
        putAction(new SeekIntervalAction(context));
        putAction(new VideoZoomAction(context));
        putAction(new RotateAction(context));
        putAction(new FlipAction(context));
        putAction(new SoundOffAction(context));

        rebuildActions();
    }

    private void rebuildActions() {
        mPrimaryActions.clear();
        mSecondaryActions.clear();

        if (mCompactControls) {
            mPrimaryActions.add(mPlayPauseAction);
            mPrimaryActions.add(mSkipPreviousAction);
            mPrimaryActions.add(mSkipNextAction);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_CHAT, com.youtubeneo.app.common.R.id.action_chat);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_SUBTITLES, com.youtubeneo.app.common.R.id.lb_control_closed_captioning);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY, com.youtubeneo.app.common.R.id.lb_control_high_quality);
        } else {
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_PLAY_PAUSE, com.youtubeneo.app.common.R.id.player_action_play_pause);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_PREVIOUS, com.youtubeneo.app.common.R.id.player_action_skip_previous);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_NEXT, com.youtubeneo.app.common.R.id.player_action_skip_next);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_REPEAT_MODE, com.youtubeneo.app.common.R.id.action_repeat);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED, com.youtubeneo.app.common.R.id.action_video_speed);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_PIP, com.youtubeneo.app.common.R.id.action_pip);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING, com.youtubeneo.app.common.R.id.action_screen_dimming);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_CHAT, com.youtubeneo.app.common.R.id.action_chat);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_SEARCH, com.youtubeneo.app.common.R.id.action_search);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_SHARE, com.youtubeneo.app.common.R.id.action_share);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_SEEK_INTERVAL, com.youtubeneo.app.common.R.id.action_seek_interval);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ZOOM, com.youtubeneo.app.common.R.id.action_video_zoom);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ROTATE, com.youtubeneo.app.common.R.id.action_rotate);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_VIDEO_FLIP, com.youtubeneo.app.common.R.id.action_flip);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_SOUND_OFF, com.youtubeneo.app.common.R.id.action_sound_off);
            addIfEnabled(mPrimaryActions, PlayerTweaksData.PLAYER_BUTTON_AFR, com.youtubeneo.app.common.R.id.action_afr);

            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY, com.youtubeneo.app.common.R.id.lb_control_high_quality);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL, com.youtubeneo.app.common.R.id.action_channel);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_LIKE, com.youtubeneo.app.common.R.id.action_thumbs_up);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_DISLIKE, com.youtubeneo.app.common.R.id.action_thumbs_down);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_SUBTITLES, com.youtubeneo.app.common.R.id.lb_control_closed_captioning);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_ADD_TO_PLAYLIST, com.youtubeneo.app.common.R.id.action_playlist_add);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_SUBSCRIBE, com.youtubeneo.app.common.R.id.action_subscribe);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_VIDEO_INFO, com.youtubeneo.app.common.R.id.action_info);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_PLAYBACK_QUEUE, com.youtubeneo.app.common.R.id.action_playback_queue);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_CONTENT_BLOCK, com.youtubeneo.app.common.R.id.action_content_block);
            addIfEnabled(mSecondaryActions, PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS, com.youtubeneo.app.common.R.id.action_video_stats);
        }
        syncPlayPauseAction();
    }

    private void addIfEnabled(List<PlayerAction> out, int buttonFlag, int actionId) {
        if (mPlayerTweaksData.isPlayerButtonEnabled(buttonFlag)) {
            PlayerAction action = getAction(actionId);
            if (action != null) {
                out.add(action);
            }
        }
    }

    private PlayerAction getAction(int actionId) {
        if (actionId == com.youtubeneo.app.common.R.id.player_action_play_pause) return mPlayPauseAction;
        if (actionId == com.youtubeneo.app.common.R.id.player_action_skip_previous) return mSkipPreviousAction;
        if (actionId == com.youtubeneo.app.common.R.id.player_action_skip_next) return mSkipNextAction;
        if (actionId == com.youtubeneo.app.common.R.id.player_action_rewind) return mRewindAction;
        if (actionId == com.youtubeneo.app.common.R.id.player_action_fast_forward) return mFastForwardAction;
        return mActions.get(actionId);
    }

    public List<PlayerAction> getPrimaryActions() {
        return mPrimaryActions;
    }

    public List<PlayerAction> getSecondaryActions() {
        return mSecondaryActions;
    }

    public void setCompactControls(boolean compact) {
        if (mCompactControls != compact) {
            mCompactControls = compact;
            rebuildActions();
        }
    }

    public void setControlsVisibility(boolean visible) {
        mControlsVisible = visible;
        if (visible) {
            syncPlayPauseAction();
        }
    }

    public boolean isControlsVisible() {
        return mControlsVisible;
    }

    public void setControlsOverlayAutoHideEnabled(boolean enabled) {
        // Auto-hide is owned by the phone chrome now.
    }

    public void setSeekEnabled(boolean enabled) {
        mSeekEnabled = enabled;
    }

    public boolean isSeekEnabled() {
        return mSeekEnabled;
    }

    public void setLiveStateProvider(LiveStateProvider provider) {
        mLiveStateProvider = provider;
    }

    public StoryboardSeekDataProvider getSeekProvider() {
        return mSeekProvider;
    }

    public void setSeekProvider(StoryboardSeekDataProvider provider) {
        mSeekProvider = provider;
    }

    public void setSeekBarSegments(List<SeekBarSegment> segments) {
        mSeekBarSegments = segments;
    }

    public List<SeekBarSegment> getSeekBarSegments() {
        return mSeekBarSegments;
    }

    public void setSeekPreviewTitle(String title) {
        // Seek preview is rendered by the modern chrome.
    }

    public boolean isSeeking() {
        return mIsSeeking;
    }

    public void setIsSeeking(boolean seeking) {
        mIsSeeking = seeking;
    }

    public boolean isSeekBlocked() {
        return mConnection.isSeekBlocked() || (mLiveStateProvider != null && mLiveStateProvider.isSeekBlocked());
    }

    public boolean isPlaying() {
        return mConnection.isPlaying();
    }

    public long getCurrentPosition() {
        return mConnection.getCurrentPosition();
    }

    public long getDuration() {
        return mConnection.getDuration();
    }

    public void play() {
        mConnection.play();
        syncPlayPauseAction();
    }

    public void pause() {
        mConnection.pause();
        syncPlayPauseAction();
    }

    public void togglePlayback() {
        if (isPlaying()) {
            pause();
        } else {
            play();
        }
    }

    /** Skips backwards 10 seconds. */
    public void rewind() {
        if (isSeekBlocked()) {
            return;
        }
        long newPosition = getCurrentPosition() - TEN_SECONDS;
        newPosition = (newPosition < 0) ? 0 : newPosition;
        mConnection.seekTo(newPosition);
    }

    /** Skips forward 10 seconds. */
    public void fastForward() {
        if (!isSeekBlocked() && getDuration() > -1) {
            long newPosition = Math.min(getCurrentPosition() + TEN_SECONDS, getDuration());
            mConnection.seekTo(newPosition);
        }
    }

    public void next() {
        mActionListener.onNext();
    }

    public void previous() {
        mActionListener.onPrevious();
    }

    public int getButtonState(int buttonId) {
        PlayerAction action = getAction(buttonId);
        return action != null ? action.getIndex() : 0;
    }

    public void setButtonState(int buttonId, int buttonState) {
        PlayerAction action = getAction(buttonId);
        if (action == null) {
            return;
        }
        if (buttonState == -1) {
            action.setEnabled(false);
            Drawable icon = action.getIcon();
            if (icon != null) {
                action.setIcon(ActionHelpers.createDrawable(mContext, icon, ActionHelpers.getIconGrayedOutColor(mContext)));
            }
            return;
        }
        if (action instanceof MultiAction) {
            ((MultiAction) action).setIndex(buttonState);
        }
    }

    public void setChannelIcon(String iconUrl) {
        PlayerAction action = mActions.get(com.youtubeneo.app.common.R.id.action_channel);
        if (action == null) {
            return;
        }
        if (iconUrl == null) {
            action.setIcon(ContextCompat.getDrawable(mContext, com.youtubeneo.app.common.R.drawable.action_channel));
            return;
        }
        final Drawable originIcon = action.getIcon();
        int width = originIcon != null ? originIcon.getIntrinsicWidth() : 96;
        int height = originIcon != null ? originIcon.getIntrinsicHeight() : 96;
        Glide.with(mContext)
                .load(iconUrl)
                .circleCrop()
                .into(new SimpleTarget<Drawable>(width, height) {
                    @Override
                    public void onResourceReady(@NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                        action.setIcon(resource);
                    }
                });
    }

    public void setNextTitle(CharSequence title) {
        mSkipNextAction.setLabel1(title != null ? title
                : mContext.getString(com.youtubeneo.app.common.R.string.lb_playback_controls_skip_next));
    }

    public void setTitle(CharSequence title) {
        mTitle = title;
    }

    public void setSubtitle(CharSequence subtitle) {
        mSubtitle = subtitle;
    }

    public void setVideo(Video video) {
        mVideo = video;
    }

    @Override
    public void setQualityInfo(String info) {
    }

    public boolean onActionClicked(PlayerAction action) {
        if (action == null) {
            return false;
        }
        int id = (int) action.getId();
        if (action == mPlayPauseAction) {
            togglePlayback();
            return true;
        }
        if (action == mRewindAction) {
            rewind();
            return true;
        }
        if (action == mFastForwardAction) {
            fastForward();
            return true;
        }
        if (id == com.youtubeneo.app.common.R.id.player_action_skip_previous) {
            previous();
            return true;
        }
        if (id == com.youtubeneo.app.common.R.id.player_action_skip_next) {
            next();
            return true;
        }
        if (mActions.containsKey(id)) {
            mActionListener.onAction(id, action.getIndex());
            return true;
        }
        return false;
    }

    public boolean onActionLongClicked(PlayerAction action) {
        if (action == null) {
            return false;
        }
        if (!mGeneralData.isOkButtonLongPressDisabled() && mPlayerTweaksData.isButtonLongClickEnabled()) {
            return false;
        }
        int id = (int) action.getId();
        if (mActions.containsKey(id)) {
            mActionListener.onLongAction(id, action.getIndex());
            return true;
        }
        return false;
    }

    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN || mPreviousAction != KeyEvent.ACTION_UP) {
            mPreviousAction = event.getAction();
            return false;
        }
        mPreviousAction = event.getAction();
        boolean handled = mActionListener.onKeyDown(keyCode);
        if (handled) {
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || keyCode == KeyEvent.KEYCODE_SPACE) {
            togglePlayback();
            return true;
        }
        return false;
    }

    private void syncPlayPauseAction() {
        boolean playing = mConnection != null && mConnection.isPlaying();
        mPlayPauseAction.setIcon(ContextCompat.getDrawable(mContext,
                playing ? R.drawable.ic_shorts_pause : R.drawable.ic_shorts_play));
        mPlayPauseAction.setLabel1(playing ? "Pause" : "Play");
    }

    private void putAction(PlayerAction action) {
        mActions.put((int) action.getId(), action);
    }

    public interface OnActionClickedListener {
        void onPrevious();

        void onNext();

        void onPlay();

        void onPause();

        void onAction(int actionId, int actionIndex);

        void onLongAction(int actionId, int actionIndex);

        void onTopEdgeFocused();

        boolean onKeyDown(int keyCode);
    }
}
