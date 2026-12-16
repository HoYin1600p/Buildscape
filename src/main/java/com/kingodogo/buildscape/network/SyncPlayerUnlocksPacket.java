package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Syncs the owning player's claimed DGA Code unlocks and DEV-only status from server to client.
 */
public final class SyncPlayerUnlocksPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "sync_player_unlocks");
    private static final int MAX_ENTRIES = 256;

    private final Set<String> unlocks;
    private final Set<String> devUnlocks;
    private final boolean isDev;

    public SyncPlayerUnlocksPacket(Collection<String> unlocks, Collection<String> devUnlocks, boolean isDev) {
        this.unlocks = unlocks == null ? Set.of() : new LinkedHashSet<>(unlocks);
        this.devUnlocks = devUnlocks == null ? Set.of() : new LinkedHashSet<>(devUnlocks);
        this.isDev = isDev;
    }

    public static SyncPlayerUnlocksPacket decode(FriendlyByteBuf buf) {
        int unlockCount = NetworkPacketLimits.readCount(buf, MAX_ENTRIES, "player unlocks");
        Set<String> unlocks = new LinkedHashSet<>(unlockCount);
        for (int i = 0; i < unlockCount; i++) {
            unlocks.add(buf.readUtf(128));
        }

        int devCount = NetworkPacketLimits.readCount(buf, MAX_ENTRIES, "player dev unlocks");
        Set<String> devUnlocks = new LinkedHashSet<>(devCount);
        for (int i = 0; i < devCount; i++) {
            devUnlocks.add(buf.readUtf(128));
        }

        boolean isDev = buf.readBoolean();
        return new SyncPlayerUnlocksPacket(unlocks, devUnlocks, isDev);
    }

    @Override
    public CommonId getId() {
        return ID;
    }

    @Override
    public PacketDirection getDirection() {
        return PacketDirection.SERVER_TO_CLIENT;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(Math.min(unlocks.size(), MAX_ENTRIES));
        int count = 0;
        for (String id : unlocks) {
            if (count++ >= MAX_ENTRIES) break;
            buf.writeUtf(id, 128);
        }

        buf.writeVarInt(Math.min(devUnlocks.size(), MAX_ENTRIES));
        count = 0;
        for (String id : devUnlocks) {
            if (count++ >= MAX_ENTRIES) break;
            buf.writeUtf(id, 128);
        }

        buf.writeBoolean(isDev);
    }

    @Override
    public void handle(Player player) {
        PlayerUnlockManager.updateClientState(unlocks, devUnlocks, isDev);
    }
}
