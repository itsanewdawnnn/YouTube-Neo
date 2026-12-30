package com.youtubeneo.app.player;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import androidx.fragment.app.Fragment;
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout.ResizeMode;
import com.google.android.exoplayer2.ui.SubtitleView;
import com.youtubeneo.app.common.app.models.playback.manager.PlayerEngine;
import com.youtubeneo.app.common.app.models.playback.ui.LiveStateProvider;
import com.youtubeneo.app.common.exoplayer.controller.PlayerView;
import com.youtubeneo.app.player.mod.surface.SurfaceViewWrapper;
import com.youtubeneo.app.player.mod.surface.SurfaceWrapper;
import com.youtubeneo.app.player.mod.surface.TextureViewWrapper;
import com.youtubeneo.app.util.ViewUtil;
import android.media.session.PlaybackState;
import android.os.Build.VERSION;
import android.os.Bundle;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.github.vkay94.dtpv.DoubleTapPlayerAdapter;
import com.github.vkay94.dtpv.DoubleTapPlayerView;
import com.github.vkay94.dtpv.youtube.YouTubeOverlay;
import com.github.vkay94.dtpv.youtube.YouTubeOverlay.PerformListener;
import com.google.android.exoplayer2.ControlDispatcher;
import com.google.android.exoplayer2.DefaultControlDispatcher;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector;
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection;
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector;
import com.google.android.exoplayer2.util.Util;
import com.youtubeneo.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.youtubeneo.sharedutils.helpers.Helpers;
import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.app.common.app.models.data.Video;
import com.youtubeneo.app.common.app.models.data.VideoGroup;
import com.youtubeneo.app.common.app.models.playback.manager.PlayerUI;
import com.youtubeneo.app.common.app.models.playback.ui.ChatReceiver;
import com.youtubeneo.app.common.app.models.playback.ui.SeekBarSegment;
import com.youtubeneo.app.common.app.models.playback.controllers.VideoLoaderController;
import com.youtubeneo.app.common.app.presenters.PlaybackPresenter;
import com.youtubeneo.app.common.app.presenters.RetainedPlaybackState;
import com.youtubeneo.app.common.app.views.PlaybackView;
import com.youtubeneo.app.common.exoplayer.PlaybackEngineRetentionPolicy;
import com.youtubeneo.app.common.exoplayer.controller.ExoPlayerController;
import com.youtubeneo.app.common.exoplayer.other.DebugInfoManager;
import com.youtubeneo.app.common.exoplayer.other.ExoPlayerInitializer;
import com.youtubeneo.app.common.exoplayer.other.SubtitleManager;
import com.youtubeneo.app.common.exoplayer.selector.FormatItem;
import com.youtubeneo.app.common.exoplayer.versions.renderer.CustomOverridesRenderersFactory;
import com.youtubeneo.app.common.exoplayer.versions.selector.RestoreTrackSelector;
import com.youtubeneo.app.common.prefs.MainUIData;
import com.youtubeneo.app.common.prefs.PlayerData;
import com.youtubeneo.app.common.prefs.PlayerTweaksData;
import com.youtubeneo.app.common.utils.Utils;
import com.youtubeneo.app.R;
import com.youtubeneo.app.player.other.BackboneQueueNavigator;
import com.youtubeneo.app.player.other.VideoPlayerGlue;
import com.youtubeneo.app.player.other.VideoPlayerGlue.OnActionClickedListener;
import com.youtubeneo.app.player.previewtimebar.StoryboardSeekDataProvider;
import com.youtubeneo.app.ui.widgets.chat.LiveChatView;
import com.youtubeneo.app.ui.widgets.time.DateTimeView;
import com.youtubeneo.app.ui.widgets.time.EndingTimeView;
import com.youtubeneo.googlecommon.common.helpers.YouTubeHelper;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays selected video, loads playlist and related videos, and delegates playback to
 * {@link VideoPlayerGlue}.
 */
public class PlaybackFragment extends Fragment implements PlaybackView {
    private static final String TAG = PlaybackFragment.class.getSimpleName();
    private static final String SELECTED_VIDEO_ID = "SelectedVideoId";
    private static final int UPDATE_DELAY_MS = 100;
    private static final int SUGGESTIONS_START_INDEX = 1;
    private VideoPlayerGlue mPlayerGlue;
    private SimpleExoPlayer mPlayer;
    private PlaybackPresenter mPlaybackPresenter;
    private ExoPlayerController mExoPlayerController;
    private PlaybackEngineSession mEngineSession;
    private boolean mAdoptedSession;
    private ExoPlayerInitializer mPlayerInitializer;
    private SubtitleManager mSubtitleManager;
    private DebugInfoManager mDebugInfoManager;
    private boolean mIsUIAnimationsEnabled = false;
    private boolean mIsEngineBlocked;
    private MediaSessionCompat mMediaSession;
    private MediaSessionConnector mMediaSessionConnector;
    private DoubleTapPlayerAdapter mDoubleTapPlayerAdapter;
    private YouTubeOverlay mYouTubeOverlay;
    private Boolean mIsControlsShownPreviously;
    private String mSelectedVideoId;

    // Video surface (formerly in SurfacePlaybackFragment).
    private SurfaceWrapper mVideoSurfaceWrapper;
    private AspectRatioFrameLayout mVideoSurfaceRoot;
    private SubtitleView mSubtitles;
    private int mSubtitlesPadding;
    private int mBackgroundResId;
    private float mAspectRatio;
    private float mPixelRatio = 1.0f;
    private float mVideoAspectRatio;

