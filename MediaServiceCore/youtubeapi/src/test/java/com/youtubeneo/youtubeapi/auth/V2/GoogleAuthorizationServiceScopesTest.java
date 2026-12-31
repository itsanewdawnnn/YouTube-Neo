package com.youtubeneo.youtubeapi.auth.V2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class GoogleAuthorizationServiceScopesTest {
    @Test
    public void youtubeScopeUsesCurrentOfficialScope() {
        assertEquals("https://www.googleapis.com/auth/youtube",
                GoogleAuthorizationService.SCOPE_YOUTUBE);
    }

    @Test
    public void youtubeScopeDoesNotUseRetiredPaidContentScope() {
        assertFalse(GoogleAuthorizationService.SCOPE_YOUTUBE.contains("youtube-paid-content"));
    }

    @Test
    public void driveBackupUsesDriveFileScope() {
        assertEquals("https://www.googleapis.com/auth/drive.file",
                GoogleAuthorizationService.SCOPE_DRIVE_FILE);
    }
}
