package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Sent by the client after claiming a code or clicking Refresh so the server re-fetches /unlocks immediately.
 */
public final class RequestUnlocksRefreshPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "request_unlocks_refresh");
    private static final String LAST_REFRESH_TIME = "BuildScapeUnlocksRefreshTime";
    private static final long COOLDOWN_MS = 1000L;

    public RequestUnlocksRefreshPacket() {}

    public static RequestUnlocksRefreshPacket decode(FriendlyByteBuf buf) {
        return new RequestUnlocksRefreshPacket();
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
    public void write(FriendlyByteBuf buf) {}

    @Override
    public void handle(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        long now = System.currentTimeMillis();
        CompoundTag data = Services.PLATFORM.getEntityData(serverPlayer);
        long last = Services.PLATFORM.getTagLong(data, LAST_REFRESH_TIME, 0L);
        if (last > 0L && now - last < COOLDOWN_MS) {
            return;
        }
        data.putLong(LAST_REFRESH_TIME, now);
        PlayerUnlockManager.refreshServerPlayerAsync(serverPlayer, false);
    }
}
