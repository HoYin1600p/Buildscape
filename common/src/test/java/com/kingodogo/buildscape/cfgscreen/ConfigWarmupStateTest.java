package com.kingodogo.buildscape.cfgscreen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigWarmupStateTest {
    @Test
    void onlyOneWarmupCanBeScheduledUntilItFinishes() {
        ConfigScreenDataManager.ConfigWarmupState state = new ConfigScreenDataManager.ConfigWarmupState();

        assertTrue(state.tryBegin());
        assertFalse(state.tryBegin());

        state.finish(false);
        assertTrue(state.tryBegin());
    }

    @Test
    void successfulWarmupPermanentlyClosesTheState() {
        ConfigScreenDataManager.ConfigWarmupState state = new ConfigScreenDataManager.ConfigWarmupState();

        assertTrue(state.tryBegin());
        state.finish(true);

        assertTrue(state.isComplete());
        assertFalse(state.tryBegin());
    }
}
