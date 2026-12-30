package com.youtubeneo.app.common.app.models.playback.controllers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FormatErrorRecoveryPolicyTest {
    @Test
    public void sameFailureWindowIsBoundedThenStops() {
        FormatErrorRecoveryPolicy p = new FormatErrorRecoveryPolicy();
        assertTrue(p.allowFix("videoA", 1_000));
        assertTrue(p.allowFix("videoA", 2_000));
        assertEquals(FormatErrorRecoveryPolicy.MAX_FIXES, p.getFixCount());
        assertFalse("third failure in the same window must stop recovery", p.allowFix("videoA", 3_000));
        assertFalse(p.allowFix("videoA", 3_500));
    }

    @Test
    public void newWindowStartsFreshBudget() {
        FormatErrorRecoveryPolicy p = new FormatErrorRecoveryPolicy();
        assertTrue(p.allowFix("videoA", 0));
        assertTrue(p.allowFix("videoA", 1_000));
        assertFalse(p.allowFix("videoA", 2_000));
        long afterWindow = FormatErrorRecoveryPolicy.WINDOW_MS + 1;
        assertTrue("after the window recovery may try again", p.allowFix("videoA", afterWindow));
        assertEquals(1, p.getFixCount());
    }

    @Test
    public void differentVideoDoesNotInheritExhaustedBudget() {
        FormatErrorRecoveryPolicy p = new FormatErrorRecoveryPolicy();
        assertTrue(p.allowFix("videoA", 0));
        assertTrue(p.allowFix("videoA", 100));
        assertFalse(p.allowFix("videoA", 200));
        assertTrue(p.allowFix("videoB", 300));
        assertEquals(1, p.getFixCount());
        assertTrue(p.allowFix("videoB", 400));
        assertFalse(p.allowFix("videoB", 500));
    }

    @Test
    public void successfulLoadResetsBudgetForThatVideoOnly() {
        FormatErrorRecoveryPolicy p = new FormatErrorRecoveryPolicy();
        assertTrue(p.allowFix("videoA", 0));
        assertTrue(p.allowFix("videoA", 100));
        assertFalse(p.allowFix("videoA", 200));
        p.onFormatInfoLoaded("videoB");
        assertFalse("other video success must not reset videoA budget", p.allowFix("videoA", 300));
        p.onFormatInfoLoaded("videoA");
        assertEquals(0, p.getFixCount());
        assertTrue(p.allowFix("videoA", 400));
        assertTrue(p.allowFix("videoA", 500));
        assertFalse(p.allowFix("videoA", 600));
    }

    @Test
    public void nullVideoIdIsStillBounded() {
        FormatErrorRecoveryPolicy p = new FormatErrorRecoveryPolicy();
        assertTrue(p.allowFix(null, 0));
        assertTrue(p.allowFix(null, 100));
        assertFalse(p.allowFix(null, 200));
    }
}
