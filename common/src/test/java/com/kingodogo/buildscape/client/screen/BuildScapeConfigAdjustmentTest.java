package com.kingodogo.buildscape.client.screen;

import com.kingodogo.buildscape.cfgscreen.ConfigScreenPersistence;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class BuildScapeConfigAdjustmentTest {
    @Test
    void controlClickUsesTenTimesTheFineStep() {
        assertEquals(0.21, ConfigScreenPersistence.adjustConfigValue(0.20, 1, 0.01, false, 0.01, 1.0, 2));
        assertEquals(0.30, ConfigScreenPersistence.adjustConfigValue(0.20, 1, 0.01, true, 0.01, 1.0, 2));
        assertEquals(0.011, ConfigScreenPersistence.adjustConfigValue(0.001, 1, 0.001, true, 0.001, 1.0, 3));
    }

    @Test
    void adjustmentRoundsDecrementsAndClampsAtBothBounds() {
        assertEquals(0.19, ConfigScreenPersistence.adjustConfigValue(0.20, -1, 0.01, false, 0.01, 1.0, 2));
        assertEquals(0.01, ConfigScreenPersistence.adjustConfigValue(0.01, -1, 0.01, true, 0.01, 1.0, 2));
        assertEquals(1.0, ConfigScreenPersistence.adjustConfigValue(0.99, 1, 0.01, true, 0.01, 1.0, 2));
    }
}
