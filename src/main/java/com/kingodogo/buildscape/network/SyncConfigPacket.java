package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.nio.charset.StandardCharsets;

public class SyncConfigPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "sync_config_v2");
    public int baseRevision;
    public boolean itemsReadOnly;
    public boolean propertiesReadOnly;
    public Set<com.kingodogo.buildscape.config.ConfigSetting> uploadSettings =
            com.kingodogo.buildscape.config.ConfigSetting.uploadable();

    public double particle_speed;
    public double particle_spread;
    public int particle_lifetime;
    public int particle_density;
    public boolean use_pattern;
    public String pattern;
    public double pattern_speed;
    public double pattern_spread;
    public double pattern_intensity;
    public List<String> particle_color;
    public int max_particle_color;
    public Set<String> items;
    public PillarParticleConfig.EditPermissionMode edit_permission_mode;
    public int permission_level = -1;

    public SyncConfigPacket() {}

    public SyncConfigPacket(PillarParticleConfig config) {
        this(config, null);
    }

    public SyncConfigPacket(PillarParticleConfig config, Player player) {
        this.baseRevision = config.revision;
        this.itemsReadOnly = !config.canEditItems();
        this.propertiesReadOnly = !config.canEditProperties();
        this.particle_speed = NetworkPacketLimits.clamp(config.particle_speed,
                NetworkPacketLimits.MIN_PARTICLE_RATE, NetworkPacketLimits.MAX_PARTICLE_SPEED);
        this.particle_spread = NetworkPacketLimits.clamp(config.particle_spread,
                NetworkPacketLimits.MIN_PARTICLE_RATE, NetworkPacketLimits.MAX_PARTICLE_SPREAD);
        this.particle_lifetime = clamp(config.particle_lifetime, 1, NetworkPacketLimits.MAX_PARTICLE_LIFETIME);
        this.particle_density = clamp(config.particle_density, 0, NetworkPacketLimits.MAX_PARTICLE_DENSITY);
        this.use_pattern = config.use_pattern;
        this.pattern = config.pattern != null
                && config.pattern.getBytes(StandardCharsets.UTF_8).length <= NetworkPacketLimits.MAX_PATTERN_LENGTH
                ? config.pattern : "ring";
        this.pattern_speed = NetworkPacketLimits.clamp(config.pattern_speed,
                NetworkPacketLimits.MIN_PARTICLE_RATE, NetworkPacketLimits.MAX_PARTICLE_SPEED);
        this.pattern_spread = NetworkPacketLimits.clamp(config.pattern_spread,
                NetworkPacketLimits.MIN_PARTICLE_RATE, NetworkPacketLimits.MAX_PARTICLE_SPREAD);
        this.pattern_intensity = NetworkPacketLimits.clamp(config.pattern_intensity,
                NetworkPacketLimits.MIN_PARTICLE_RATE, NetworkPacketLimits.MAX_PARTICLE_INTENSITY);
        // write() rejects oversized lists and strings, and this packet goes out on every join.
        this.particle_color = new ArrayList<>();
        if (config.particle_color != null) {
            for (String color : config.particle_color) {
                if (this.particle_color.size() >= NetworkPacketLimits.MAX_DYE_COLORS) break;
                if (fitsResourceId(color)) this.particle_color.add(color);
            }
        }
        this.max_particle_color = clamp(config.max_particle_color, 0, NetworkPacketLimits.MAX_DYE_COLORS);
        this.items = new HashSet<>();
        if (config.items != null) {
            for (String item : config.items) {
                if (this.items.size() >= NetworkPacketLimits.MAX_CONFIG_ITEMS) break;
                if (fitsResourceId(item)) this.items.add(item);
            }
        }
        this.edit_permission_mode = config.edit_permission_mode != null
                ? config.edit_permission_mode : PillarParticleConfig.EditPermissionMode.STRICT;
        if (player != null) {
            this.permission_level = Services.PLATFORM.hasPermission(player, PillarParticleConfig.CONFIG_PERMISSION_LEVEL)
                    ? PillarParticleConfig.CONFIG_PERMISSION_LEVEL
                    : Services.PLATFORM.hasPermission(player, 2) ? 2 : 0;
        }
    }

    public SyncConfigPacket(FriendlyByteBuf buf) {
        this.particle_speed = NetworkPacketLimits.readBoundedDouble(buf, NetworkPacketLimits.MIN_PARTICLE_RATE,
                NetworkPacketLimits.MAX_PARTICLE_SPEED, "particle speed");
        this.particle_spread = NetworkPacketLimits.readBoundedDouble(buf, NetworkPacketLimits.MIN_PARTICLE_RATE,
                NetworkPacketLimits.MAX_PARTICLE_SPREAD, "particle spread");
        this.particle_lifetime = NetworkPacketLimits.readBoundedInt(buf, 1,
                NetworkPacketLimits.MAX_PARTICLE_LIFETIME, "particle lifetime");
        this.particle_density = NetworkPacketLimits.readBoundedInt(buf, 0,
                NetworkPacketLimits.MAX_PARTICLE_DENSITY, "particle density");
        this.use_pattern = buf.readBoolean();
        this.pattern = NetworkPacketLimits.readUtf(buf, NetworkPacketLimits.MAX_PATTERN_LENGTH, "pattern");
        this.pattern_speed = NetworkPacketLimits.readBoundedDouble(buf, NetworkPacketLimits.MIN_PARTICLE_RATE,
                NetworkPacketLimits.MAX_PARTICLE_SPEED, "pattern speed");
        this.pattern_spread = NetworkPacketLimits.readBoundedDouble(buf, NetworkPacketLimits.MIN_PARTICLE_RATE,
                NetworkPacketLimits.MAX_PARTICLE_SPREAD, "pattern spread");
        this.pattern_intensity = NetworkPacketLimits.readBoundedDouble(buf, NetworkPacketLimits.MIN_PARTICLE_RATE,
                NetworkPacketLimits.MAX_PARTICLE_INTENSITY, "pattern intensity");

        int colorCount = NetworkPacketLimits.readCount(buf, NetworkPacketLimits.MAX_DYE_COLORS, "particle color");
        this.particle_color = new ArrayList<>();
        for (int i = 0; i < colorCount; i++) {
            this.particle_color.add(NetworkPacketLimits.readUtf(buf, NetworkPacketLimits.MAX_RESOURCE_ID_LENGTH, "particle color"));
        }
        this.max_particle_color = NetworkPacketLimits.readBoundedInt(buf, 0, NetworkPacketLimits.MAX_DYE_COLORS, "maximum particle colors");

        int itemCount = NetworkPacketLimits.readCount(buf, NetworkPacketLimits.MAX_CONFIG_ITEMS, "configured item");
        this.items = new HashSet<>();
        for (int i = 0; i < itemCount; i++) {
            this.items.add(NetworkPacketLimits.readUtf(buf, NetworkPacketLimits.MAX_RESOURCE_ID_LENGTH, "configured item"));
        }
        this.edit_permission_mode = PillarParticleConfig.parseEditPermissionMode(
                NetworkPacketLimits.readUtf(buf, 16, "edit permission mode"));
        this.permission_level = NetworkPacketLimits.readBoundedInt(buf, -1,
                PillarParticleConfig.CONFIG_PERMISSION_LEVEL, "permission level");
        this.itemsReadOnly = buf.readBoolean();
        this.propertiesReadOnly = buf.readBoolean();
        this.baseRevision = NetworkPacketLimits.readBoundedInt(buf, 0, Integer.MAX_VALUE, "config revision");
    }

    public static SyncConfigPacket decode(FriendlyByteBuf buf) {
        return new SyncConfigPacket(buf);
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
        buf.writeDouble(particle_speed);
        buf.writeDouble(particle_spread);
        buf.writeInt(particle_lifetime);
        buf.writeInt(particle_density);
        buf.writeBoolean(use_pattern);
        NetworkPacketLimits.writeUtf(buf, pattern != null ? pattern : "ring",
                NetworkPacketLimits.MAX_PATTERN_LENGTH, "pattern");
        buf.writeDouble(pattern_speed);
        buf.writeDouble(pattern_spread);
        buf.writeDouble(pattern_intensity);

        NetworkPacketLimits.checkCount(particle_color != null ? particle_color.size() : 0,
                NetworkPacketLimits.MAX_DYE_COLORS, "particle color");
        buf.writeInt(particle_color != null ? particle_color.size() : 0);
        if (particle_color != null) {
            for (String color : particle_color) {
                NetworkPacketLimits.writeUtf(buf, color,
                        NetworkPacketLimits.MAX_RESOURCE_ID_LENGTH, "particle color");
            }
        }
        buf.writeInt(max_particle_color);

        NetworkPacketLimits.checkCount(items != null ? items.size() : 0,
                NetworkPacketLimits.MAX_CONFIG_ITEMS, "configured item");
        buf.writeInt(items != null ? items.size() : 0);
        if (items != null) {
            for (String item : items) {
                NetworkPacketLimits.writeUtf(buf, item,
                        NetworkPacketLimits.MAX_RESOURCE_ID_LENGTH, "configured item");
            }
        }
        NetworkPacketLimits.writeUtf(buf,
                edit_permission_mode != null ? edit_permission_mode.name() : PillarParticleConfig.EditPermissionMode.STRICT.name(),
                16, "edit permission mode");
        buf.writeInt(permission_level);
        buf.writeBoolean(itemsReadOnly);
        buf.writeBoolean(propertiesReadOnly);
        buf.writeInt(baseRevision);
    }

    @Override
    public void handle(Player player) {
        PillarParticleConfig cfg = new PillarParticleConfig();
        if (cfg != null) {
            cfg.particle_speed = this.particle_speed;
            cfg.particle_spread = this.particle_spread;
            cfg.particle_lifetime = this.particle_lifetime;
            cfg.particle_density = this.particle_density;
            cfg.use_pattern = this.use_pattern;
            cfg.pattern = this.pattern;
            cfg.pattern_speed = this.pattern_speed;
            cfg.pattern_spread = this.pattern_spread;
            cfg.pattern_intensity = this.pattern_intensity;
            cfg.max_particle_color = this.max_particle_color;
            if (this.particle_color != null) {
                cfg.particle_color = new ArrayList<>(this.particle_color);
            }
            if (this.items != null) {
                cfg.items = PillarParticleConfig.newItemSet(this.items);
            }
            cfg.edit_permission_mode = this.edit_permission_mode != null
                    ? this.edit_permission_mode : PillarParticleConfig.EditPermissionMode.STRICT;
            cfg.revision = this.baseRevision;
            cfg.setServerProtection(itemsReadOnly, propertiesReadOnly);
            cfg.establishBaseline();
            if (this.permission_level >= 0) {
                PillarParticleConfig.setClientPermissionLevel(this.permission_level);
            }
            PillarParticleConfig.setServerConfig(cfg);
        }
    }

    private static boolean fitsResourceId(String value) {
        return value != null
                && value.getBytes(StandardCharsets.UTF_8).length <= NetworkPacketLimits.MAX_RESOURCE_ID_LENGTH;
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
