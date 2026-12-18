package com.kingodogo.buildscape.rewards;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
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

        // Dev in Claimed Only mode (empty devUnlocks, updatedAt > 0) only unlocks claimed items.
        PlayerUnlockManager.PlayerUnlockState claimedOnlyDev = new PlayerUnlockManager.PlayerUnlockState(
                Set.of("decor_test_1"), Set.of(), true, 1L);
        assertFalse(claimedOnlyDev.hasAllUnlockTag());
        assertTrue(claimedOnlyDev.hasUnlock("decor_test_1"));
        assertFalse(claimedOnlyDev.hasDevUnlock("decor_test_3", UUID.randomUUID()));

        PlayerUnlockManager.PlayerUnlockState claimedDevItem = new PlayerUnlockManager.PlayerUnlockState(
                Set.of("decor_test_3"), Set.of(), true, 1L);
        assertTrue(claimedDevItem.hasDevUnlock("decor_test_3", UUID.randomUUID()));
    }

    @Test
    void clientReportedStateNeverGrantsDevAccess() {
        PlayerUnlockManager.PlayerUnlockState reported = PlayerUnlockManager.PlayerUnlockState.fromClientReport(
                List.of("Decor_Test_1", "decor_test_3", "all", "*"), 1L);
        assertTrue(reported.isClientReported());
        assertFalse(reported.isDev());
        assertTrue(reported.getDevUnlocks().isEmpty());
        assertTrue(reported.hasUnlock("decor_test_1"));
        // Even a reported dev key or wildcard is not DEV access for non-core-devs.
        assertFalse(reported.hasDevUnlock("decor_test_3", UUID.randomUUID()));
        assertFalse(reported.hasDevUnlock(null, UUID.randomUUID()));
        // Core devs keep offline DEV fallback when only a client report is available.
        UUID coreDevUuid = RewardRegistry.CORE_DEV_UUIDS.iterator().next();
        assertTrue(reported.hasDevUnlock("decor_test_3", coreDevUuid));
        // Wildcards are dropped, so only rewards the player actually claimed carry over.
        assertFalse(reported.hasUnlock("decor_test_2"));
    }

    @Test
    void serverRecordTakesPriorityOverClientReport() {
        PlayerUnlockManager.PlayerUnlockState reported = PlayerUnlockManager.PlayerUnlockState.fromClientReport(
                List.of("decor_test_1"), 2L);
        // No record (remembered miss or nothing loaded): the report is used.
        assertSame(reported, PlayerUnlockManager.mergeClientReport(null, reported));
        assertSame(reported, PlayerUnlockManager.mergeClientReport(PlayerUnlockManager.PlayerUnlockState.EMPTY, reported));
        // An API or server-cache record wins, even when it holds no unlocks.
        PlayerUnlockManager.PlayerUnlockState verifiedEmpty = new PlayerUnlockManager.PlayerUnlockState(
                Set.of(), Set.of(), false, 1L);
        assertSame(verifiedEmpty, PlayerUnlockManager.mergeClientReport(verifiedEmpty, reported));
        assertFalse(verifiedEmpty.isClientReported());
        // A newer client report replaces an older one.
        PlayerUnlockManager.PlayerUnlockState older = PlayerUnlockManager.PlayerUnlockState.fromClientReport(
                List.of("decor_test_2"), 1L);
        assertSame(reported, PlayerUnlockManager.mergeClientReport(older, reported));
    }
}
