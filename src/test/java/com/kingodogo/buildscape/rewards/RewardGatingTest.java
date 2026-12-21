package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager.PlayerUnlockState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Reward gating rules: outage allowance, explicit refusals, connected players, DEV access and client reports. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class RewardGatingTest {

    private static final String NORMAL = "decor_test_1";
    private static final String DEV = "decor_test_3";

    private static UUID coreDev() {
        return RewardRegistry.CORE_DEV_UUIDS.iterator().next();
    }

    /** A signed server-cache record from an earlier session: not verified by the API in this session. */
    private static PlayerUnlockState diskRecord(Set<String> unlocks, Set<String> devUnlocks, boolean isDev) {
        return new PlayerUnlockState(unlocks, devUnlocks, isDev, 5L);
    }

    @Test
    void connectedPlayerIsAllowedNormalRewardsDuringAnOutage() {
        // No API answer yet (empty) or only an old disk record: a real connected player is not blocked.
        assertTrue(PlayerUnlockManager.allowsNormalReward(PlayerUnlockState.EMPTY, NORMAL, false, () -> true));
        assertTrue(PlayerUnlockManager.allowsNormalReward(diskRecord(Set.of(), Set.of(), false), NORMAL, false,
                () -> true));
        PlayerUnlockState reported = PlayerUnlockState.fromClientReport(List.of(), 2L);
        assertTrue(PlayerUnlockManager.allowsNormalReward(reported, NORMAL, false, () -> true));
    }

    @Test
    void explicitRefusalGatesNormalRewards() {
        PlayerUnlockState refused = PlayerUnlockManager.applyRefusal(PlayerUnlockState.EMPTY, false);
        assertTrue(refused.isApiVerified());
        assertTrue(refused.isRefused());
        assertFalse(PlayerUnlockManager.allowsNormalReward(refused, NORMAL, false, () -> true));

        // A verified API answer without the unlock gates too; with it, the reward is allowed.
        PlayerUnlockState answered = PlayerUnlockState.fromApi(Set.of("decor_test_2"), Set.of(), false, 7L);
        assertFalse(PlayerUnlockManager.allowsNormalReward(answered, NORMAL, false, () -> true));
        assertTrue(PlayerUnlockManager.allowsNormalReward(answered, "decor_test_2", false, () -> true));
    }

    @Test
    void fakeOfflineAndUnconnectedPlayersStayGatedWhetherTheApiIsUpOrDown() {
        PlayerUnlockState outage = diskRecord(Set.of(), Set.of(), false);
        PlayerUnlockState up = PlayerUnlockState.fromApi(Set.of(), Set.of(), false, 7L);
        for (PlayerUnlockState state : List.of(PlayerUnlockState.EMPTY, outage, up)) {
            assertFalse(PlayerUnlockManager.allowsNormalReward(state, NORMAL, false, () -> false));
        }
        // They still get rewards they really unlocked.
        PlayerUnlockState unlocked = diskRecord(Set.of(NORMAL), Set.of(), false);
        assertTrue(PlayerUnlockManager.allowsNormalReward(unlocked, NORMAL, false, () -> false));

        Object player = new Object();
        Object fakeWithSameUuid = new Object();
        assertTrue(PlayerUnlockManager.isConnectedDecision(player, player, true));
        // A fake player is not the object the player list holds, even with the same UUID.
        assertFalse(PlayerUnlockManager.isConnectedDecision(fakeWithSameUuid, player, true));
        // Offline: nobody listed for the UUID.
        assertFalse(PlayerUnlockManager.isConnectedDecision(player, null, true));
        // Listed but no server state tracked.
        assertFalse(PlayerUnlockManager.isConnectedDecision(player, player, false));
        assertFalse(PlayerUnlockManager.isConnectedDecision(null, null, true));
    }

    @Test
    void clientSideNeverUsesTheOutageAllowance() {
        assertFalse(PlayerUnlockManager.allowsNormalReward(PlayerUnlockState.EMPTY, NORMAL, true, () -> true));
        PlayerUnlockState shown = PlayerUnlockState.fromClientReport(List.of(NORMAL), 2L);
        assertTrue(PlayerUnlockManager.allowsNormalReward(shown, NORMAL, true, () -> false));
    }

    @Test
    void devAccessComesFromApiStateOrTheCoreDevFallbackOnly() {
        UUID someone = UUID.randomUUID();
        PlayerUnlockState devFromApi = PlayerUnlockState.fromApi(Set.of(), Set.of(DEV), true, 7L);
        assertTrue(devFromApi.hasDevUnlock(DEV, someone));
        PlayerUnlockState notDev = PlayerUnlockState.fromApi(Set.of(), Set.of(DEV), false, 7L);
        assertFalse(notDev.hasDevUnlock(DEV, someone));

        // Core-dev fallback: no record at all, or a client report.
        assertTrue(PlayerUnlockState.EMPTY.hasDevUnlock(DEV, coreDev()));
        assertTrue(PlayerUnlockState.EMPTY.usesCoreDevFallback());
        assertTrue(PlayerUnlockState.fromClientReport(List.of(), 2L).hasDevUnlock(DEV, coreDev()));
        // A verified API answer replaces the fallback.
        PlayerUnlockState coreDevAnswered = PlayerUnlockState.fromApi(Set.of(), Set.of(), false, 7L);
        assertFalse(coreDevAnswered.usesCoreDevFallback());
        assertFalse(coreDevAnswered.hasDevUnlock(DEV, coreDev()));
    }

    @Test
    void clientReportedDevUnlocksAreNeverAccepted() {
        PlayerUnlockState reported = PlayerUnlockState.fromClientReport(List.of(DEV, "all", "*"), 2L);
        assertFalse(reported.isDev());
        assertTrue(reported.getDevUnlocks().isEmpty());
        assertFalse(reported.hasDevUnlock(DEV, UUID.randomUUID()));
        assertFalse(reported.hasDevUnlock(null, UUID.randomUUID()));
    }

    @Test
    void devUnlocksDoNotSatisfyNormalRewardsAfterARefusal() {
        // Before the refusal DEV access covers normal rewards, wildcards included.
        PlayerUnlockState dev = diskRecord(Set.of(), Set.of("all", NORMAL), true);
        assertTrue(dev.hasUnlock(NORMAL));
        assertTrue(dev.hasUnlock("decor_test_2"));

        PlayerUnlockState refused = PlayerUnlockManager.applyRefusal(dev, false);
        assertTrue(refused.getUnlocks().isEmpty());
        assertFalse(refused.hasUnlock(NORMAL), "a named DEV unlock must not satisfy a normal reward");
        assertFalse(refused.hasUnlock("decor_test_2"), "a DEV wildcard must not satisfy a normal reward");
        assertFalse(PlayerUnlockManager.allowsNormalReward(refused, NORMAL, false, () -> true));
        // DEV-only rewards keep using the DEV unlocks exactly as before.
        assertTrue(refused.hasDevUnlock(DEV, UUID.randomUUID()));
    }

    @Test
    void refusalKeepsTheCoreDevFallbackOnlyWhereItAlreadyApplied() {
        PlayerUnlockState fromEmpty = PlayerUnlockManager.applyRefusal(PlayerUnlockState.EMPTY, true);
        assertTrue(fromEmpty.hasDevUnlock(DEV, coreDev()));
        assertFalse(fromEmpty.isClientReported());

        PlayerUnlockState fromDisk = PlayerUnlockManager.applyRefusal(diskRecord(Set.of(), Set.of(), false), true);
        assertFalse(fromDisk.hasDevUnlock(DEV, coreDev()));
    }

    @Test
    void verifiedStateIsNeverOverwrittenByARefusalOrAReport() {
        PlayerUnlockState verified = PlayerUnlockState.fromApi(Set.of(NORMAL), Set.of(), false, 7L);
        assertSame(verified, PlayerUnlockManager.applyRefusal(verified, false));
        assertSame(verified, PlayerUnlockManager.applyRefusal(verified, true));

        PlayerUnlockState report = PlayerUnlockState.fromClientReport(List.of("decor_test_2"), 9L);
        assertSame(verified, PlayerUnlockManager.mergeClientReport(verified, report));
        assertFalse(PlayerUnlockManager.lacksServerRecord(verified));

        PlayerUnlockState refused = PlayerUnlockManager.applyRefusal(PlayerUnlockState.EMPTY, true);
        assertSame(refused, PlayerUnlockManager.mergeClientReport(refused, report));
        assertFalse(PlayerUnlockManager.lacksServerRecord(refused));
    }

    @Test
    void clientReportIsAcceptedOnlyWithoutServerCacheOrVerifiedState() {
        PlayerUnlockState report = PlayerUnlockState.fromClientReport(List.of(NORMAL), 9L);
        assertSame(report, PlayerUnlockManager.mergeClientReport(null, report));
        assertSame(report, PlayerUnlockManager.mergeClientReport(PlayerUnlockState.EMPTY, report));

        // A signed server-cache record is kept, even when it holds no unlocks.
        PlayerUnlockState disk = diskRecord(Set.of(), Set.of(), false);
        assertSame(disk, PlayerUnlockManager.mergeClientReport(disk, report));
    }
}
