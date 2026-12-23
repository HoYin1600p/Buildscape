package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.config.PillarIdManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class SyncPillarIdsBackendSwitchTest {

    @AfterEach
    void reset() {
        SyncPillarIdsPacket.clearClientState();
        PillarIdManager.resetClientCache();
    }

    @Test
    void aLowerSyncIdIsAcceptedOnlyAfterTheClientStateIsCleared() {
        reset();
        receive(5000L, "S-OLD");
        assertNotNull(PillarIdManager.getClient().getPillarData("S-OLD"));

        receive(1L, "S-NEW");
        assertNull(PillarIdManager.getClient().getPillarData("S-NEW"));

        reset();
        receive(1L, "S-NEW");
        assertNotNull(PillarIdManager.getClient().getPillarData("S-NEW"));
        assertNull(PillarIdManager.getClient().getPillarData("S-OLD"));
    }

    private static void receive(long syncId, String pillarId) {
        PillarIdManager.PillarData data = new PillarIdManager.PillarData();
        data.id = pillarId;
        data.dimension = "minecraft:overworld";
        new SyncPillarIdsPacket(syncId, 0, 1, List.of(data)).handle(null);
    }
}