    // Overlay state.
    private boolean mControlsOverlayVisible;
    private final Handler mUiHandler = new Handler(Looper.getMainLooper());
    private final Runnable mAutoHideControls = () -> hideControlsOverlay(true);
    private View mProgressBar;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null); // trying to fix bug with presets

        if (getContext() == null) {
            throw new IllegalStateException("Can't create PlaybackFragment: the context is null");
        }

        mSelectedVideoId = savedInstanceState != null ? savedInstanceState.getString(SELECTED_VIDEO_ID, null) : null;
        mPlaybackPresenter = PlaybackPresenter.instance(getContext());
        mPlaybackPresenter.setView(this);
        // Recreated phone Activity: bind to the retained controller before any view callback,
        // and do not allocate a throwaway engine/controller pair that would leak.
        PlaybackEngineSession retained = RetainedPlaybackState.isEnabled()
                ? PlaybackEngineSession.peekDetached() : null;
        if (retained != null) {
            mExoPlayerController = retained.getController();
            mPlayerInitializer = retained.getInitializer();
        } else {
            mExoPlayerController = new ExoPlayerController(getContext(), mPlaybackPresenter);
            mPlayerInitializer = new ExoPlayerInitializer(getContext());
        }

        // Fix open previous video
        if (mPlaybackPresenter.getVideo() != null) {
            mSelectedVideoId = null;
        }

    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPlaybackPresenter.onViewInitialized();

        if (mSelectedVideoId != null) {
            mPlaybackPresenter.openVideo(mSelectedVideoId);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.player_fragment, container, false);
        ViewGroup rootGroup = (ViewGroup) root;
        mVideoSurfaceWrapper = (PlayerTweaksData.instance(getContext()).isTextureViewEnabled()
                || PlayerData.instance(getContext()).getRotationAngle() != 0)
                ? new TextureViewWrapper(getContext(), rootGroup)
                : new SurfaceViewWrapper(getContext(), rootGroup);
        mVideoSurfaceRoot = root.findViewById(R.id.surface_root);
        mVideoSurfaceRoot.addView(mVideoSurfaceWrapper.getSurfaceView(), 0);
        mVideoSurfaceRoot.setAspectRatioListener((targetAspectRatio, naturalAspectRatio, aspectRatioMismatch) -> scaleIfNeeded());
        mSubtitles = root.findViewById(R.id.player_subtitles);
        mSubtitlesPadding = mSubtitles.getPaddingLeft();
        root.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.player_background));
        return root;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Store position in case activity is crashed
        outState.putString(SELECTED_VIDEO_ID, getVideo() != null ? getVideo().videoId : null);
    }

    /**
     * Update background depending what's shown: controls or suggestions
     */
    private void updatePlayerBackground() {
        // The phone chrome owns the scrim/background now.
    }

    // NOTE: depending of SDK version Start/Stop may be called with delay (SDK_INT > 23) or not called at all (PIP/Dialogs)!

    /**
     * Not called when using PIP or Dialogs on API >= 24
     */
    @Override
    public void onStart() {
        super.onStart();

        // Fix controls pop-up on Activity start/resume.
        // Should be called on earlier stage.
        hideControlsOverlay(true);

        if (Util.SDK_INT > 23) {
            initializePlayer();
        }
    }

    /**
     * Not called when using PIP or Dialogs on API >= 24
     */
    @Override
    public void onStop() {
        super.onStop();

        // A configuration change destroys and recreates the Activity: keep the engine until
        // onDestroy decides whether the retained session can continue (phone) or be released.
        if (Util.SDK_INT > 23 && !isChangingConfigurations()) {
            maybeReleasePlayer();
        }
    }

    private boolean isChangingConfigurations() {
        Activity activity = getActivity();
        return activity != null && activity.isChangingConfigurations();
    }

    @Override
    public void onResume() {
        super.onResume();

        if ((Util.SDK_INT <= 23 || mPlayer == null)) {
            initializePlayer();
        }

        // NOTE: don't move this into another place! Multiple components rely on it.
        mPlaybackPresenter.onViewResumed();

        if (mAdoptedSession) {
            mAdoptedSession = false;
            mPlaybackPresenter.refreshSuggestions();
        }

        showHideWidgets(true); // PIP mode fix
        blockEngine(false); // reset bg mode
        //ExoPlayerInitializer.enableAudioFocus(mPlayer, true); // Restore focus after PIP
    }

    @Override
    public void onPause() {
        super.onPause();

        // NOTE: don't move this into another place! Multiple components rely on it.
        mPlaybackPresenter.onViewPaused();

        if (Util.SDK_INT <= 23 && !isChangingConfigurations()) {
            maybeReleasePlayer();
        }

        showHideWidgets(false); // PIP mode fix
        //ExoPlayerInitializer.enableAudioFocus(mPlayer, false); // Disable focus in PIP
    }

    public void onDispatchKeyEvent(KeyEvent event) {
        // NOP
    }

    public void onDispatchTouchEvent(MotionEvent event) {
        if (mDoubleTapPlayerAdapter != null && !isOverlayShown()) {
            boolean handled = mDoubleTapPlayerAdapter.onTouchEvent(event);

            if (handled)
                return;
        }

        applyTickle(event);
    }

    /** MOD (phone): a single tap on the video, once the double-tap window has passed. */
    protected void onDoubleTapSingleTap(MotionEvent event) {
        applyTickle(event);
    }

    /** The double-tap adapter (phone feeds it directly so double tap also works with controls shown). */
    protected DoubleTapPlayerAdapter getDoubleTapPlayerAdapter() {
        return mDoubleTapPlayerAdapter;
    }

    /** Cancels an in-progress double-tap seek animation / mode. */
    protected void cancelDoubleTapMode() {
        if (mDoubleTapPlayerAdapter != null) {
            mDoubleTapPlayerAdapter.cancelInDoubleTapMode();
        }
    }

    /** Updates the double-tap seek step (seconds shown in the overlay animation). */
    protected void updateDoubleTapSeekSeconds(int seconds) {
        if (mYouTubeOverlay != null) {
            mYouTubeOverlay.seekSeconds(seconds);
        }
    }

    public void onDispatchGenericMotionEvent(MotionEvent event) {
        applyTickle(event);
    }

    private void applyTickle(MotionEvent event) {
        if (getView() != null && !isOverlayShown()) {
            getView().requestFocus(); // fix mouse DPAD emulation on API 28+
        }

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            tickle(); // show Player UI
        }

        mPlaybackPresenter.onKeyDown(-1); // reset ui timer
    }

    public void onFinish() {
        if (Util.SDK_INT > 23) {
            maybeReleasePlayer();
        }

        mPlaybackPresenter.onFinish();
    }

    public void detachForMiniPlayer() {
        if (mPlayer != null && mEngineSession != null) {
            mEngineSession.setBlocked(mIsEngineBlocked);
            mEngineSession.setVideo(getVideo());
            // The engine outlives this UI (audio keeps playing in the bar). Free the video
            // decoder and the surface first: a codec still attached to the SurfaceView when the
            // Activity destroys it dies with a video renderer error ("VIDEO format isn't
            // supported"), and the expanded player would inherit that dead engine.
            setVideoTrackEnabled(false);
            detachPlayerUi();
        }
    }

    /** MOD (phone): subclass access to the glue for per-orientation control tweaks. */
    protected VideoPlayerGlue getPlayerGlue() {
        return mPlayerGlue;
    }

    public void onPIPChanged(boolean isInPIP) {
        if (!isInPIP) {
            if (mPlayerGlue != null) {
                mPlayerGlue.setControlsVisibility(isOverlayShown());
            }
        }
    }

    protected void onSeekPositionChanged(long positionMs) {
        mPlaybackPresenter.onSeekPositionChanged(positionMs);
    }

    public void skipToNext() {
        if (mPlayerGlue != null) {
            mPlayerGlue.next();
        }
    }

    public void skipToPrevious() {
        if (mPlayerGlue != null) {
            mPlayerGlue.previous();
        }
    }

    public void rewind() {
        if (mPlayerGlue != null) {
            mPlayerGlue.rewind();
        }
    }

    public void fastForward() {
        if (mPlayerGlue != null) {
            mPlayerGlue.fastForward();
        }
    }

    @Override
    public void restartEngine() {
        if (isDetached() || getContext() == null) {
            Log.e(TAG, "Can't restart engine. Seems that player activity is being destroyed.");
            return;
        }

        releasePlayer();
        // Improve memory usage??? Player may hangs on a second after close
        //Runtime.getRuntime().gc();
        initializePlayer();
    }

    @Override
    public void reloadPlayback() {
        if (mPlayer != null) {
            mPlaybackPresenter.onEngineReleased();
            mPlaybackPresenter.onEngineInitialized();
        }
    }

    /**
     * Internal method. Intended for enclosed Activity.
     */
    public void maybeReleasePlayer() {
        if (isEngineBlocked()) {
            Log.d(TAG, "releasePlayer: Playback activity is blocked. Exiting...");
            return;
        }

        releasePlayer();
    }

    private void releasePlayer() {
        if (mPlayer != null) {
            Log.d(TAG, "releasePlayer: Start releasing player engine...");
            mPlaybackPresenter.onEngineReleased();
            destroyPlayerObjects();
        }
    }

    private void initializePlayer() {
        if (mPlayer != null) {
            Log.d(TAG, "Skip player initialization.");
            return;
        }

        if (adoptRetainedEngine()) {
            return;
        }

        if (mExoPlayerController == null) {
            mExoPlayerController = new ExoPlayerController(getContext(), mPlaybackPresenter);
        }
        if (mPlayerInitializer == null) {
            mPlayerInitializer = new ExoPlayerInitializer(getContext());
        }

        createPlayerObjects();

        mPlaybackPresenter.setView(this); // replaced by the embed player?
        mPlaybackPresenter.onEngineInitialized();
    }

    /**
     * Recreated phone Activity: bind this fragment's UI to the retained player engine and
     * MediaSession instead of creating a second player. Playback/position/notification continue.
     */
    private boolean adoptRetainedEngine() {
        if (!RetainedPlaybackState.isEnabled()) {
            return false;
        }
        PlaybackEngineSession session = PlaybackEngineSession.claimDetached();
        if (session == null || !session.isEngineInitialized()) {
            return false;
        }

        if (session.isEngineDead()) {
            // The parked engine died while minimised (e.g. a video renderer error). Adopting it
            // would show a player that can't play again, so drop it and build a fresh engine.
            Log.d(TAG, "Adopted session is dead. Creating a new engine");
            mPlaybackPresenter.onEngineReleased();
            session.release();
            mExoPlayerController = null;
            mPlayerInitializer = null;
            mMediaSession = null;
            mMediaSessionConnector = null;
            return false;
        }

        Log.d(TAG, "Adopting retained playback session");
        mEngineSession = session;
        mPlayer = session.getPlayer();
        mExoPlayerController = session.getController();
        mPlayerInitializer = session.getInitializer();
        mMediaSession = session.getMediaSession();
        mMediaSessionConnector = session.getMediaSessionConnector();
        mIsEngineBlocked = session.isEngineBlocked();
        if (mPlayer == null || mExoPlayerController == null) {
            mPlaybackPresenter.onEngineReleased();
            session.release();
            mEngineSession = null;
            mPlayer = null;
            mExoPlayerController = null;
            mPlayerInitializer = null;
            mMediaSession = null;
            mMediaSessionConnector = null;
            return false;
        }
        mAdoptedSession = true;

        createPlayerGlue();
        attachVideoSurface();
        initializeGlobalClock();
        initializeGlobalEndingTime();
        initializePixelRatio();
        initializeDoubleTapHandler();

        mPlaybackPresenter.setView(this);
        if (mMediaSession != null) {
            onMediaSessionCreated(mMediaSession);
        }
        Video video = session.getVideo();
        if (video != null) {
            setVideo(video);
        }
        // A video opened while the engine was parked (e.g. a Short opened from the browse
        // mini-player) is only queued: play it now instead of the parked one.
        VideoLoaderController loader =
                mPlaybackPresenter.getController(VideoLoaderController.class);
        if (loader != null) {
            loader.loadRequestedVideoIfDifferent(video);
        }
        return true;
    }

    private void attachVideoSurface() {
        if (mVideoSurfaceWrapper == null) {
            return;
        }

        mVideoSurfaceWrapper.setSurfaceHolderCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                if (mPlayer != null && mPlayer.getVideoComponent() != null) {
                    mPlayer.getVideoComponent().setVideoSurface(holder.getSurface());
                }
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                clearVideoSurface();
            }
        });
    }

    /**
     * Drops the SurfaceView surface from the engine before its view is destroyed. Otherwise the
     * decoder keeps rendering into a dead surface and the player ends in an error state.
     */
    private void clearVideoSurface() {
        if (mPlayer == null) {
            return;
        }

        Player.VideoComponent videoComponent = mPlayer.getVideoComponent();
        if (videoComponent != null) {
            videoComponent.clearVideoSurface();
        }
    }

    private void releasePlayerUi() {
        if (mPlayerGlue != null) {
            mPlayerGlue = null;
        }
        if (mDebugInfoManager != null) {
            mDebugInfoManager.show(false);
            mDebugInfoManager = null;
        }
        if (mYouTubeOverlay != null) {
            mYouTubeOverlay
                    .player(null)
                    .playerView(null)
                    .performListener(null);
        }
        mDoubleTapPlayerAdapter = null;
        mSubtitleManager = null;
        if (mExoPlayerController != null) {
            mExoPlayerController.setPlayerView(null);
        }
    }

    private void destroyPlayerObjects() {
        boolean sessionOwned = mEngineSession != null;
        releasePlayerUi();
        if (sessionOwned) {
            // The session also owns the connector/MediaSession and engine lifecycle.
            if (mMediaSession != null) {
                onMediaSessionCreated(null);
            }
            PlaybackEngineSession session = mEngineSession;
            mEngineSession = null;
            session.release();
        } else {
            if (mMediaSessionConnector != null) {
                mMediaSessionConnector.setPlayer(null);
                mMediaSessionConnector.setControlDispatcher(null);
                mMediaSessionConnector.setMediaMetadataProvider(null);
                mMediaSessionConnector.setQueueNavigator(null);
                mMediaSessionConnector = null;
            }
            if (mMediaSession != null) {
                onMediaSessionCreated(null);
                mMediaSession.setActive(false);
                mMediaSession.release();
                mMediaSession = null;
            }
            if (mPlayerInitializer != null) {
                mPlayerInitializer.release();
            }
            // Fix access calls when player isn't initialized
            if (mExoPlayerController != null) {
                mExoPlayerController.release();
            }
        }
        mPlayer = null;
        mMediaSession = null;
        mMediaSessionConnector = null;
        mPlayerInitializer = null;
        mExoPlayerController = null;
    }

    /**
     * UI is being destroyed (system destroyed the stopped Activity, or configuration change)
     * while the engine/session must stay alive. Drop Activity/View references only.
     */
    private void detachPlayerUi() {
        clearVideoSurface();
        releasePlayerUi();
        if (mEngineSession != null) {
            mEngineSession.detach();
            mEngineSession = null;
        }
        mPlayer = null;
        mPlayerInitializer = null;
        mExoPlayerController = null;
        mMediaSession = null;
        mMediaSessionConnector = null;
    }

    private void createPlayerObjects() {
        // NOTE: position matters!

        createPlayer();

        createPlayerGlue();

        //createSubtitleManager();

        //createDebugManager();

        if (RetainedPlaybackState.isEnabled()) {
            createRetainedMediaSession();
        } else {
            createMediaSession();
        }


        initializeGlobalClock();

        initializeGlobalEndingTime();

        initializePixelRatio();

        initializeDoubleTapHandler();
    }

    private void createPlayer() {
        // Use default or pass your bandwidthMeter here: bandwidthMeter = new DefaultBandwidthMeter.Builder(getContext()).build()
        DefaultTrackSelector trackSelector = new RestoreTrackSelector(new AdaptiveTrackSelection.Factory());
        mExoPlayerController.setTrackSelector(trackSelector);

        DefaultRenderersFactory renderersFactory = new CustomOverridesRenderersFactory(getContext());
        mPlayer = mPlayerInitializer.createPlayer(getContext(), renderersFactory, trackSelector);

        mExoPlayerController.setPlayer(mPlayer);
        attachVideoSurface();
    }

    private void createPlayerGlue() {
        VideoPlayerGlue.PlayerConnection connection = new VideoPlayerGlue.PlayerConnection() {
            @Override
            public boolean isPlaying() {
                return PlaybackFragment.this.isPlaying();
            }

            @Override
            public long getCurrentPosition() {
                return getPositionMs();
            }

            @Override
            public long getDuration() {
                return getDurationMs();
            }

            @Override
            public void seekTo(long positionMs) {
                setPositionMs(positionMs);
            }

            @Override
            public void play() {
                mPlaybackPresenter.onPlayClicked();
            }

            @Override
            public void pause() {
                mPlaybackPresenter.onPauseClicked();
            }

            @Override
            public boolean isSeekBlocked() {
                return mExoPlayerController != null && mExoPlayerController.isSeekBlocked();
            }
        };

        OnActionClickedListener playerActionListener = new PlayerActionListener();
        mPlayerGlue = new VideoPlayerGlue(getContext(), connection, playerActionListener);
        mPlayerGlue.setSeekEnabled(true);
        mPlayerGlue.setLiveStateProvider(mExoPlayerController);
        mPlayerGlue.setControlsOverlayAutoHideEnabled(false);
        mPlayerGlue.setSeekProvider(new StoryboardSeekDataProvider(getContext()));
        hideControlsOverlay(true);

        mIsUIAnimationsEnabled = getPlayerTweaksData().isUIAnimationsEnabled();
        mExoPlayerController.setPlayerView(mPlayerGlue);
    }

    private void createSubtitleManager() {
        if (getView() == null || mPlayer == null) {
            return;
        }

        if (mSubtitleManager == null) {
            mSubtitleManager = new SubtitleManager(getView().findViewById(R.id.player_subtitles));

            // subs renderer
            if (mPlayer.getTextComponent() != null) {
                mPlayer.getTextComponent().addTextOutput(mSubtitleManager);
            }
        }
    }

    private void createDebugManager() {
        if (getView() == null) {
            return;
        }

        if (mDebugInfoManager == null) {
            mDebugInfoManager = new DebugInfoManager(getView().findViewById(R.id.debug_view_group), mPlayer, mPlayerInitializer);
        }
    }

    private void initializeGlobalClock() {
        if (getView() == null) {
            return;
        }

        DateTimeView clock = getView().findViewById(R.id.global_time);
        clock.showDate(false);
        clock.setVisibility(getPlayerData().isGlobalClockEnabled() ? View.VISIBLE : View.GONE);
    }

    private void initializeGlobalEndingTime() {
        if (getView() == null) {
            return;
        }

        EndingTimeView endingTime = getView().findViewById(R.id.global_ending_time);
        endingTime.setVisibility(getPlayerData().isGlobalEndingTimeEnabled() ? View.VISIBLE : View.GONE);
    }

    private void initializePixelRatio() {
        setPixelRatio(getPlayerTweaksData().getPixelRatio());
    }

    private void initializeDoubleTapHandler() {
        if (getContext() == null || getView() == null || !Helpers.isTouchSupported(getContext())) {
            return;
        }

        if (mYouTubeOverlay == null) {
            ViewStub youTubeOverlayStub = getView().findViewById(R.id.youtube_overlay_stub);
            if (youTubeOverlayStub != null) {
                mYouTubeOverlay = (YouTubeOverlay) youTubeOverlayStub.inflate();
            } else {
                mYouTubeOverlay = getView().findViewById(R.id.youtube_overlay);
            }
        }

        mDoubleTapPlayerAdapter = new DoubleTapPlayerAdapter(getView());
        mDoubleTapPlayerAdapter.onSingleTap(this::onDoubleTapSingleTap);
        mDoubleTapPlayerAdapter.controller(mYouTubeOverlay);
        mYouTubeOverlay
                .player(mPlayer)
                .playerView(mDoubleTapPlayerAdapter)
                .seekSeconds(getPlayerData().getSeekIncrementMs() / 1_000)
                .performListener(new PerformListener() {
            @Override
            public void onAnimationStart() {
                mYouTubeOverlay.setVisibility(View.VISIBLE);
            }

            @Override
            public void onAnimationEnd() {
                mYouTubeOverlay.setVisibility(View.GONE);
            }

            @Override
            public Boolean shouldForward(@NonNull Player player, @NonNull DoubleTapPlayerView playerView, float posX) {
                return shouldDoubleTapForward(player, playerView, posX);
            }
        });
    }

    /**
     * Whether a double tap at {@code posX} seeks forward (true) or back (false); null ignores it.
     * The default uses outer thirds; the phone player overrides it to left half = rewind,
     * right half = forward.
     */
    protected Boolean shouldDoubleTapForward(Player player, DoubleTapPlayerView playerView, float posX) {
        if (player.getPlaybackState() == PlaybackState.STATE_ERROR ||
                player.getPlaybackState() == PlaybackState.STATE_NONE ||
                player.getPlaybackState() == PlaybackState.STATE_STOPPED) {

            playerView.cancelInDoubleTapMode();
            return false;
        }

        if (player.getCurrentPosition() > 500 && posX < playerView.getPlayerWidth() * 0.35)
            return false;

        if (player.getCurrentPosition() < player.getDuration() && posX > playerView.getPlayerWidth() * 0.65)
            return true;

        return false;
    }

    private void createRetainedMediaSession() {
        mEngineSession = PlaybackEngineSession.create(
                getContext(), mPlaybackPresenter, mPlayer, mExoPlayerController, mPlayerInitializer);
        mEngineSession.setVideo(getVideo());
        mMediaSession = mEngineSession.getMediaSession();
        mMediaSessionConnector = mEngineSession.getMediaSessionConnector();
        if (mMediaSession != null) {
            onMediaSessionCreated(mMediaSession);
        }
    }

    private void createMediaSession() {
        if (VERSION.SDK_INT <= 19 || getContext() == null) {
            // Fix Android 4.4 bug: java.lang.IllegalArgumentException: MediaButtonReceiver component may not be null
            return;
        }

        // NOTE: No way to disable only a notifications. We need to disable the media session instead.
        boolean disableNotifications = getPlayerTweaksData().isPlaybackNotificationsDisabled();
        mMediaSession = new MediaSessionCompat(getContext().getApplicationContext(), getContext().getPackageName()); // NOTE: mem leak fix (SegmentTimelineElement)
        mMediaSession.setActive(!disableNotifications);
        mMediaSessionConnector = new MediaSessionConnector(mMediaSession);

        try {
            mMediaSessionConnector.setPlayer(mPlayer);
        } catch (NoSuchMethodError e) {
            // Android 9, Sony
            // No virtual method setState(IJFJ)Landroid/media/session/PlaybackState$Builder;
            // in class Landroid/media/session/PlaybackState$Builder;
            return;
        }

        // NOTE: Don't set to null. This won't disable a notifications but makes them empty.
        mMediaSessionConnector.setMediaMetadataProvider(player -> {
            if (getVideo() == null) {
                return null;
            }

            MediaMetadataCompat.Builder metadataBuilder = new MediaMetadataCompat.Builder();

            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, getVideo().videoId);
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_TITLE, getVideo().getTitleFull());
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, getVideo().getTitleFull());
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_ARTIST, getVideo().getAuthor());
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, Helpers.toString(getVideo().getSecondTitleFull()));
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, getVideo().getCardImageUrl());
            metadataBuilder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON_URI, getVideo().getCardImageUrl());
            metadataBuilder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, getDurationMs());

            return metadataBuilder.build();
        });

        mMediaSessionConnector.setQueueNavigator(new BackboneQueueNavigator() {
            @Override
            public long getSupportedQueueNavigatorActions(Player player) {
                return PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS | PlaybackStateCompat.ACTION_SKIP_TO_NEXT;
            }

            @Override
            public void onSkipToPrevious(Player player, ControlDispatcher controlDispatcher) {
                mPlaybackPresenter.onPreviousClicked();
            }

            @Override
            public void onSkipToNext(Player player, ControlDispatcher controlDispatcher) {
                mPlaybackPresenter.onNextClicked();
            }
        });

        // Fix exoplayer pause when switching AFR. The code seems buggy.
        mMediaSessionConnector.setControlDispatcher(new DefaultControlDispatcher() {
            @Override
            public boolean dispatchSetPlayWhenReady(Player player, boolean playWhenReady) {
                // Fix exoplayer pause after activity is resumed (AFR switching).
                // It's tied to activity state transitioning because window has different mode.
                // NOTE: may be a problems with background playback or bluetooth button events
                if (System.currentTimeMillis() - getPlayerData().getAfrSwitchTimeMs() < 5_000) {
                    return false;
                }

                return super.dispatchSetPlayWhenReady(player, playWhenReady);
            }
        });

        onMediaSessionCreated(mMediaSession);
    }

    /** Called when the MediaSession is ready, and with null when it is released. */
    protected void onMediaSessionCreated(MediaSessionCompat session) {}

    /**
     * MOD (phone): lets a subclass take a control-row action itself (the phone player uses it to
     * route Share through one sheet in every player style). Returns false by default.
     */
    protected boolean onPlayerActionClicked(int actionId, int actionIndex) {
        return false;
    }

    private class PlayerActionListener implements VideoPlayerGlue.OnActionClickedListener {
        @Override
        public void onPrevious() {
            mPlaybackPresenter.onPreviousClicked();
        }

        @Override
        public void onNext() {
            mPlaybackPresenter.onNextClicked();
        }

        @Override
        public void onPlay() {
            mPlaybackPresenter.onPlayClicked();
        }

        @Override
        public void onPause() {
            mPlaybackPresenter.onPauseClicked();
        }

        @Override
        public void onAction(int actionId, int actionIndex) {
            if (onPlayerActionClicked(actionId, actionIndex)) {
                return;
            }
            mPlaybackPresenter.onButtonClicked(actionId, actionIndex);
        }

        @Override
        public void onLongAction(int actionId, int actionIndex) {
            mPlaybackPresenter.onButtonLongClicked(actionId, actionIndex);
        }

        @Override
        public void onTopEdgeFocused() {
            showOverlay(false);
        }

        @Override
        public boolean onKeyDown(int keyCode) {
            return mPlaybackPresenter.onKeyDown(keyCode);
        }
    }

    // Begin Ui events

    @Override
    public void setVideo(Video video) {
        mExoPlayerController.setVideo(video);
        if (mEngineSession != null) {
            mEngineSession.setVideo(video);
        }

        if (mPlayerGlue != null && video != null) {
            // Preserve player formatting
            mPlayerGlue.setTitle(video.getTitleFull() != null ? video.getTitleFull() : "...");
            mPlayerGlue.setSubtitle(video.getSecondTitleFull() != null ? createSubtitle(video) : "...");
            mPlayerGlue.setVideo(video);
        }
    }

    @Override
    public void showBackground(String url) {
        // No separate background image.
    }

    @Override
    public void showBackgroundColor(int colorResId) {
        View root = getView();
        if (root != null) {
            root.setBackgroundColor(ContextCompat.getColor(getContext(), colorResId));
        }
    }

    private CharSequence createSubtitle(Video video) {
        CharSequence result = video.getSecondTitleFull();

        if (getContext() != null && video.isLive) {
            result = TextUtils.concat( result, " ", Video.TERTIARY_TEXT_DELIM, " ", Utils.color(getContext().getString(com.youtubeneo.app.common.R.string.badge_live), ContextCompat.getColor(getContext(), com.youtubeneo.app.common.R.color.red)));
        }

        if (getContext() != null && video.likeCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.likeCount, Helpers.NON_BREAKING_SPACE, Helpers.THUMB_UP); // color of thumb cannot be changed
        }

        if (getContext() != null && video.dislikeCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.dislikeCount, Helpers.NON_BREAKING_SPACE, Helpers.THUMB_DOWN); // color of thumb cannot be changed
        }

        if (getContext() != null && video.subscriberCount != null) {
            result = TextUtils.concat(result, " ", Video.TERTIARY_TEXT_DELIM, " ", video.subscriberCount.replace(" ", Helpers.NON_BREAKING_SPACE));
        }

        return result;
    }

    private CharSequence createNextTitle(Video video) {
        CharSequence result = null;

        if (video != null) {
            result = YouTubeHelper.createInfo(video.getTitle(), video.getAuthor());
        }

        return result;
    }

    @Override
    public void loadStoryboard() {
        StoryboardSeekDataProvider provider = mPlayerGlue != null ? mPlayerGlue.getSeekProvider() : null;
        if (provider != null && mExoPlayerController != null) {
            provider.init(getVideo(), mExoPlayerController.getDurationMs());
        }
    }

    @Override
    public void setTitle(String title) {
        mPlayerGlue.setTitle(title);
    }

    @Override
    public void showProgressBar(boolean show) {
        if (mExoPlayerController == null
                || mExoPlayerController.isLoading() || mExoPlayerController.isBuffering()) {
            return;
        }
        View root = getView();
        if (root == null) {
            return;
        }
        if (mProgressBar == null) {
            ProgressBar progressBar = new ProgressBar(getContext());
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
            if (root instanceof ViewGroup) {
                ((ViewGroup) root).addView(progressBar, lp);
            }
            mProgressBar = progressBar;
        }
        mProgressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    public void setSeekBarSegments(List<SeekBarSegment> segments) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setSeekBarSegments(segments);
        }
    }

    @Override
    public void updateEndingTime() {
        if (getView() != null) {
            EndingTimeView endingTime = getView().findViewById(R.id.global_ending_time);
            endingTime.update();
        }
    }

    @Override
    public void setChatReceiver(ChatReceiver chatReceiver) {
        if (getView() != null) {
            LiveChatView liveChat = getView().findViewById(R.id.live_chat);
            liveChat.setChatReceiver(chatReceiver);
        }
    }

    // End Ui events

    // Begin Engine Events

    @Override
    public void openSabr(MediaItemFormatInfo formatInfo) {
        mExoPlayerController.openSabr(formatInfo);
    }

    @Override
    public void openDash(MediaItemFormatInfo formatInfo) {
        mExoPlayerController.openDash(formatInfo);
    }

    @Override
    public void openDash(InputStream dashManifest) {
        mExoPlayerController.openDash(dashManifest);
    }

    @Override
    public void openDashUrl(String dashManifestUrl) {
        mExoPlayerController.openDashUrl(dashManifestUrl);
    }

    @Override
    public void openHlsUrl(String hlsPlaylistUrl) {
        mExoPlayerController.openHlsUrl(hlsPlaylistUrl);
    }

    @Override
    public void openUrlList(List<String> urlList) {
        mExoPlayerController.openUrlList(urlList);
    }

    @Override
    public void openMerged(MediaItemFormatInfo formatInfo, String hlsPlaylistUrl) {
        mExoPlayerController.openMerged(formatInfo, hlsPlaylistUrl);
    }

    @Override
    public void openMerged(InputStream dashManifest, String hlsPlaylistUrl) {
        mExoPlayerController.openMerged(dashManifest, hlsPlaylistUrl);
    }

    @Override
    public long getPositionMs() {
        return mExoPlayerController != null ? mExoPlayerController.getPositionMs() : 0L;
    }

    @Override
    public void setPositionMs(long positionMs) {
        mExoPlayerController.setPositionMs(positionMs);
    }

    @Override
    public long getDurationMs() {
        return mExoPlayerController != null ? mExoPlayerController.getDurationMs() : 0L;
    }

    @Override
    public void setPlayWhenReady(boolean play) {
        if (mExoPlayerController != null) {
            mExoPlayerController.setPlayWhenReady(play);
        }
    }

    @Override
    public boolean getPlayWhenReady() {
        return mExoPlayerController != null && mExoPlayerController.getPlayWhenReady();
    }

    @Override
    public boolean isPlaying() {
        return mExoPlayerController != null && mExoPlayerController.isPlaying();
    }

    @Override
    public boolean isLoading() {
        return mExoPlayerController.isLoading();
    }

    public boolean isBuffering() {
        return mExoPlayerController != null && mExoPlayerController.isBuffering();
    }

    @Override
    public List<FormatItem> getVideoFormats() {
        return mExoPlayerController.getVideoFormats();
    }

    @Override
    public List<FormatItem> getAudioFormats() {
        return mExoPlayerController.getAudioFormats();
    }

    @Override
    public List<FormatItem> getSubtitleFormats() {
        return mExoPlayerController.getSubtitleFormats();
    }

    @Override
    public void setFormat(FormatItem formatItem) {
        // Android 4.4 fix for format selection dialog (player destroyed when dialog is focused)
        mExoPlayerController.selectFormat(formatItem);
    }

    @Override
    public FormatItem getVideoFormat() {
        return mExoPlayerController.getVideoFormat();
    }

    @Override
    public FormatItem getAudioFormat() {
        return mExoPlayerController.getAudioFormat();
    }

    @Override
    public FormatItem getSubtitleFormat() {
        return mExoPlayerController.getSubtitleFormat();
    }

    @Override
    public boolean isEngineInitialized() {
        return mPlayer != null;
    }

    @Override
    public void blockEngine(boolean block) {
        mIsEngineBlocked = block;
        if (mEngineSession != null) {
            mEngineSession.setBlocked(block);
        }
    }

    @Override
    public boolean isEngineBlocked() {
        return mIsEngineBlocked;
    }

    public void setVideoTrackEnabled(boolean enabled) {
        if (mExoPlayerController != null) {
            mExoPlayerController.setVideoTrackEnabled(enabled);
        }
    }

    @Override
    public boolean isInPIPMode() {
        PlaybackActivity playbackActivity = (PlaybackActivity) getActivity();

        if (playbackActivity == null) {
            return false;
        }

        // Old api fix
        return playbackActivity.isInPipMode();
    }

    @Override
    public boolean containsMedia() {
        return mExoPlayerController.containsMedia();
    }

    @Override
    public float getSpeed() {
        return mExoPlayerController.getSpeed();
    }

    @Override
    public void setSpeed(float speed) {
        mExoPlayerController.setSpeed(speed);
        // NOTE: Real speed isn't changed immediately, so use supplied speed data
        setButtonState(com.youtubeneo.app.common.R.id.action_video_speed, speed != 1.0f ? PlayerUI.BUTTON_ON : PlayerUI.BUTTON_OFF);
    }

    @Override
    public float getPitch() {
        return mExoPlayerController.getPitch();
    }

    @Override
    public void setPitch(float pitch) {
        mExoPlayerController.setPitch(pitch);
    }

    @Override
    public float getVolume() {
        return mExoPlayerController.getVolume();
    }

    @Override
    public void setVolume(float volume) {
        mExoPlayerController.setVolume(volume);
    }

    @Override
    public int getResizeMode() {
        return getResize();
    }

    @Override
    public void setResizeMode(int mode) {
        setResize(mode);
    }

    @Override
    public void setZoomPercents(int percents) {
        setZoom(percents);
    }

    @Override
    public void setAspectRatio(float ratio) {
        setAspect(ratio);
    }

    @Override
    public void setRotationAngle(int angle) {
        setRotation(angle);
    }

    @Override
    public void setVideoFlipEnabled(boolean enabled) {
        setFlipEnabled(enabled);
    }

    @Override
    public void setVideoGravity(int gravity) {
        setGravity(gravity);
    }

    @Override
    public Throwable getUnthrownError() {
        return mExoPlayerController != null ? mExoPlayerController.getUnthrownError() : null;
    }

    // End Engine Events

    @Override
    public void onDestroy() {
        super.onDestroy();

        Log.d(TAG, "Destroying PlaybackFragment...");

        Activity activity = getActivity();
        boolean finishing = activity != null ? activity.isFinishing() : isRemoving();
        boolean changingConfigurations = activity != null && activity.isChangingConfigurations();
        boolean retain = PlaybackEngineRetentionPolicy.shouldRetainOnDestroy(
                RetainedPlaybackState.isEnabled(),
                mPlayer != null && mEngineSession != null,
                finishing,
                changingConfigurations,
                mIsEngineBlocked,
                getPlayerData().getBackgroundMode() == PlayerData.BACKGROUND_MODE_SOUND);

        if (retain) {
            Log.d(TAG, "Retaining playback session: changingConfig=" + changingConfigurations
                    + " blocked=" + mIsEngineBlocked);
            mEngineSession.setBlocked(mIsEngineBlocked);
            mEngineSession.setVideo(getVideo());
            detachPlayerUi();
        } else {
            // Fix situations when engine didn't properly destroyed.
            // E.g. after closing dialogs.
            releasePlayer();
        }

        if (mPlaybackPresenter.getView() == this) {
            mPlaybackPresenter.onViewDestroyed();
        }
        mPlaybackPresenter.onViewDetached(this);
    }

    @Override
    public Video getVideo() {
        if (mExoPlayerController == null) {
            return null;
        }

        return mExoPlayerController.getVideo();
    }

    @Override
    public void finish() {
        Activity activity = getActivity();
        if (activity != null) {
            activity.finish();
        }
    }

    @Override
    public void finishReally() {
        Activity activity = getActivity();
        if (activity instanceof PlaybackActivity) {
            ((PlaybackActivity) activity).finishReally();
        } else if (activity != null) {
            activity.finish();
        }
    }

    @Override
    public boolean isOverlayShown() {
        return mControlsOverlayVisible;
    }

    public boolean isSuggestionsShown() {
        return false;
    }

    public boolean isControlsShown() {
        return mControlsOverlayVisible;
    }

    public void tickle() {
        showControlsOverlay(true);
        mUiHandler.removeCallbacks(mAutoHideControls);
        mUiHandler.postDelayed(mAutoHideControls, 3000);
    }

    public void showControlsOverlay(boolean runAnimation) {
        mControlsOverlayVisible = true;

        // Do throttle. Called so many times. Rely on boxing because initial state is unknown.
        if (mIsControlsShownPreviously != null && mIsControlsShownPreviously) {
            return;
        }

        updatePlayerBackground();

        if (mPlayerGlue != null) {
            mPlayerGlue.setControlsVisibility(true);
        }

        if (mPlaybackPresenter != null) {
            mPlaybackPresenter.onControlsShown(true);
        }

        mIsControlsShownPreviously = true;
    }

    public void hideControlsOverlay(boolean runAnimation) {
        mControlsOverlayVisible = false;
        mUiHandler.removeCallbacks(mAutoHideControls);

        // Do throttle. Called so many times. Rely on boxing because initial state is unknown.
        if (mIsControlsShownPreviously != null && !mIsControlsShownPreviously) {
            return;
        }

        if (mPlayerGlue != null) {
            mPlayerGlue.setControlsVisibility(false);
        }

        if (mPlaybackPresenter != null) {
            mPlaybackPresenter.onControlsShown(false);
        }

        mIsControlsShownPreviously = false;
    }

    /**
     * Show controls or suggestions: depending what has been shown last.
     */
    public void showOverlay(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        if (show) {
            showControlsOverlay(true);
        } else {
            hideControlsOverlay(true);
        }
    }

    public void showSuggestions(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        showOverlay(show);
    }

    /**
     * The same as {@link #showOverlay(boolean)} but scrolls from suggestions to controls if needed.
     */
    public void showControls(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        showOverlay(show);
    }

    @Override
    public int getButtonState(int buttonId) {
        if (mPlayerGlue == null) {
            return -1;
        }

        return mPlayerGlue.getButtonState(buttonId);
    }

    @Override
    public void setButtonState(int buttonId, int buttonState) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setButtonState(buttonId, buttonState);
        }
    }

    @Override
    public void setChannelIcon(String iconUrl) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setChannelIcon(iconUrl);
        }
    }

    @Override
    public void setSeekPreviewTitle(String title) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setSeekPreviewTitle(title); // seeking ui
            // NOTE: setBody re-renders ui on change
            //mPlayerGlue.setBody(title); // full ui
        }
    }

    @Override
    public void setNextTitle(Video nextVideo) {
        if (mPlayerGlue != null) {
            mPlayerGlue.setNextTitle(createNextTitle(nextVideo));
        }
    }

    @Override
    public void showDebugInfo(boolean show) {
        createDebugManager();
        if (mDebugInfoManager != null) {
            mDebugInfoManager.show(show);
        }
    }

    @Override
    public void showSubtitles(boolean show) {
        createSubtitleManager();
        if (mSubtitleManager != null) {
            mSubtitleManager.show(show);
        }
    }

    public boolean isDebugInfoShown() {
        createDebugManager();
        return mDebugInfoManager != null && mDebugInfoManager.isShown();
    }

    @Override
    public void updateSuggestions(VideoGroup group) {
    }

    @Override
    public void removeSuggestions(VideoGroup group) {
    }

    @Override
    public int getSuggestionsIndex(VideoGroup group) {
        return -1;
    }

    @Override
    public VideoGroup getSuggestionsByIndex(int rowIndex) {
        return null;
    }

    @Override
    public void focusSuggestedItem(int index) {
    }

    @Override
    public void focusSuggestedItem(Video video) {
    }

    @Override
    public void resetSuggestedPosition() {
    }

    @Override
    public void clearSuggestions() {
    }

    @Override
    public boolean isSuggestionsEmpty() {
        return true;
    }

    /* End PlayerController */

    private boolean isControlsOverlayVisible() {
        return mControlsOverlayVisible;
    }

    /**
     * Simply recreates exoplayer objects (silently) if prev track (current from this perspective) isn't empty<br/>
     * Fixes video artifacts when switching to the next video.<br/>
     * Also could help with memory leaks(??)<br/>
     * Without this also you'll have problems with track quality switching(??).
     */
    @Override
    public void resetPlayerState() {
        mExoPlayerController.resetPlayerState();
        // Hide last frame of the previous video
        showBackgroundColor(R.color.player_background);
        setChatReceiver(null);
        setSeekBarSegments(null);
        setSeekPreviewTitle(null);
    }

    @Override
    public boolean isEmbed() {
        return false;
    }

    @Override
    public boolean isEmbedMuted() {
        return false;
    }

    /**
     * PIP mode fix
     */
    private void showHideWidgets(boolean show) {
        View root = getView();

        if (root != null) {
            View overlay = root.findViewById(R.id.player_overlay_wrapper);

            if (overlay != null) {
                overlay.setVisibility(show ? View.VISIBLE : View.GONE);
            }

            View liveChat = root.findViewById(R.id.live_chat_wrapper);

            if (liveChat != null) {
                liveChat.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        }
    }

    /**
     * UI couldn't be properly displayed in PIP mode<br/>
     * Also UI may auto hide if user holds seek (< or > buttons).
     */
    private boolean forbidShowOverlay(boolean show) {
        boolean showUiInPip = show && isInPIPMode();
        boolean hideUiSeeking = !show && mPlayerGlue != null && mPlayerGlue.isSeeking();
        return showUiInPip || hideUiSeeking;
    }

    // ---- Video surface (formerly SurfacePlaybackFragment) ------------------------------------

    public void setSurfaceHolderCallback(SurfaceHolder.Callback callback) {
        if (mVideoSurfaceWrapper != null) {
            mVideoSurfaceWrapper.setSurfaceHolderCallback(callback);
        }
    }

    protected void onVideoSizeChanged(int width, int height) {
        if (height <= 0 || mVideoSurfaceRoot == null) {
            return;
        }
        mVideoAspectRatio = ((float) width) / height;
        mVideoSurfaceRoot.setAspectRatio(calculateAspectRatio());
    }

    public View getSurfaceView() {
        return mVideoSurfaceWrapper != null ? mVideoSurfaceWrapper.getSurfaceView() : null;
    }

    @Override
    public void onDestroyView() {
        View root = getView();
        if (root != null) {
            View progress = mProgressBar;
            if (progress != null && root instanceof ViewGroup) {
                ((ViewGroup) root).removeView(progress);
            }
        }
        mProgressBar = null;
        mVideoSurfaceWrapper = null;
        mVideoSurfaceRoot = null;
        mSubtitles = null;
        super.onDestroyView();
    }

    protected int getResize() {
        return mVideoSurfaceRoot != null ? mVideoSurfaceRoot.getResizeMode() : AspectRatioFrameLayout.RESIZE_MODE_FIT;
    }

    protected void setResize(int resizeMode) {
        if (mVideoSurfaceRoot != null) {
            mVideoSurfaceRoot.setResizeMode(resizeMode);
        }
    }

    protected void setZoom(int percents) {
        if (mVideoSurfaceRoot != null) {
            mVideoSurfaceRoot.setZoom(percents);
        }
    }

    protected void setAspect(float aspectRatio) {
        mAspectRatio = aspectRatio;
        if (mVideoSurfaceRoot != null) {
            mVideoSurfaceRoot.setAspectRatio(calculateAspectRatio());
        }
    }

    protected void setRotation(int angle) {
        if (mVideoSurfaceRoot == null || mVideoSurfaceWrapper == null
                || Helpers.floatEquals(mVideoSurfaceRoot.getRotation(), angle)) {
            return;
        }
        if (mVideoSurfaceWrapper instanceof TextureViewWrapper) {
            mVideoSurfaceRoot.setRotation(angle);
        } else {
            mVideoSurfaceRoot.removeView(mVideoSurfaceWrapper.getSurfaceView());
            mVideoSurfaceWrapper = new TextureViewWrapper(getContext(), (ViewGroup) getView());
            mVideoSurfaceRoot.addView(mVideoSurfaceWrapper.getSurfaceView(), 0);
            mVideoSurfaceRoot.setRotation(angle);
            restartEngine();
        }
    }

    protected void setFlipEnabled(boolean enabled) {
        float scaleX = enabled ? -1f : 1f;
        if (mVideoSurfaceRoot == null || mVideoSurfaceWrapper == null
                || Helpers.floatEquals(mVideoSurfaceRoot.getScaleX(), scaleX)) {
            return;
        }
        if (mVideoSurfaceWrapper instanceof TextureViewWrapper) {
            mVideoSurfaceRoot.setScaleX(scaleX);
        } else {
            mVideoSurfaceRoot.removeView(mVideoSurfaceWrapper.getSurfaceView());
            mVideoSurfaceWrapper = new TextureViewWrapper(getContext(), (ViewGroup) getView());
            mVideoSurfaceRoot.addView(mVideoSurfaceWrapper.getSurfaceView(), 0);
            mVideoSurfaceRoot.setScaleX(scaleX);
            restartEngine();
        }
    }

    private void scaleIfNeeded() {
        if (!(mVideoSurfaceWrapper instanceof TextureViewWrapper) || mVideoSurfaceRoot == null) {
            return;
        }
        if (mVideoSurfaceRoot.getWidth() == 0 || mVideoSurfaceRoot.getHeight() == 0) {
            return;
        }
        float angle = mVideoSurfaceRoot.getRotation();
        int width, height;
        if (Helpers.floatEquals(angle, 90) || Helpers.floatEquals(angle, 270)) {
            float ratio = mVideoSurfaceRoot.getWidth() / ((float) mVideoSurfaceRoot.getHeight());
            width = mVideoSurfaceRoot.getHeight();
            height = (int) (mVideoSurfaceRoot.getHeight() / ratio);
        } else {
            width = mVideoSurfaceRoot.getWidth();
            height = mVideoSurfaceRoot.getHeight();
        }
        View textureView = mVideoSurfaceWrapper.getSurfaceView();
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) textureView.getLayoutParams();
        params.width = width;
        params.height = height;
        params.gravity = Gravity.CENTER;
        textureView.setLayoutParams(params);
    }

    protected void setPixelRatio(float pixelRatio) {
        mPixelRatio = pixelRatio;
    }

    protected void setBackgroundResource(int resId) {
        if (resId <= 0 || mBackgroundResId == resId) {
            return;
        }
        View root = getView();
        if (root != null) {
            View backgroundView = root.findViewById(R.id.playback_fragment_background);
            if (backgroundView == null) {
                backgroundView = root;
            }
            backgroundView.setBackgroundResource(resId);
            mBackgroundResId = resId;
        }
    }

    protected void setGravity(int gravity) {
        if (mVideoSurfaceRoot == null) {
            return;
        }
        ViewUtil.setGravity(mVideoSurfaceRoot, gravity);
        scaleSubtitles(gravity);
    }

    private void scaleSubtitles(int gravity) {
        if (mSubtitles == null) {
            return;
        }
        if ((gravity & Gravity.START) == Gravity.START) {
            scaleSubtitles(scaleSubsWidth(), scaleSubsPadding(), Gravity.START);
        } else if ((gravity & Gravity.END) == Gravity.END) {
            scaleSubtitles(scaleSubsWidth(), scaleSubsPadding(), Gravity.END);
        } else if ((gravity & Gravity.CENTER) == Gravity.CENTER) {
            scaleSubtitles(ViewGroup.LayoutParams.MATCH_PARENT, mSubtitlesPadding, Gravity.CENTER);
        }
    }

    private void scaleSubtitles(int width, int padding, int gravity) {
        ViewUtil.setWidth(mSubtitles, width);
        ViewUtil.setPadding(mSubtitles, padding);
        ViewUtil.setGravity(mSubtitles, gravity);
    }

    private int scaleSubsWidth() {
        View parent = (View) mSubtitles.getParent();
        return parent.getWidth() / 100 * calculateZoom();
    }

    private int scaleSubsPadding() {
        return mSubtitlesPadding / 100 * calculateZoom();
    }

    private int calculateZoom() {
        View parent = (View) mSubtitles.getParent();
        if (parent.getWidth() == 0 || mVideoSurfaceRoot == null) {
            return 100;
        }
        int widthRatio = mVideoSurfaceRoot.getWidth() * 100 / parent.getWidth();
        return mVideoSurfaceRoot.getZoom() * widthRatio / 100;
    }

    private float calculateAspectRatio() {
        return (mAspectRatio == 0 ? mVideoAspectRatio : mAspectRatio) * mPixelRatio;
    }

    private MainUIData getMainUIData() {
        return MainUIData.instance(getContext());
    }

    private PlayerData getPlayerData() {
        return PlayerData.instance(getContext());
    }

    private PlayerTweaksData getPlayerTweaksData() {
        return PlayerTweaksData.instance(getContext());
    }
}
