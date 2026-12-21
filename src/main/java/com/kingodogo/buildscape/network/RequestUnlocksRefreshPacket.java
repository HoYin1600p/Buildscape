package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.RateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Sent by the client after claiming a code or clicking Refresh so the server re-fetches /unlocks immediately.
 */
public final class RequestUnlocksRefreshPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "request_unlocks_refresh");
    private static final RateLimiter<UUID> PLAYER_LIMIT = new RateLimiter<>(2, 30_000L);
    private static final long DEFER_MS = 31_000L;
    private static final java.util.Set<UUID> DEFERRED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final RateLimiter<Boolean> SERVER_LIMIT = new RateLimiter<>(20, 3_000L);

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
        if (!allowRefresh(serverPlayer.getUUID(), System.currentTimeMillis())) {
            deferRefresh(serverPlayer);
            return;
        }
        PlayerUnlockManager.refreshServerPlayerAsync(serverPlayer, false);
    }

    /**
     * A refused refresh may be the one that follows a code claim, which is never sent again, so it is remembered and
     * run once when the player's limit has refilled (at most one deferred refresh per player at a time).
     */
    private static void deferRefresh(ServerPlayer player) {
        UUID uuid = player.getUUID();
        net.minecraft.server.MinecraftServer server = com.kingodogo.buildscape.platform.Services.PLATFORM.getServer(player);
        if (server == null || !DEFERRED.add(uuid)) return;
        java.util.concurrent.CompletableFuture.delayedExecutor(DEFER_MS, java.util.concurrent.TimeUnit.MILLISECONDS)
                .execute(() -> {
                    // Cleared here, not on the server thread, so a server that stopped meanwhile cannot leave it set.
                    DEFERRED.remove(uuid);
                    if (server.isRunning()) server.execute(() -> {
                    ServerPlayer live = server.getPlayerList().getPlayer(uuid);
                    if (live != null && allowRefresh(uuid, System.currentTimeMillis())) {
                        PlayerUnlockManager.refreshServerPlayerAsync(live, false);
                    }
                    });
                });
    }

    /** Forgets a leaving player's pending deferred refresh. */
    public static void onPlayerLeave(UUID player) {
        if (player != null) DEFERRED.remove(player);
    }

    /**
     * Every refresh is a /unlocks request from this server's single IP, so one player may not use the API more than
     * twice per half minute (a claim plus its follow-up), and the whole server stays inside a shared budget. Both
     * limits protect the API from 429s that would count as an outage for every player.
     */
    static boolean allowRefresh(UUID player, long nowMs) {
        if (!PLAYER_LIMIT.tryAcquire(player, nowMs)) return false;
        return SERVER_LIMIT.tryAcquire(Boolean.TRUE, nowMs);
    }
}
