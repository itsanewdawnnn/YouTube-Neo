package com.youtubeneo.app.mobile.ui.signin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.PendingIntent;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Status;
import com.youtubeneo.app.R;
import com.youtubeneo.app.common.app.presenters.SignInPresenter;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Plug-and-play Google sign-in (AuthorizationClient): the screen starts Google authorization on
 * its own, completes the session from the returned access token, closes itself, and maps Google
 * errors to plain user messages.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class MobileSignInAuthorizationTest {

    private static final class TestActivity extends FragmentActivity {}

    private static AuthorizationResult tokenResult(String accessToken) {
        return new AuthorizationResult(null, accessToken, null, Collections.emptyList(), null, null);
    }

    private static MobileSignInFragment attach(ActivityController<TestActivity> controller,
                                               MobileSignInFragment.AuthorizationStarter starter,
                                               MobileSignInFragment.SignInCompleter completer) {
        MobileSignInFragment fragment = new MobileSignInFragment();
        fragment.setAuthorizationStarter(starter);
        fragment.setSignInCompleter(completer);
        controller.get().getSupportFragmentManager().beginTransaction()
                .add(android.R.id.content, fragment)
                .commitNow();
        if (controller.get().getLifecycle().getCurrentState() == androidx.lifecycle.Lifecycle.State.CREATED) {
            controller.start().resume();
        }
        return fragment;
    }

    private static String text(FragmentActivity activity, int id) {
        return ((TextView) activity.findViewById(id)).getText().toString();
    }

    private static int visibility(FragmentActivity activity, int id) {
        return activity.findViewById(id).getVisibility();
    }

    @Test
    public void immediateAccessTokenCompletesSignInAndClosesTheScreen() {
        ActivityController<TestActivity> controller =
                Robolectric.buildActivity(TestActivity.class).create();
        AtomicReference<String> token = new AtomicReference<>();
        AtomicReference<Long> expiry = new AtomicReference<>();
        MobileSignInFragment fragment = attach(controller,
                (context, callback) -> callback.onResult(tokenResult("google-access-token")),
                (accessToken, expiresAtMs, onSuccess, onError) -> {
                    token.set(accessToken);
                    expiry.set(expiresAtMs);
                    onSuccess.run();
                });

        assertEquals("google-access-token", token.get());
        assertTrue(expiry.get() > System.currentTimeMillis());
        assertTrue(controller.get().isFinishing());
        assertEquals(View.GONE, visibility(controller.get(), R.id.signin_error_block));
    }

    @Test
    public void pendingResolutionKeepsWaitingForGoogleWithoutCompleting() {
        ActivityController<TestActivity> controller =
                Robolectric.buildActivity(TestActivity.class).create();
        AtomicInteger completed = new AtomicInteger();
        PendingIntent pendingIntent = PendingIntent.getActivity(controller.get(), 0,
                new Intent(), PendingIntent.FLAG_IMMUTABLE);
        AuthorizationResult resolution = new AuthorizationResult(
                null, null, null, Collections.emptyList(), null, pendingIntent);

        MobileSignInFragment fragment = new MobileSignInFragment();
        fragment.setResolutionStarter(intent -> {
            assertEquals(resolution.getPendingIntent(), intent);
            return true;
        });
        fragment.setAuthorizationStarter((context, callback) -> callback.onResult(resolution));
        fragment.setSignInCompleter(
                (accessToken, expiresAtMs, onSuccess, onError) -> completed.incrementAndGet());
        controller.get().getSupportFragmentManager().beginTransaction()
                .add(android.R.id.content, fragment)
                .commitNow();
        controller.start().resume();

        assertEquals(0, completed.get());
        assertEquals(View.VISIBLE, visibility(controller.get(), R.id.signin_wait_block));
        assertEquals(controller.get().getString(R.string.mobile_signin_continue),
                text(controller.get(), R.id.signin_status));
        assertFalse(controller.get().isFinishing());
    }

    @Test
    public void cancelledGoogleScreenShowsCancelledMessageAndRetryRestarts() {
        ActivityController<TestActivity> controller =
                Robolectric.buildActivity(TestActivity.class).create();
        AtomicInteger starts = new AtomicInteger();
        MobileSignInFragment fragment = attach(controller,
                (context, callback) -> {
                    starts.incrementAndGet();
                    callback.onError(new ApiException(new Status(CommonStatusCodes.CANCELED)));
                },
                (accessToken, expiresAtMs, onSuccess, onError) -> onSuccess.run());

        assertEquals(View.VISIBLE, visibility(controller.get(), R.id.signin_error_block));
        assertEquals(controller.get().getString(R.string.mobile_signin_error_cancelled),
                text(controller.get(), R.id.signin_error_body));
        assertFalse(controller.get().isFinishing());

        controller.get().findViewById(R.id.signin_retry_button).performClick();
        assertEquals(2, starts.get());
        assertEquals(View.VISIBLE, visibility(controller.get(), R.id.signin_error_block));
    }

    @Test
    public void developerErrorShowsConfigurationMessage() {
        ActivityController<TestActivity> controller =
                Robolectric.buildActivity(TestActivity.class).create();
        attach(controller,
                (context, callback) -> callback.onError(
                        new ApiException(new Status(CommonStatusCodes.DEVELOPER_ERROR))),
                (accessToken, expiresAtMs, onSuccess, onError) -> onSuccess.run());

        assertEquals(controller.get().getString(R.string.mobile_signin_error_config),
                text(controller.get(), R.id.signin_error_body));
    }

    @Test
    public void driveBackupIntentIsRecognizedAsDriveSignIn() {
        ActivityController<TestActivity> controller = Robolectric.buildActivity(TestActivity.class,
                new Intent().putExtra(SignInPresenter.EXTRA_SIGN_IN_SCOPE,
                        SignInPresenter.SIGN_IN_SCOPE_DRIVE)).create();
        MobileSignInFragment fragment = attach(controller,
                (context, callback) -> callback.onResult(tokenResult("google-access-token")),
                (accessToken, expiresAtMs, onSuccess, onError) -> onSuccess.run());

        assertTrue(fragment.isDriveSignInForTest());
        assertTrue(controller.get().isFinishing());
    }

    @Test
    public void accountLoadFailureShowsAccountMessage() {
        ActivityController<TestActivity> controller =
                Robolectric.buildActivity(TestActivity.class).create();
        attach(controller,
                (context, callback) -> callback.onResult(tokenResult("google-access-token")),
                (accessToken, expiresAtMs, onSuccess, onError) -> onError.accept(
                        new IllegalStateException(
                                com.youtubeneo.youtubeapi.service.internal.YouTubeAccountManager
                                        .ACCOUNTS_LOAD_FAILED)));

        assertEquals(controller.get().getString(R.string.mobile_signin_error_account),
                text(controller.get(), R.id.signin_error_body));
        assertFalse(controller.get().isFinishing());
    }
}
