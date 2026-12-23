package com.kingodogo.buildscape.cfgscreen;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.ParticleRange;
import com.kingodogo.buildscape.config.ConfigSetting;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.UpdateConfigPacket;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.isConfirmedAction;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.resolveClientPermissionLevel;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.SidePanelType;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.currentInstance;

/**
 * Config persistence, permission checks, range stepping, and particle reset helpers for {@link BuildScapeConfigScreen}.
 */
public final class ConfigScreenPersistence {

    private ConfigScreenPersistence() {}

    public static void onServerRefusal(ConfigSetting setting) {
        BuildScapeConfigScreen screen = currentInstance;
        if (screen == null) return;
        screen.uploadBatch.refuse(setting, PillarParticleConfig.get());
        screen.rebuildActiveItemsCache();
        screen.itemsListDirty = true;
        screen.tagsListDirty = true;
        screen.readOnlyDeniedAt = System.currentTimeMillis();
        screen.readOnlyDeniedX = screen.rawMouseX;
        screen.readOnlyDeniedY = screen.rawMouseY;
        screen.showFeedback("The server refused this configuration change.", 4000L);
    }

    public static boolean hasOpAccess() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return resolveClientPermissionLevel(PillarParticleConfig.getClientPermissionLevel(),
                Services.PLATFORM.hasPlayerPermissions(mc.player, 2),
                Services.PLATFORM.hasPlayerPermissions(mc.player, PillarParticleConfig.CONFIG_PERMISSION_LEVEL)) >= 2;
    }

    public static boolean hasConfigAccess() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && resolveClientPermissionLevel(PillarParticleConfig.getClientPermissionLevel(),
                Services.PLATFORM.hasPlayerPermissions(mc.player, 2),
                Services.PLATFORM.hasPlayerPermissions(mc.player, PillarParticleConfig.CONFIG_PERMISSION_LEVEL))
                >= PillarParticleConfig.CONFIG_PERMISSION_LEVEL;
    }

    public static boolean hasEditAccess(PillarParticleConfig.EditScope scope) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        PillarParticleConfig cfg = PillarParticleConfig.get();
        int permissionLevel = resolveClientPermissionLevel(PillarParticleConfig.getClientPermissionLevel(),
                Services.PLATFORM.hasPlayerPermissions(mc.player, 2),
                Services.PLATFORM.hasPlayerPermissions(mc.player, PillarParticleConfig.CONFIG_PERMISSION_LEVEL));
        return PillarParticleConfig.canEdit(cfg.edit_permission_mode, permissionLevel, scope);
    }

    public static void persistServerConfig(BuildScapeConfigScreen s, PillarParticleConfig config) {
        s.uploadBatch.edited(config, System.currentTimeMillis());
    }

    public static void flushConfigUpload(BuildScapeConfigScreen s) {
        if (!s.uploadBatch.hasPending()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) return;
        PillarParticleConfig config = PillarParticleConfig.get();
        for (ConfigSetting setting : new ArrayList<>(s.uploadBatch.pendingSettings())) {
            if (!hasEditAccess(setting.scope)
                    || (setting.itemsFile ? !config.canEditItems() : !config.canEditProperties())) {
                s.uploadBatch.revert(setting, config);
                s.readOnlyDeniedAt = System.currentTimeMillis();
                s.readOnlyDeniedX = s.rawMouseX;
                s.readOnlyDeniedY = s.rawMouseY;
                s.showFeedback("This setting is locked or its config file is read-only.", 4000L);
                s.rebuildActiveItemsCache();
                s.itemsListDirty = true;
                s.tagsListDirty = true;
            }
        }
        if (!s.uploadBatch.hasPending()) return;
        List<ConfigSetting> changed = new ArrayList<>(s.uploadBatch.pendingSettings());
        int sentPackets = 0;
        try {
            List<UpdateConfigPacket> packets = UpdateConfigPacket.split(config, new LinkedHashSet<>(changed));
            for (UpdateConfigPacket packet : packets) {
                PacketFactory.sendToServer(packet);
                sentPackets++;
            }
            // Only a batch that went out moves to in-flight; after a failed send the edits can still be reverted.
            s.uploadBatch.take();
            s.uploadBatch.measureFrom(config);
        } catch (RuntimeException exception) {
            BuildscapeCommon.LOGGER.warn("Unable to send the config update", exception);
            // Retrying an unsendable batch every tick would fail the same way, so drop it.
            for (ConfigSetting setting : changed) s.uploadBatch.revert(setting, config);
            s.showFeedback("Unable to send this configuration change.", 4000L);
            s.rebuildActiveItemsCache();
            s.itemsListDirty = true;
            s.tagsListDirty = true;
            if (sentPackets > 0) requestConfigResync(config);
        }
    }

    /** An upload with no setting groups changes nothing and is answered with the server's current config. */
    private static void requestConfigResync(PillarParticleConfig config) {
        try {
            for (UpdateConfigPacket packet : UpdateConfigPacket.split(config, Collections.emptySet())) {
                PacketFactory.sendToServer(packet);
            }
        } catch (RuntimeException exception) {
            BuildscapeCommon.LOGGER.warn("Unable to request a config resync", exception);
        }
    }

    public static boolean confirmDestructiveAction(BuildScapeConfigScreen s, String action) {
        long now = System.currentTimeMillis();
        if (isConfirmedAction(s.pendingDestructiveAction, action) && now <= s.pendingDestructiveActionUntil) {
            s.pendingDestructiveAction = null;
            s.pendingDestructiveActionUntil = 0L;
            return true;
        }
        s.pendingDestructiveAction = action;
        s.pendingDestructiveActionUntil = now + 4000L;
        return false;
    }

    public static boolean requireConfigModificationAccess(BuildScapeConfigScreen s) {
        String tabId = s.selectedTabIndex >= 0 && s.selectedTabIndex < s.navItems.size()
                ? s.navItems.get(s.selectedTabIndex).id : "";
        PillarParticleConfig.EditScope scope = "items".equals(tabId) || "pillars".equals(tabId)
                || s.sidePanelType == SidePanelType.PRESETS
                ? PillarParticleConfig.EditScope.LIMITED : PillarParticleConfig.EditScope.GENERAL;
        return requireConfigModificationAccess(s, scope);
    }

    public static boolean requireConfigModificationAccess(BuildScapeConfigScreen s, PillarParticleConfig.EditScope scope) {
        if (hasEditAccess(scope)) {
            return true;
        }
        s.readOnlyDeniedAt = System.currentTimeMillis();
        s.readOnlyDeniedX = s.rawMouseX;
        s.readOnlyDeniedY = s.rawMouseY;
        String message = scope == PillarParticleConfig.EditScope.POLICY
                ? "Permission level 4 is required to change the edit policy."
                : "This setting is locked by the server edit policy.";
        s.showFeedback(message, 4000L);
        return false;
    }

    public static boolean requireConfigFilesEditable(BuildScapeConfigScreen s, boolean items, boolean properties) {
        if (PillarParticleConfig.get().canApplyUpdate(items, properties)) return true;
        s.readOnlyDeniedAt = System.currentTimeMillis();
        s.readOnlyDeniedX = s.rawMouseX;
        s.readOnlyDeniedY = s.rawMouseY;
        s.showFeedback("The configuration file is unavailable or read-only.", 4000L);
        return false;
    }

    public static Double stepRangeValue(BuildScapeConfigScreen s, ParticleRange range, String scope, double value, int direction) {
        switch (s.rangeMigration.click(range, scope, value, System.currentTimeMillis())) {
            case WARN -> {
                s.readOnlyDeniedAt = System.currentTimeMillis();
                s.readOnlyDeniedX = s.rawMouseX;
                s.readOnlyDeniedY = s.rawMouseY;
                s.showFeedback(range.warning(value), ParticleRange.MIGRATION_WINDOW_MS);
                return null;
            }
            case COMMIT -> {
                s.readOnlyDeniedX = s.rawMouseX;
                s.readOnlyDeniedY = s.rawMouseY;
                s.showFeedback(range.migrated(value), 2000L);
                return range.nearestInRange(value);
            }
            default -> {
                return adjustConfigValue(value, direction, range.step,
                        range.decimals > 0 && Services.PLATFORM.hasControlDown(), range.min, range.max, range.decimals);
            }
        }
    }

    public static void offerRangeTooltip(BuildScapeConfigScreen s, ParticleRange range, double value,
                                         int x, int y, int width, int height, int mouseX, int mouseY) {
        if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height) {
            s.deferredTooltip = Collections.singletonList(ComponentHelper.literal(range.tooltip(value)));
            s.deferredTooltipX = s.rawMouseX + 12;
            s.deferredTooltipY = s.rawMouseY;
        }
    }

    public static double adjustConfigValue(double value, int direction, double fineStep, boolean accelerated,
                                           double minimum, double maximum, int decimalPlaces) {
        double step = fineStep * (accelerated ? 10.0D : 1.0D);
        double scale = Math.pow(10.0D, Math.max(0, decimalPlaces));
        double adjusted = Math.round((value + Integer.signum(direction) * step) * scale) / scale;
        return Math.max(minimum, Math.min(maximum, adjusted));
    }

    public static void resetParticleProperties(PillarParticleConfig config) {
        config.particle_speed = 0.02D;
        config.particle_spread = 0.1D;
        config.particle_lifetime = 20;
        config.particle_density = 2;
        config.use_pattern = true;
        config.pattern = "ring";
        config.pattern_speed = 0.05D;
        config.pattern_spread = 0.05D;
        config.pattern_intensity = 1.0D;
    }

    public static void resetParticleColors(PillarParticleConfig config) {
        config.particle_color.clear();
        config.particle_color.addAll(Arrays.asList(PillarParticleConfig.DEFAULT_COLORS));
        config.max_particle_color = 3;
    }
}
