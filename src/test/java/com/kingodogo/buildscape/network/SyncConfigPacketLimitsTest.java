package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.config.PillarParticleConfig;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class SyncConfigPacketLimitsTest {

    @Test
    void oversizedItemsAndBadColorsAreCutBeforeEncoding() {
        PillarParticleConfig config = new PillarParticleConfig();
        List<String> items = new ArrayList<>();
        for (int i = 0; i <= NetworkPacketLimits.MAX_CONFIG_ITEMS; i++) items.add("minecraft:i" + i);
        config.items = PillarParticleConfig.newItemSet(items);
        config.particle_color = new ArrayList<>();
        config.particle_color.add(null);
        config.particle_color.add("#".repeat(NetworkPacketLimits.MAX_RESOURCE_ID_LENGTH + 1));
        for (int i = 0; i < NetworkPacketLimits.MAX_DYE_COLORS + 4; i++) config.particle_color.add("#FFFFFF");

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new SyncConfigPacket(config).write(buf);
            SyncConfigPacket decoded = SyncConfigPacket.decode(buf);

            assertEquals(NetworkPacketLimits.MAX_CONFIG_ITEMS, decoded.items.size());
            assertEquals(NetworkPacketLimits.MAX_DYE_COLORS, decoded.particle_color.size());
        } finally {
            buf.release();
        }
    }
}
