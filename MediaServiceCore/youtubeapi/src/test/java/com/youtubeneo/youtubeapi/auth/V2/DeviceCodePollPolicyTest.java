package com.youtubeneo.youtubeapi.auth.V2;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DeviceCodePollPolicyTest {
    @Test
    public void decide_returnsSuccessWhenRefreshTokenPresent() {
        assertEquals(DeviceCodePollPolicy.Decision.SUCCESS,
                DeviceCodePollPolicy.decide("refresh-token", null));
    }

    @Test
    public void decide_keepsPollingForPendingAndSlowDown() {
        assertEquals(DeviceCodePollPolicy.Decision.PENDING,
                DeviceCodePollPolicy.decide(null, "authorization_pending"));
        assertEquals(DeviceCodePollPolicy.Decision.PENDING,
                DeviceCodePollPolicy.decide(null, "slow_down"));
        assertEquals(DeviceCodePollPolicy.Decision.PENDING,
                DeviceCodePollPolicy.decide(null, null));
    }

    @Test
    public void decide_stopsOnDeniedAndExpired() {
        assertEquals(DeviceCodePollPolicy.Decision.DENIED,
                DeviceCodePollPolicy.decide(null, "access_denied"));
        assertEquals(DeviceCodePollPolicy.Decision.EXPIRED,
                DeviceCodePollPolicy.decide(null, "expired_token"));
        assertEquals(DeviceCodePollPolicy.Decision.FAILED,
                DeviceCodePollPolicy.decide(null, "invalid_client"));
    }

    @Test
    public void terminalError_mapsDeniedAndExpired() {
        assertEquals("access_denied", DeviceCodePollPolicy.terminalError(
                DeviceCodePollPolicy.Decision.DENIED, null));
        assertEquals("expired_token", DeviceCodePollPolicy.terminalError(
                DeviceCodePollPolicy.Decision.EXPIRED, null));
        assertEquals("invalid_client", DeviceCodePollPolicy.terminalError(
                DeviceCodePollPolicy.Decision.FAILED, "invalid_client"));
    }

    @Test
    public void intervalAndDeadline_areBounded() {
        assertEquals(5, DeviceCodePollPolicy.initialIntervalSeconds(0));
        assertEquals(7, DeviceCodePollPolicy.initialIntervalSeconds(7));
        assertEquals(10, DeviceCodePollPolicy.slowDownIntervalSeconds(5));

        long start = 1_000_000L;
        assertEquals(start + 1800_000L,
                DeviceCodePollPolicy.deadlineMs(start, 1800));
        assertEquals(start + 600_000L,
                DeviceCodePollPolicy.deadlineMs(start, 0));
        assertTrue(DeviceCodePollPolicy.deadlineMs(start, 7200)
                <= start + DeviceCodePollPolicy.MAX_POLL_SECONDS * 1000L);
    }
}
