package com.kingodogo.buildscape.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {

    @Test
    void burstIsAllowedThenBlockedUntilARefill() {
        RateLimiter<String> limiter = new RateLimiter<>(3, 1_000L);
        assertTrue(limiter.tryAcquire("a", 0));
        assertTrue(limiter.tryAcquire("a", 0));
        assertTrue(limiter.tryAcquire("a", 0));
        assertFalse(limiter.tryAcquire("a", 0));
        assertFalse(limiter.tryAcquire("a", 999));
        assertTrue(limiter.tryAcquire("a", 1_000));
        assertFalse(limiter.tryAcquire("a", 1_001));
    }

    @Test
    void keysAreIndependent() {
        RateLimiter<String> limiter = new RateLimiter<>(1, 10_000L);
        assertTrue(limiter.tryAcquire("a", 0));
        assertFalse(limiter.tryAcquire("a", 1));
        assertTrue(limiter.tryAcquire("b", 1));
    }

    @Test
    void refillIsCappedAtTheBurst() {
        RateLimiter<String> limiter = new RateLimiter<>(2, 100L);
        assertTrue(limiter.tryAcquire("a", 0));
        assertTrue(limiter.tryAcquire("a", 0));
        // A long idle spell restores only the burst, not a backlog.
        assertTrue(limiter.tryAcquire("a", 1_000_000));
        assertTrue(limiter.tryAcquire("a", 1_000_000));
        assertFalse(limiter.tryAcquire("a", 1_000_000));
    }

    @Test
    void forgetAndClockGoingBackwardsAreHandled() {
        RateLimiter<String> limiter = new RateLimiter<>(1, 1_000L);
        assertTrue(limiter.tryAcquire("a", 5_000));
        assertFalse(limiter.tryAcquire("a", 4_000), "an earlier timestamp must not refill");
        limiter.forget("a");
        assertTrue(limiter.tryAcquire("a", 4_000));
        assertFalse(limiter.tryAcquire(null, 0));
    }

    @Test
    void invalidConfigurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RateLimiter<String>(0, 100L));
        assertThrows(IllegalArgumentException.class, () -> new RateLimiter<String>(1, 0L));
    }
}
