package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.platform.IPlatformAdapter;
import com.kingodogo.buildscape.world.ModGameRules;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateGameRulePacketTest {

    @Test
    void roundTripsBooleanRulePackets() {
        for (boolean value : new boolean[]{true, false}) {
            UpdateGameRulePacket outgoing = new UpdateGameRulePacket("fastLeafDecay", value);
            assertEquals(UpdateGameRulePacket.ID, outgoing.getId());
            assertEquals(PacketDirection.CLIENT_TO_SERVER, outgoing.getDirection());

            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            try {
                outgoing.write(buf);
                UpdateGameRulePacket incoming = UpdateGameRulePacket.decode(buf);
                assertEquals("fastLeafDecay", incoming.getRuleName());
                assertEquals(value, incoming.getValue());
                assertEquals(0, buf.readableBytes());
            } finally {
                buf.release();
            }
        }
    }

    @Test
    @Tag("needs-vanilla-minecraft")
    void applyBooleanRuleUpdatesRuleBeforeBroadcastingSnapshot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Object prevFastLeafDecay = ModGameRules.FAST_LEAF_DECAY;
        Object prevDisableEnderman = ModGameRules.DISABLE_ENDERMAN_GRIEFING;
        Object fastLeafDecayKey = new Object();
        Object disableEndermanKey = new Object();
        ModGameRules.FAST_LEAF_DECAY = fastLeafDecayKey;
        ModGameRules.DISABLE_ENDERMAN_GRIEFING = disableEndermanKey;
        try {
            AtomicBoolean currentFastLeafDecay = new AtomicBoolean(false);
            List<String> events = new ArrayList<>();
            List<CommonPacket> sent = new ArrayList<>();

            IPlatformAdapter platform = (IPlatformAdapter) Proxy.newProxyInstance(
                    UpdateGameRulePacketTest.class.getClassLoader(),
                    new Class<?>[]{IPlatformAdapter.class},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        if ("updateGameRule".equals(name)) {
                            assertEquals("fastLeafDecay", args[1]);
                            assertEquals(Boolean.TRUE, args[2]);
                            currentFastLeafDecay.set((Boolean) args[2]);
                            events.add("update");
                            return null;
                        }
                        if ("getEntityLevel".equals(name)) {
                            return null;
                        }
                        if ("getGameRuleBoolean".equals(name)) {
                            Level level = (Level) args[0];
                            Object ruleKey = args[1];
                            boolean fallback = (Boolean) args[2];
                            if (level == null && ruleKey == fastLeafDecayKey) {
                                return currentFastLeafDecay.get();
                            }
                            return fallback;
                        }
                        if (method.getReturnType() == boolean.class) {
                            return false;
                        }
                        if (method.getReturnType() == int.class) {
                            return 0;
                        }
                        return null;
                    });

            UpdateGameRulePacket.applyBooleanRuleAndSync(
                    null,
                    "fastLeafDecay",
                    true,
                    platform,
                    packet -> {
                        events.add("broadcast");
                        sent.add(packet);
                    });

            assertEquals(List.of("update", "broadcast"), events);
            assertEquals(1, sent.size());
            SyncGameRulesPacket synced = assertInstanceOf(SyncGameRulesPacket.class, sent.get(0));
            assertTrue(synced.fastLeafDecay);
            assertFalse(synced.disableEndermanGriefing);
        } finally {
            ModGameRules.FAST_LEAF_DECAY = prevFastLeafDecay;
            ModGameRules.DISABLE_ENDERMAN_GRIEFING = prevDisableEnderman;
        }
    }
}
