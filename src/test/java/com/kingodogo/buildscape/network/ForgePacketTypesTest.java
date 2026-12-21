package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.util.CommonId;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Forge builds its channel from ModPackets.packetTypes(), the same table registerAll() registers from. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class ForgePacketTypesTest {

    @Test
    void everyPacketTypeCarriesItsOwnIdAndTheHandshakePacketsAreListed() throws Exception {
        Map<CommonId, Class<? extends CommonPacket>> types = ModPackets.packetTypes();
        assertTrue(types.size() >= 27, "packet table looks truncated: " + types.size());
        assertTrue(types.containsKey(ProtocolHelloPacket.ID));
        assertTrue(types.containsKey(ProtocolReplyPacket.ID));
        for (Map.Entry<CommonId, Class<? extends CommonPacket>> entry : types.entrySet()) {
            Field id = entry.getValue().getField("ID");
            assertEquals(entry.getKey(), id.get(null), entry.getValue().getSimpleName());
        }
    }
}
