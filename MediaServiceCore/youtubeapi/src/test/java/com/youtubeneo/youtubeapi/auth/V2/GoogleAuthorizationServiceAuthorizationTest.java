package com.youtubeneo.youtubeapi.auth.V2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.common.api.Status;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class GoogleAuthorizationServiceAuthorizationTest {

    private static AuthorizationResult resultWithScopes(String... scopes) {
        List<String> granted = scopes == null ? null : Arrays.asList(scopes);
        return new AuthorizationResult(null, "access-token", null, granted, null, null);
    }

    @Test
    public void youtubeRequestUsesOnlyYoutubeScopeAndNoOfflineAccess() {
        AuthorizationRequest request =
                GoogleAuthorizationService.buildRequest(GoogleAuthorizationService.SCOPE_YOUTUBE);

        assertEquals(Collections.singletonList(new Scope(GoogleAuthorizationService.SCOPE_YOUTUBE)),
                request.getRequestedScopes());
        assertNull(request.getServerClientId());
        assertFalse(request.isOfflineAccessRequested());
    }

    @Test
    public void driveRequestUsesOnlyDriveFileScopeAndNoOfflineAccess() {
        AuthorizationRequest request =
                GoogleAuthorizationService.buildRequest(GoogleAuthorizationService.SCOPE_DRIVE_FILE);

        assertEquals(Collections.singletonList(new Scope(GoogleAuthorizationService.SCOPE_DRIVE_FILE)),
                request.getRequestedScopes());
        assertNull(request.getServerClientId());
        assertFalse(request.isOfflineAccessRequested());
    }

    @Test
    public void requiredScopeMustBeGranted() {
        AuthorizationResult youtube =
                resultWithScopes(GoogleAuthorizationService.SCOPE_YOUTUBE);
        AuthorizationResult drive =
                resultWithScopes(GoogleAuthorizationService.SCOPE_DRIVE_FILE);

        assertTrue(GoogleAuthorizationService.hasRequiredScope(
                youtube, GoogleAuthorizationService.SCOPE_YOUTUBE));
        assertFalse(GoogleAuthorizationService.hasRequiredScope(
                youtube, GoogleAuthorizationService.SCOPE_DRIVE_FILE));
        assertFalse(GoogleAuthorizationService.hasRequiredScope(
                drive, GoogleAuthorizationService.SCOPE_YOUTUBE));
    }

    @Test
    public void missingGrantedScopesAreRejected() {
        assertFalse(GoogleAuthorizationService.hasRequiredScope(
                null, GoogleAuthorizationService.SCOPE_YOUTUBE));
        assertFalse(GoogleAuthorizationService.hasRequiredScope(
                resultWithScopes(), GoogleAuthorizationService.SCOPE_YOUTUBE));
    }

    @Test
    public void cancellationStatusesAreClassifiedAsCancelled() {
        assertEquals(GoogleAuthorizationService.ErrorKind.CANCELLED,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(CommonStatusCodes.CANCELED))));
        assertEquals(GoogleAuthorizationService.ErrorKind.CANCELLED,
                GoogleAuthorizationService.classify(new ApiException(new Status(12501))));
    }

    @Test
    public void developerErrorIsClassifiedAsConfigurationError() {
        assertEquals(GoogleAuthorizationService.ErrorKind.DEVELOPER_ERROR,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(CommonStatusCodes.DEVELOPER_ERROR))));
    }

    @Test
    public void signInFailedStatusIsClassifiedAsConfigurationError() {
        assertEquals(GoogleAuthorizationService.ErrorKind.DEVELOPER_ERROR,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(12500))));
    }

    @Test
    public void unregisteredOnApiConsoleIsClassifiedAsConfigurationError() {
        assertEquals(GoogleAuthorizationService.ErrorKind.DEVELOPER_ERROR,
                GoogleAuthorizationService.classify(new ApiException(
                        new Status(8, "8: [8] Unknown error [status=UNREGISTERED_ON_API_CONSOLE]."))));
        assertEquals(GoogleAuthorizationService.ErrorKind.DEVELOPER_ERROR,
                GoogleAuthorizationService.classify(new ApiException(
                        new Status(CommonStatusCodes.INTERNAL_ERROR,
                                "UNREGISTERED_ON_API_CONSOLE"))));
    }

    @Test
    public void reauthCancellationIsClassifiedAsConfigurationError() {
        assertEquals(GoogleAuthorizationService.ErrorKind.DEVELOPER_ERROR,
                GoogleAuthorizationService.classify(new ApiException(
                        new Status(CommonStatusCodes.CANCELED, "Account reauth failed."))));
    }

    @Test
    public void userCancellationMessageStaysCancelled() {
        assertEquals(GoogleAuthorizationService.ErrorKind.CANCELLED,
                GoogleAuthorizationService.classify(new ApiException(
                        new Status(CommonStatusCodes.CANCELED, "Cancelled by user."))));
    }

    @Test
    public void signInRequiredIsNotClassifiedAsCancellation() {
        assertEquals(GoogleAuthorizationService.ErrorKind.SIGN_IN_REQUIRED,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(CommonStatusCodes.SIGN_IN_REQUIRED))));
    }

    @Test
    public void playServicesAvailabilityErrorsAreClassified() {
        assertEquals(GoogleAuthorizationService.ErrorKind.PLAY_SERVICES,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(ConnectionResult.SERVICE_MISSING))));
        assertEquals(GoogleAuthorizationService.ErrorKind.PLAY_SERVICES,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(
                                ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED))));
        assertEquals(GoogleAuthorizationService.ErrorKind.PLAY_SERVICES,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(ConnectionResult.SERVICE_DISABLED))));
        assertEquals(GoogleAuthorizationService.ErrorKind.PLAY_SERVICES,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(ConnectionResult.SERVICE_INVALID))));
    }

    @Test
    public void networkErrorsAreClassified() {
        assertEquals(GoogleAuthorizationService.ErrorKind.NETWORK,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(CommonStatusCodes.NETWORK_ERROR))));
        assertEquals(GoogleAuthorizationService.ErrorKind.NETWORK,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(CommonStatusCodes.TIMEOUT))));
        assertEquals(GoogleAuthorizationService.ErrorKind.NETWORK,
                GoogleAuthorizationService.classify(new IOException("offline")));
    }

    @Test
    public void bearerTokenExtractionRequiresBearerScheme() {
        assertEquals("token-1", GoogleAuthorizationService.extractBearerToken("Bearer token-1"));
        assertEquals("token-2", GoogleAuthorizationService.extractBearerToken("  bearer token-2  "));
        assertNull(GoogleAuthorizationService.extractBearerToken("Basic token-3"));
        assertNull(GoogleAuthorizationService.extractBearerToken("Bearer   "));
        assertNull(GoogleAuthorizationService.extractBearerToken(null));
    }

    @Test
    public void internalErrorIsClassifiedAsOther() {
        assertEquals(GoogleAuthorizationService.ErrorKind.OTHER,
                GoogleAuthorizationService.classify(
                        new ApiException(new Status(CommonStatusCodes.INTERNAL_ERROR))));
        assertEquals(GoogleAuthorizationService.ErrorKind.OTHER,
                GoogleAuthorizationService.classify(null));
    }
}
