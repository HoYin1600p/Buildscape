package com.kingodogo.buildscape.rewards;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** A dedicated server must store the API-verified state even though the client user lookup cannot run there. */
class RewardServerClientUserGuardTest {

    private static boolean throwingClassLookup() {
        throw new NoClassDefFoundError("net/minecraft/client/Minecraft");
    }

    @Test
    void dedicatedServerNeverCallsTheClientUserLookup() {
        AtomicInteger calls = new AtomicInteger();
        String account = PlayerUnlockManager.currentUserUuidOrNull(
                () -> false,
                () -> { calls.incrementAndGet(); return throwingClassLookup(); },
                () -> { calls.incrementAndGet(); throw new NoClassDefFoundError("net/minecraft/client/Minecraft"); });
        assertNull(account);
        assertEquals(0, calls.get());
    }

    @Test
    void unavailableClientLookupIsNotFatal() {
        assertNull(PlayerUnlockManager.currentUserUuidOrNull(
                () -> true, RewardServerClientUserGuardTest::throwingClassLookup, () -> "x"));
    }

    @Test
    void serverStoresVerifiedStateWhenClientUserLookupThrows() {
        UUID player = UUID.randomUUID();
        PlayerUnlockManager.PlayerUnlockState verified = PlayerUnlockManager.PlayerUnlockState.fromApi(Set.of("some_reward"), Set.of(), false, 1L);

        // The pre-store step of the fetch success path, with every client lookup failing as on a dedicated server.
        assertDoesNotThrow(() -> PlayerUnlockManager.noteRemoteStateVersionForLocalUser(
                player, "v1", RewardServerClientUserGuardTest::throwingClassLookup,
                RewardServerClientUserGuardTest::throwingClassLookup,
                () -> { throw new NoClassDefFoundError("net/minecraft/client/Minecraft"); }));
        PlayerUnlockManager.storeVerifiedServerState(player, verified);

        assertSame(verified, PlayerUnlockManager.getServerState(player));
        PlayerUnlockManager.onServerPlayerLeave(player);
    }
}
