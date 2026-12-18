package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Sent by the client, when the server asks, with the normal reward unlocks it cached for its account while the API
 * was reachable. The server uses them only while it cannot reach the API and has no record of its own; it never
 * takes DEV access from this packet.
 */
public final class ReportClientUnlocksPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "report_client_unlocks");
    private static final int MAX_ENTRIES = 256;

    private final Set<String> unlocks;

    public ReportClientUnlocksPacket(Collection<String> unlocks) {
        this.unlocks = unlocks == null ? Set.of() : new LinkedHashSet<>(unlocks);
    }

    public static ReportClientUnlocksPacket decode(FriendlyByteBuf buf) {
        int count = NetworkPacketLimits.readCount(buf, MAX_ENTRIES, "reported unlocks");
        Set<String> unlocks = new LinkedHashSet<>(count);
        for (int i = 0; i < count; i++) {
            unlocks.add(buf.readUtf(128));
        }
        return new ReportClientUnlocksPacket(unlocks);
    }

    @Override
    public CommonId getId() {
        return ID;
    }

    @Override
    public PacketDirection getDirection() {
        return PacketDirection.CLIENT_TO_SERVER;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeInt(Math.min(unlocks.size(), MAX_ENTRIES));
        int count = 0;
        for (String id : unlocks) {
            if (count++ >= MAX_ENTRIES) break;
            buf.writeUtf(id, 128);
        }
    }

    @Override
    public void handle(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PlayerUnlockManager.acceptClientReport(serverPlayer, unlocks);
        }
    }
}
