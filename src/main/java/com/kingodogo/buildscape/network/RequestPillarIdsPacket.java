package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class RequestPillarIdsPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "request_pillar_ids");

    private static final String LAST_REQUEST_TIME = "BuildScapePillarSyncRequestTime";
    private static final long REQUEST_COOLDOWN_MS = 3000L;
    // Kept apart so an automatic sync never swallows a Reload click that follows it.
    private static final String LAST_FORCE_REQUEST_TIME = "BuildScapePillarForceSyncRequestTime";
    private static final long FORCE_REQUEST_COOLDOWN_MS = 500L;
    // Weak keys: a reconnecting player is a new entity, so it is always sent the full list again.
    private static final Map<ServerPlayer, Long> LAST_SYNCED_REVISION = Collections.synchronizedMap(new WeakHashMap<>());

    /** Set by the manual Reload button: send the list even when its revision has not changed. */
    private final boolean force;

    public RequestPillarIdsPacket() {
        this(false);
    }

    public RequestPillarIdsPacket(boolean force) {
        this.force = force;
    }

    public RequestPillarIdsPacket(FriendlyByteBuf buf) {
        this.force = buf.isReadable() && buf.readBoolean();
    }

    public static RequestPillarIdsPacket decode(FriendlyByteBuf buf) {
        return new RequestPillarIdsPacket(buf);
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
        buf.writeBoolean(force);
    }

    @Override
    public void handle(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        long now = System.currentTimeMillis();
        CompoundTag persistentData = Services.PLATFORM.getEntityData(serverPlayer);
        String timeKey = force ? LAST_FORCE_REQUEST_TIME : LAST_REQUEST_TIME;
        long cooldown = force ? FORCE_REQUEST_COOLDOWN_MS : REQUEST_COOLDOWN_MS;
        long lastRequest = Services.PLATFORM.getTagLong(persistentData, timeKey, 0L);
        if (lastRequest > 0L && now - lastRequest < cooldown) {
            return;
        }
        persistentData.putLong(timeKey, now);

        MinecraftServer server = Services.PLATFORM.getServer(serverPlayer);
        if (server != null) {
            PillarIdManager.setCurrentServer(server);
        }

        PillarIdManager manager = PillarIdManager.get();
        if (!manager.hasLoaded() && !manager.isLoadInProgress()) {
            manager.load(server);
        }

        try {
            List<PillarIdManager.PillarData> current = manager.getAllPillarDataForSync();
            long revision = manager.getSyncRevision();
            Long synced = LAST_SYNCED_REVISION.get(serverPlayer);
            if (!force && synced != null && synced == revision) {
                return;
            }
            SyncPillarIdsPacket.sendToPlayer(serverPlayer, current);
            LAST_SYNCED_REVISION.put(serverPlayer, revision);
        } catch (RuntimeException e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to sync pillar IDs to requesting player", e);
        }
    }
}
