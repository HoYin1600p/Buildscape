package com.kingodogo.buildscape.particle;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FireflyTrackerTest {
    @AfterEach
    void cleanup() {
        FireflyTracker.clear();
    }

    @Test
    void clearRemovesTrackedEntries() {
        Object level = new Object();
        for (int i = 0; i < FireflyTracker.MAX_IN_RANGE; i++) {
            FireflyTracker.register(new Object(), level, 0.0, 0.0, 0.0);
        }
        assertFalse(FireflyTracker.canSpawn(level, 0.0, 0.0, 0.0));

        FireflyTracker.clear();
        assertTrue(FireflyTracker.canSpawn(level, 0.0, 0.0, 0.0));
    }
}
