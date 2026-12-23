package com.kingodogo.buildscape.config;

import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientPermissionLevelTest {

    @Test
    void theHigherOfSyncedAndLiveLevelWins() {
        assertResolved(4, 0, true, true);
        assertResolved(2, 0, true, false);
        assertResolved(2, 2, false, false);
        assertResolved(4, 4, false, false);
        assertResolved(0, -1, false, false);
        assertResolved(2, -1, true, false);
    }

    private static void assertResolved(int expected, int synced, boolean levelTwo, boolean levelFour) {
        assertEquals(expected, PillarParticleConfig.resolveClientPermissionLevel(synced, levelTwo, levelFour));
        assertEquals(expected, ConfigScreenMath.resolveClientPermissionLevel(synced, levelTwo, levelFour));
    }
}
