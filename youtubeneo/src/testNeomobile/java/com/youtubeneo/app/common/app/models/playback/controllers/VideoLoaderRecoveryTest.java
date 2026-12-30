package com.youtubeneo.app.common.app.models.playback.controllers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;

import com.youtubeneo.app.common.app.models.data.Video;
import com.youtubeneo.app.common.app.models.playback.listener.PlayerEventListener;
import com.youtubeneo.app.common.app.views.PlaybackView;
import com.youtubeneo.mediaserviceinterfaces.data.MediaItemFormatInfo;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;
import org.robolectric.shadows.ShadowSystemClock;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import io.reactivex.rxjava3.disposables.Disposable;

/**
 * Tests the recovery wiring in {@link VideoLoaderController}: a reload drops the failed format
 * info and cancels an in-flight prefetch of the same video, format errors use the bounded recovery
 * policy, and the format-info cache keeps three recent videos for swipe back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class VideoLoaderRecoveryTest {
    private static final String TAG = "VideoLoaderRecoveryTest";

    @Test
    public void reloadCancelsCurrentPrefetchDropsCacheAndRequestsFreshLoad() throws Exception {
        TestLoader loader = new TestLoader();
        loader.video = video("vidA");
        AtomicInteger reloads = new AtomicInteger();
        loader.mainController = (PlayerEventListener) Proxy.newProxyInstance(
                PlayerEventListener.class.getClassLoader(),
                new Class<?>[]{PlayerEventListener.class}, (proxy, method, args) -> {
                    if ("onNewVideo".equals(method.getName())) {
                        reloads.incrementAndGet();
                    }
                    return defaultValue(method.getReturnType());
                });
        MediaItemFormatInfo infoA = formatInfo();
        MediaItemFormatInfo infoOther = formatInfo();
        invoke(loader, "putFormatInfo", new Class[]{String.class, MediaItemFormatInfo.class},
                "vidA", infoA);
        invoke(loader, "putFormatInfo", new Class[]{String.class, MediaItemFormatInfo.class},
                "vidOther", infoOther);

        TestDisposable action = new TestDisposable();
        setField(loader, "mPrefetchAction", action);
        setField(loader, "mPrefetchingVideoId", "vidA");
        setField(loader, "mPendingPrefetchVideoId", "vidA");
        setField(loader, "mPrefetchGeneration", 5);

        loader.reloadVideo();

        assertTrue("in-flight prefetch of the failing video must be disposed", action.isDisposed());
        assertNull(getField(loader, "mPrefetchAction"));
        assertNull(getField(loader, "mPrefetchingVideoId"));
        assertNull(getField(loader, "mPendingPrefetchVideoId"));
        assertEquals(6, ((Integer) getField(loader, "mPrefetchGeneration")).intValue());
        assertNull("failed format info must be dropped", peek(loader, "vidA"));
        assertSame("other cached videos must stay usable", infoOther, peek(loader, "vidOther"));

        // The delayed reload still runs and requests a fresh load of the same video.
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(1_200, TimeUnit.MILLISECONDS);
        assertEquals(1, reloads.get());
    }

    @Test
    public void reloadDoesNotCancelPrefetchForAnotherVideo() throws Exception {
        TestLoader loader = new TestLoader();
        loader.video = video("vidA");
        TestDisposable action = new TestDisposable();
        setField(loader, "mPrefetchAction", action);
        setField(loader, "mPrefetchingVideoId", "vidNext");
        setField(loader, "mPendingPrefetchVideoId", "vidNext");
        setField(loader, "mPrefetchGeneration", 3);

        invoke(loader, "clearCurrentFormatInfo");

        assertFalse("unrelated in-flight prefetch must be untouched", action.isDisposed());
        assertEquals("vidNext", getField(loader, "mPrefetchingVideoId"));
        assertEquals(3, ((Integer) getField(loader, "mPrefetchGeneration")).intValue());
    }

    @Test
    public void formatErrorsAreBoundedPerVideoAndWindow() throws Exception {
        TestLoader loader = new TestLoader();
        loader.video = video("vidA");
        CountingErrorFixer fixer = new CountingErrorFixer();
        setField(loader, "mErrorFixerController", fixer);
        MediaItemFormatInfo infoA = formatInfo();
        invoke(loader, "putFormatInfo", new Class[]{String.class, MediaItemFormatInfo.class},
                "vidA", infoA);
        Throwable error = new RuntimeException("loadFormatInfo failed");

        invoke(loader, "handleFormatError", new Class[]{String.class, Throwable.class}, "vidA", error);
        assertEquals(1, fixer.fixes);
        assertNull("failed format info must be dropped", peek(loader, "vidA"));
        invoke(loader, "handleFormatError", new Class[]{String.class, Throwable.class}, "vidA", error);
        assertEquals(2, fixer.fixes);
        invoke(loader, "handleFormatError", new Class[]{String.class, Throwable.class}, "vidA", error);
        assertEquals("third failure in the same window must not run another fix", 2, fixer.fixes);

        invoke(loader, "handleFormatError", new Class[]{String.class, Throwable.class}, "vidB", error);
        assertEquals("a new video gets a fresh budget", 3, fixer.fixes);

        ShadowSystemClock.advanceBy(Duration.ofMillis(FormatErrorRecoveryPolicy.WINDOW_MS + 1));
        invoke(loader, "handleFormatError", new Class[]{String.class, Throwable.class}, "vidA", error);
        assertEquals("a new window allows recovery again", 4, fixer.fixes);
    }

    @Test
    public void formatInfoCacheKeepsThreeRecentVideosAndExpires() throws Exception {
        TestLoader loader = new TestLoader();
        MediaItemFormatInfo a = formatInfo();
        MediaItemFormatInfo b = formatInfo();
        MediaItemFormatInfo c = formatInfo();
        MediaItemFormatInfo d = formatInfo();
        put(loader, "a", a);
        put(loader, "b", b);
        put(loader, "c", c);

        // Swipe back to A: it becomes the most recently used entry.
        assertSame(a, peek(loader, "a"));
        put(loader, "d", d);
        assertSame(a, peek(loader, "a"));
        assertSame(c, peek(loader, "c"));
        assertSame(d, peek(loader, "d"));
        assertNull("least recently used entry must be evicted", peek(loader, "b"));

        // Taking an entry consumes it: the next load fetches fresh format info.
        assertSame(d, invoke(loader, "takePrefetchedFormatInfo", new Class[]{String.class}, "d"));
        assertNull(invoke(loader, "takePrefetchedFormatInfo", new Class[]{String.class}, "d"));

        ShadowSystemClock.advanceBy(Duration.ofMillis(600_001));
        assertNull("expired format info must not be reused", peek(loader, "a"));
    }

    private static Video video(String id) {
        Video video = new Video();
        video.videoId = id;
        return video;
    }

    private static MediaItemFormatInfo formatInfo() {
        return (MediaItemFormatInfo) Proxy.newProxyInstance(
                MediaItemFormatInfo.class.getClassLoader(),
                new Class<?>[]{MediaItemFormatInfo.class},
                (proxy, method, args) -> defaultValue(method.getReturnType()));
    }

    private static void put(TestLoader loader, String id, MediaItemFormatInfo info) throws Exception {
        invoke(loader, "putFormatInfo", new Class[]{String.class, MediaItemFormatInfo.class}, id, info);
    }

    private static MediaItemFormatInfo peek(TestLoader loader, String id) throws Exception {
        return (MediaItemFormatInfo) invoke(loader, "peekPrefetchedFormatInfo",
                new Class[]{String.class}, id);
    }

    private static final class TestLoader extends VideoLoaderController {
        Video video;
        PlaybackView player = (PlaybackView) Proxy.newProxyInstance(
                PlaybackView.class.getClassLoader(), new Class<?>[]{PlaybackView.class},
                (proxy, method, args) -> {
                    if ("isEngineInitialized".equals(method.getName())) {
                        return true;
                    }
                    return defaultValue(method.getReturnType());
                });
        PlayerEventListener mainController;

        @Override
        public Video getVideo() {
            return video;
        }

        @Override
        public PlaybackView getPlayer() {
            return player;
        }

        @Override
        protected PlayerEventListener getMainController() {
            return mainController;
        }
    }

    private static final class TestDisposable implements Disposable {
        private boolean mDisposed;

        @Override
        public void dispose() {
            mDisposed = true;
        }

        @Override
        public boolean isDisposed() {
            return mDisposed;
        }
    }

    private static final class CountingErrorFixer extends ErrorFixerController {
        int fixes;

        @Override
        public void runFormatErrorAction(Throwable error) {
            fixes++;
        }
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        return null;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = VideoLoaderController.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = VideoLoaderController.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args)
            throws Exception {
        Method method = VideoLoaderController.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    private static Object invoke(Object target, String name) throws Exception {
        return invoke(target, name, new Class<?>[0]);
    }
}
