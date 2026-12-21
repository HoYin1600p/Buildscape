package com.kingodogo.buildscape.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FestiveGlintAnvilLogicTest {

    @Test
    void computesRemainingLeftStackCountAcrossEdgeCases() {
        assertEquals(0, FestiveGlintAnvilLogic.computeRemainingLeftCount(1, 1));
        assertEquals(0, FestiveGlintAnvilLogic.computeRemainingLeftCount(16, 16));
        assertEquals(10, FestiveGlintAnvilLogic.computeRemainingLeftCount(16, 6));
        assertEquals(8, FestiveGlintAnvilLogic.computeRemainingLeftCount(8, 0));
        assertEquals(0, FestiveGlintAnvilLogic.computeRemainingLeftCount(4, 10));
        assertEquals(0, FestiveGlintAnvilLogic.computeRemainingLeftCount(0, 1));
        assertEquals(0, FestiveGlintAnvilLogic.computeRemainingLeftCount(-3, 1));
        assertEquals(5, FestiveGlintAnvilLogic.computeRemainingLeftCount(5, -2));
    }

    @Test
    void outputsSingleItemPerAnvilTakeAndLeavesRemainingStack() {
        assertEquals(1, FestiveGlintAnvilLogic.computeOutputCount(1));
        assertEquals(1, FestiveGlintAnvilLogic.computeOutputCount(16));
        assertEquals(1, FestiveGlintAnvilLogic.computeOutputCount(64));
        assertEquals(0, FestiveGlintAnvilLogic.computeOutputCount(0));
        assertEquals(0, FestiveGlintAnvilLogic.computeOutputCount(-1));
        assertEquals(15, FestiveGlintAnvilLogic.computeRemainingLeftCount(16, FestiveGlintAnvilLogic.computeOutputCount(16)));
        // Shift-click calls onTake after quickMoveStack shrinks the passed stack to 0.
        // Passing 0 leaves the full stack; passing computeOutputCount(left) consumes 1 per take.
        assertEquals(1, FestiveGlintAnvilLogic.computeRemainingLeftCount(1, 0));
        assertEquals(0, FestiveGlintAnvilLogic.computeRemainingLeftCount(1, FestiveGlintAnvilLogic.computeOutputCount(1)));
        assertEquals(63, FestiveGlintAnvilLogic.computeRemainingLeftCount(64, FestiveGlintAnvilLogic.computeOutputCount(64)));
    }
}
