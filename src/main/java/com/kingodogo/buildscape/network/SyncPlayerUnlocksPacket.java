package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Syncs the owning player's claimed DGA Code unlocks and DEV-only status from server to client.
 * {@code fromApi} marks state the server just fetched from the API. The client only displays it: its account cache is
 * written from its own rewards-API answers ({@link com.kingodogo.buildscape.rewards.RewardClaimService}), never from
 * server-sent state, so a modified server cannot wipe or plant cached unlocks.
 * {@code requestReport} asks the client to report its cached unlocks because the server cannot reach the API.
 */
public final class SyncPlayerUnlocksPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "sync_player_unlocks");
    private static final int MAX_ENTRIES = 256;

    private final Set<String> unlocks;
    private final Set<String> devUnlocks;
    private final boolean isDev;
    private final boolean fromApi;
    private final boolean requestReport;

    public SyncPlayerUnlocksPacket(Collection<String> unlocks, Collection<String> devUnlocks, boolean isDev,
                                   boolean fromApi, boolean requestReport) {
        this.unlocks = unlocks == null ? Set.of() : new LinkedHashSet<>(unlocks);
        this.devUnlocks = devUnlocks == null ? Set.of() : new LinkedHashSet<>(devUnlocks);
        this.isDev = isDev;
        this.fromApi = fromApi;
        this.requestReport = requestReport;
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
        boolean fromApi = buf.readBoolean();
        boolean requestReport = buf.readBoolean();
        return new SyncPlayerUnlocksPacket(unlocks, devUnlocks, isDev, fromApi, requestReport);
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
        buf.writeInt(Math.min(unlocks.size(), MAX_ENTRIES));
        int count = 0;
        for (String id : unlocks) {
            if (count++ >= MAX_ENTRIES) break;
            buf.writeUtf(id, 128);
        }

        buf.writeInt(Math.min(devUnlocks.size(), MAX_ENTRIES));
        count = 0;
        for (String id : devUnlocks) {
            if (count++ >= MAX_ENTRIES) break;
            buf.writeUtf(id, 128);
        }

        buf.writeBoolean(isDev);
        buf.writeBoolean(fromApi);
        buf.writeBoolean(requestReport);
    }

    @Override
    public void handle(Player player) {
        // The state belongs to the UUID this server knows the player by; the client cache is keyed by account UUID.
        UUID owner = player != null ? player.getUUID()
                : PlayerUnlockManager.parseUuid(Services.PLATFORM.getCurrentUserUuid());
        // The packet carries no stateVersion and adding one would change the protocol. The fetch that produced the
        // state records it instead: in singleplayer the integrated server's fetch, otherwise this client's launch
        // fetch (RewardClaimService.refreshClientCacheOnce).
        PlayerUnlockManager.updateClientState(unlocks, devUnlocks, isDev, fromApi);
        if (requestReport) {
            Set<String> cached = PlayerUnlockManager.getClientCachedUnlocks(owner);
            if (!cached.isEmpty()) {
                PacketFactory.sendToServer(new ReportClientUnlocksPacket(cached));
            }
        }
    }
}
