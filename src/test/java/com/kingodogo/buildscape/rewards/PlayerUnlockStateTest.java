package com.kingodogo.buildscape.rewards;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerUnlockStateTest {

    @Test
    void emptyStateDeniesUnlocksAndDevAccess() {
        PlayerUnlockManager.PlayerUnlockState state = PlayerUnlockManager.PlayerUnlockState.EMPTY;
        assertFalse(state.hasUnlock("decor_test_1"));
        assertFalse(state.hasAllUnlockTag());
        assertFalse(state.hasDevUnlock("decor_test_3", UUID.randomUUID()));
    }

    @Test
    void unlockLookupIsCaseInsensitive() {
        PlayerUnlockManager.PlayerUnlockState state = new PlayerUnlockManager.PlayerUnlockState(
                Set.of("Decor_Test_1"), Set.of(), false, 1L);
        assertTrue(state.hasUnlock("decor_test_1"));
        assertTrue(state.hasUnlock("DECOR_TEST_1"));
        assertFalse(state.hasUnlock("decor_test_2"));
    }

    @Test
    void wildcardAllTagGrantsAllUnlocksAndDevUnlocks() {
        PlayerUnlockManager.PlayerUnlockState allDev = new PlayerUnlockManager.PlayerUnlockState(
                Set.of(), Set.of("ALL"), true, 1L);
        assertTrue(allDev.hasAllUnlockTag());
        assertTrue(allDev.hasUnlock("any_future_reward"));
        assertTrue(allDev.hasDevUnlock("any_dev_reward", UUID.randomUUID()));

        PlayerUnlockManager.PlayerUnlockState starDev = new PlayerUnlockManager.PlayerUnlockState(
                Set.of(), Set.of("*"), true, 1L);
        assertTrue(starDev.hasAllUnlockTag());
        assertTrue(starDev.hasUnlock("decor_test_2"));
    }
}
