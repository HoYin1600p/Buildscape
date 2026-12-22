package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.config.ConfigSetting;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import com.kingodogo.buildscape.util.RateLimiter;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class EditGuard {
    private static final long MIN_EDIT_INTERVAL_MS = 100L;
    private static final java.util.Map<java.util.UUID, Long> LAST_EDIT_TIME_MS =
            new java.util.concurrent.ConcurrentHashMap<>();

    private EditGuard() {}

    /**
     * Each accepted pillar or config edit saves to disk and broadcasts to every player, so one player gets a burst
     * of 30 edits and then 6 per second (a bulk reset or removal arrives as a handful of batch packets).
     */
    private static final RateLimiter<UUID> EDIT_RATE = new RateLimiter<>(30, 170L);

    public static boolean withinEditRate(ServerPlayer player) {
        if (player == null) return false;
        long now = System.currentTimeMillis();
        Long previous = LAST_EDIT_TIME_MS.put(player.getUUID(), now);
        return previous == null || now - previous >= MIN_EDIT_INTERVAL_MS;
    }

    public static boolean requirePillarEdit(ServerPlayer player) {
        return require(player, ConfigSetting.PILLAR_EDIT) && withinEditRate(player);
    }

    /** Consumes one edit permit; false (after an action-bar notice) when the player is editing too fast. */
    public static boolean withinEditRate(ServerPlayer player) {
        if (player == null || EDIT_RATE.tryAcquire(player.getUUID())) return true;
        Services.PLATFORM.sendActionBarMessage(player,
                ComponentHelper.literal("BuildScape: Too many edits at once, slow down.").withStyle(ChatFormatting.RED));
        return false;
    }

    public static boolean require(ServerPlayer player, ConfigSetting setting) {
        PillarParticleConfig config = PillarParticleConfig.getServerConfig();
        if (PillarParticleConfig.canPlayerEdit(player, config.edit_permission_mode, setting.scope)) return true;
        Services.PLATFORM.sendActionBarMessage(player,
                ComponentHelper.literal("BuildScape: This setting is locked by the server edit policy.").withStyle(ChatFormatting.RED));
        try {
            PacketFactory.sendToPlayer(player, new EditRefusedPacket(setting));
            PacketFactory.sendToPlayer(player, new SyncConfigPacket(config, player));
            if (setting == ConfigSetting.PILLAR_EDIT) {
                PillarIdManager manager = PillarIdManager.get();
                if (manager.hasLoaded()) SyncPillarIdsPacket.sendToPlayer(player, manager.getAllPillarDataForSync());
            } else if (setting == ConfigSetting.WORLD_RULES) {
                PacketFactory.sendToPlayer(player, com.kingodogo.buildscape.world.ModGameRules.snapshot(Services.PLATFORM.getEntityLevel(player)));
            }
        } catch (RuntimeException exception) {
            BuildscapeCommon.LOGGER.warn("Unable to resync after a refused edit", exception);
        }
        return false;
    }
}
