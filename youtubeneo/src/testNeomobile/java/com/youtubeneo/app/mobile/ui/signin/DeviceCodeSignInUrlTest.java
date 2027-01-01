package com.youtubeneo.app.mobile.ui.signin;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DeviceCodeSignInUrlTest {
    @Test
    public void buildSignInUrl_prefillsUserCode() {
        assertEquals("https://www.google.com/device?user_code=ABC-DEF-GHI",
                DeviceCodeSignInSession.buildSignInUrl(
                        "https://www.google.com/device", "ABC-DEF-GHI"));
    }

    @Test
    public void buildSignInUrl_trimsCodeAndKeepsExistingQuery() {
        assertEquals("https://www.google.com/device?hl=id&user_code=ABC-DEF-GHI",
                DeviceCodeSignInSession.buildSignInUrl(
                        "https://www.google.com/device?hl=id", " ABC-DEF-GHI "));
    }

    @Test
    public void buildSignInUrl_fallsBackToGoogleDevicePage() {
        assertEquals("https://www.google.com/device",
                DeviceCodeSignInSession.buildSignInUrl(null, null));
        assertTrue(DeviceCodeSignInSession.buildSignInUrl("", "CODE")
                .startsWith("https://www.google.com/device?user_code=CODE"));
    }
}
