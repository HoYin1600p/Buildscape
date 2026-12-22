package com.kingodogo.buildscape.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MilestoneCounterBatchTest {
    @Test
    void firstBatchUsesFullAmountForBaseline() {
        assertEquals(0, MilestoneCounter.baseline(64, null, 64));
        assertTrue(MilestoneCounter.reached(64, MilestoneCounter.baseline(64, null, 64), 64));
    }

    @Test
    void subsequentBatchKeepsPreviousBaseline() {
        assertEquals(10, MilestoneCounter.baseline(25, 10, 5));
    }

    @Test
    void loweredCounterResetsBaselineUsingAmount() {
        assertEquals(3, MilestoneCounter.baseline(7, 20, 4));
    }
}
