package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.entity.ColoredItemFrameEntity;
import com.kingodogo.buildscape.particle.ModParticles;
import com.kingodogo.buildscape.particle.PillarSparkleParticle;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side particle emission and colour cycling for the frames {@link ItemFrameParticleHandler} tracks. */
final class ItemFrameParticleSpawner {

    private static final Map<Integer, Integer> COLOR_COUNTERS = new ConcurrentHashMap<>();

    private ItemFrameParticleSpawner() {}

    static void clearColorCounters() {
        COLOR_COUNTERS.clear();
    }

    static void clearColorCounter(int entityId) {
        COLOR_COUNTERS.remove(entityId);
    }

    /** One frame's particle settings: its registry overrides, otherwise the global config. */
    private record FrameSettings(boolean usePattern, double intensity, double speed, double spread, Integer maxColors) {
        static FrameSettings resolve(Level level, String frameId, PillarParticleConfig cfg) {
            PillarIdManager.PillarData data = PillarIdManager.get(level).getPillarData(frameId);
            boolean usePattern = data != null && data.use_pattern != null ? data.use_pattern : cfg.use_pattern;
            double intensity = data != null && data.pattern_intensity != null ? data.pattern_intensity : cfg.pattern_intensity;
            double speed = data != null && data.pattern_speed != null ? data.pattern_speed
                    : usePattern ? cfg.pattern_speed : cfg.particle_speed;
            double spread = data != null && data.pattern_spread != null ? data.pattern_spread
                    : usePattern ? cfg.pattern_spread : cfg.particle_spread;
            return new FrameSettings(usePattern, intensity, usePattern ? speed * intensity : speed, spread,
                    data != null ? data.max_particle_color : null);
        }
    }

    static void spawnItemFrameParticles(Level level, ItemFrame itemFrame, String pattern, PillarParticleConfig cfg, long time) {
        FrameSettings settings = FrameSettings.resolve(level, ItemFrameParticleHandler.getFrameId(itemFrame), cfg);
        Random rand = new Random();
        Direction facing = itemFrame.getDirection();
        Vec3 normal = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());

        double centerX = itemFrame.getX() + normal.x * 0.0625;
        double centerY = itemFrame.getY() + normal.y * 0.0625;
        double centerZ = itemFrame.getZ() + normal.z * 0.0625;

        int baseCount = cfg.particle_density;
        int count = com.kingodogo.buildscape.block.PillarBlockEntity.particleCount(
                baseCount, settings.usePattern, settings.intensity);
        double speed = settings.speed;
        double spread = settings.spread;
        // As on pillars, the pattern only shapes the particles when patterns are in use.
        String shape = settings.usePattern ? pattern : "ring";

        Vec3 upVec, rightVec;
        if (facing == Direction.UP) {
            upVec = new Vec3(0, 0, -1);
            rightVec = new Vec3(1, 0, 0);
        } else if (facing == Direction.DOWN) {
            upVec = new Vec3(0, 0, 1);
            rightVec = new Vec3(1, 0, 0);
        } else {
            upVec = new Vec3(0, 1, 0);
            rightVec = normal.cross(upVec).normalize();
        }

        for (int i = 0; i < count; i++) {
            double u, v, w, vu, vv, vw;

            switch (shape) {
                case "beam":
                    u = (rand.nextDouble() - 0.5) * spread * 0.3;
                    v = (rand.nextDouble() - 0.5) * spread * 0.3;
                    w = 0.0;
                    vu = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vv = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vw = speed * (0.8 + rand.nextDouble() * 0.4);
                    break;
                case "spiral":
                    double angle = (time * 0.1 + (i * 2.0 * Math.PI) / count) % (2.0 * Math.PI);
                    double radius = spread * 0.5;
                    u = Math.cos(angle) * radius;
                    v = Math.sin(angle) * radius;
                    w = 0.0;
                    vu = Math.cos(angle) * speed * 0.3;
                    vv = Math.sin(angle) * speed * 0.3;
                    vw = speed * 0.6;
                    break;
                case "fountain":
                    double fAngle = rand.nextDouble() * 2.0 * Math.PI;
                    double fRadius = rand.nextDouble() * spread;
                    u = Math.cos(fAngle) * fRadius;
                    v = Math.sin(fAngle) * fRadius;
                    w = rand.nextDouble() * spread * 0.5;
                    vu = Math.cos(fAngle) * speed * 0.5;
                    vv = Math.sin(fAngle) * speed * 0.5;
                    vw = speed * 0.3 - rand.nextDouble() * speed * 0.2;
                    break;
                case "pulse":
                    double pulsePhase = (time * 0.2) % (2.0 * Math.PI);
                    double pulseRadius = spread * (0.3 + Math.sin(pulsePhase) * 0.7);
                    double pAngle = rand.nextDouble() * 2.0 * Math.PI;
                    u = Math.cos(pAngle) * pulseRadius;
                    v = Math.sin(pAngle) * pulseRadius;
                    w = (rand.nextDouble() - 0.5) * spread * 0.5;
                    vu = Math.cos(pAngle) * speed * Math.sin(pulsePhase);
                    vv = Math.sin(pAngle) * speed * Math.sin(pulsePhase);
                    vw = speed * 0.2;
                    break;
                case "ring":
                    double rAngle = ((i * 2.0 * Math.PI) / count) + (time * 0.05);
                    double rRadius = spread * 0.8;
                    u = Math.cos(rAngle) * rRadius;
                    v = Math.sin(rAngle) * rRadius;
                    w = (rand.nextDouble() - 0.5) * spread * 0.3;
                    vu = Math.cos(rAngle + Math.PI / 2) * speed * 0.4;
                    vv = Math.sin(rAngle + Math.PI / 2) * speed * 0.4;
                    vw = speed * 0.3;
                    break;
                case "burst":
                    double bAngle = rand.nextDouble() * 2.0 * Math.PI;
                    double bElevation = (rand.nextDouble() - 0.5) * Math.PI * 0.7;
                    u = Math.cos(bAngle) * Math.cos(bElevation) * spread * 0.6;
                    v = Math.sin(bAngle) * Math.cos(bElevation) * spread * 0.6;
                    w = Math.sin(bElevation) * spread * 0.6;
                    vu = Math.cos(bAngle) * Math.cos(bElevation) * speed * 1.5;
                    vv = Math.sin(bAngle) * Math.cos(bElevation) * speed * 1.5;
                    vw = Math.sin(bElevation) * speed * 1.5;
                    break;
                case "snowflake":
                    u = (rand.nextDouble() - 0.5) * spread * 0.3;
                    v = (rand.nextDouble() - 0.5) * spread * 0.3;
                    w = 2.0;
                    vu = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vv = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vw = -speed * (0.8 + rand.nextDouble() * 0.4);
                    break;
                default:
                    u = (rand.nextDouble() - 0.5) * spread;
                    v = (rand.nextDouble() - 0.5) * spread;
                    w = rand.nextDouble() * spread;
                    vu = (rand.nextDouble() - 0.5) * speed;
                    vv = (rand.nextDouble() - 0.5) * speed;
                    vw = rand.nextDouble() * speed;
                    break;
            }

            double sx = rightVec.x * u + upVec.x * v + normal.x * w;
            double sy = rightVec.y * u + upVec.y * v + normal.y * w;
            double sz = rightVec.z * u + upVec.z * v + normal.z * w;

            double vx = rightVec.x * vu + upVec.x * vv + normal.x * vw;
            double vy = rightVec.y * vu + upVec.y * vv + normal.y * vw;
            double vz = rightVec.z * vu + upVec.z * vv + normal.z * vw;

            double particleX = centerX + sx;
            double particleY = centerY + sy;
            double particleZ = centerZ + sz;

            boolean isSnowflake = "snowflake".equals(pattern);
            SimpleParticleType particleType = isSnowflake
                    ? ModParticles.SNOWFLAKE_STILL.get()
                    : ModParticles.GLOW_LIME_SPARKLE.get();

            if (!isSnowflake) {
                String colorCode = getNextColor(itemFrame, cfg, settings.maxColors);
                PillarSparkleParticle.queueColor(particleX, particleY, particleZ, colorCode);
            }

            level.addParticle(particleType, particleX, particleY, particleZ, vx, vy, vz);
        }
    }

    static void spawnColoredItemFrameParticles(Level level, ColoredItemFrameEntity coloredFrame, String pattern, PillarParticleConfig cfg, long time) {
        FrameSettings settings = FrameSettings.resolve(level, ItemFrameParticleHandler.getFrameIdColored(coloredFrame), cfg);
        Random rand = new Random();
        Direction facing = coloredFrame.getFrameDirection();
        Vec3 normal = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());

        double centerX = coloredFrame.getX() + normal.x * 0.0625;
        double centerY = coloredFrame.getY() + normal.y * 0.0625;
        double centerZ = coloredFrame.getZ() + normal.z * 0.0625;

        int baseCount = cfg.particle_density;
        int count = com.kingodogo.buildscape.block.PillarBlockEntity.particleCount(
                baseCount, settings.usePattern, settings.intensity);
        double speed = settings.speed;
        double spread = settings.spread;
        // As on pillars, the pattern only shapes the particles when patterns are in use.
        String shape = settings.usePattern ? pattern : "ring";

        Vec3 upVec, rightVec;
        if (facing == Direction.UP) {
            upVec = new Vec3(0, 0, -1);
            rightVec = new Vec3(1, 0, 0);
        } else if (facing == Direction.DOWN) {
            upVec = new Vec3(0, 0, 1);
            rightVec = new Vec3(1, 0, 0);
        } else {
            upVec = new Vec3(0, 1, 0);
            rightVec = normal.cross(upVec).normalize();
        }

        for (int i = 0; i < count; i++) {
            double u, v, w, vu, vv, vw;

            switch (shape) {
                case "beam":
                    u = (rand.nextDouble() - 0.5) * spread * 0.3;
                    v = (rand.nextDouble() - 0.5) * spread * 0.3;
                    w = 0.0;
                    vu = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vv = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vw = speed * (0.8 + rand.nextDouble() * 0.4);
                    break;
                case "spiral":
                    double angle = (time * 0.1 + (i * 2.0 * Math.PI) / count) % (2.0 * Math.PI);
                    double radius = spread * 0.5;
                    u = Math.cos(angle) * radius;
                    v = Math.sin(angle) * radius;
                    w = 0.0;
                    vu = Math.cos(angle) * speed * 0.3;
                    vv = Math.sin(angle) * speed * 0.3;
                    vw = speed * 0.6;
                    break;
                case "fountain":
                    double fAngle = rand.nextDouble() * 2.0 * Math.PI;
                    double fRadius = rand.nextDouble() * spread;
                    u = Math.cos(fAngle) * fRadius;
                    v = Math.sin(fAngle) * fRadius;
                    w = rand.nextDouble() * spread * 0.5;
                    vu = Math.cos(fAngle) * speed * 0.5;
                    vv = Math.sin(fAngle) * speed * 0.5;
                    vw = speed * 0.3 - rand.nextDouble() * speed * 0.2;
                    break;
                case "pulse":
                    double pulsePhase = (time * 0.2) % (2.0 * Math.PI);
                    double pulseRadius = spread * (0.3 + Math.sin(pulsePhase) * 0.7);
                    double pAngle = rand.nextDouble() * 2.0 * Math.PI;
                    u = Math.cos(pAngle) * pulseRadius;
                    v = Math.sin(pAngle) * pulseRadius;
                    w = (rand.nextDouble() - 0.5) * spread * 0.5;
                    vu = Math.cos(pAngle) * speed * Math.sin(pulsePhase);
                    vv = Math.sin(pAngle) * speed * Math.sin(pulsePhase);
                    vw = speed * 0.2;
                    break;
                case "ring":
                    double rAngle = ((i * 2.0 * Math.PI) / count) + (time * 0.05);
                    double rRadius = spread * 0.8;
                    u = Math.cos(rAngle) * rRadius;
                    v = Math.sin(rAngle) * rRadius;
                    w = (rand.nextDouble() - 0.5) * spread * 0.3;
                    vu = Math.cos(rAngle + Math.PI / 2) * speed * 0.4;
                    vv = Math.sin(rAngle + Math.PI / 2) * speed * 0.4;
                    vw = speed * 0.3;
                    break;
                case "burst":
                    double bAngle = rand.nextDouble() * 2.0 * Math.PI;
                    double bElevation = (rand.nextDouble() - 0.5) * Math.PI * 0.5;
                    u = Math.cos(bAngle) * Math.cos(bElevation) * spread * 0.3;
                    v = Math.sin(bAngle) * Math.cos(bElevation) * spread * 0.3;
                    w = Math.sin(bElevation) * spread * 0.3;
                    vu = Math.cos(bAngle) * Math.cos(bElevation) * speed;
                    vv = Math.sin(bAngle) * Math.cos(bElevation) * speed;
                    vw = Math.sin(bElevation) * speed;
                    break;
                case "snowflake":
                    u = (rand.nextDouble() - 0.5) * spread * 0.3;
                    v = (rand.nextDouble() - 0.5) * spread * 0.3;
                    w = 2.0;
                    vu = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vv = (rand.nextDouble() - 0.5) * speed * 0.2;
                    vw = -speed * (0.8 + rand.nextDouble() * 0.4);
                    break;
                default:
                    u = (rand.nextDouble() - 0.5) * spread;
                    v = (rand.nextDouble() - 0.5) * spread;
                    w = rand.nextDouble() * spread;
                    vu = (rand.nextDouble() - 0.5) * speed;
                    vv = (rand.nextDouble() - 0.5) * speed;
                    vw = rand.nextDouble() * speed;
                    break;
            }

            double sx = rightVec.x * u + upVec.x * v + normal.x * w;
            double sy = rightVec.y * u + upVec.y * v + normal.y * w;
            double sz = rightVec.z * u + upVec.z * v + normal.z * w;

            double vx = rightVec.x * vu + upVec.x * vv + normal.x * vw;
            double vy = rightVec.y * vu + upVec.y * vv + normal.y * vw;
            double vz = rightVec.z * vu + upVec.z * vv + normal.z * vw;

            double particleX = centerX + sx;
            double particleY = centerY + sy;
            double particleZ = centerZ + sz;

            boolean isSnowflake = "snowflake".equals(pattern);
            SimpleParticleType particleType = isSnowflake
                    ? ModParticles.SNOWFLAKE_STILL.get()
                    : ModParticles.GLOW_LIME_SPARKLE.get();

            if (!isSnowflake) {
                String colorCode = getNextColorColored(coloredFrame, cfg, settings.maxColors);
                PillarSparkleParticle.queueColor(particleX, particleY, particleZ, colorCode);
            }

            level.addParticle(particleType, particleX, particleY, particleZ, vx, vy, vz);
        }
    }

    private static int limitedCount(int colorCount, Integer maxColors) {
        return maxColors == null ? colorCount : Math.max(1, Math.min(colorCount, maxColors));
    }

    private static String getNextColor(ItemFrame itemFrame, PillarParticleConfig cfg, Integer maxOverride) {
        int entityId = itemFrame.getId();
        List<String> customColors = ItemFrameParticleHandler.getParticleColors(itemFrame);

        if (customColors != null && !customColors.isEmpty()) {
            int counter = COLOR_COUNTERS.getOrDefault(entityId, 0);
            int colorIndex = counter % limitedCount(customColors.size(), maxOverride);
            COLOR_COUNTERS.put(entityId, counter + 1);

            String color = customColors.get(colorIndex);
            if (color != null && color.matches("^#[0-9A-Fa-f]{6}$")) {
                return color.toUpperCase(Locale.ROOT);
            }
        }

        if (cfg.particle_color == null || cfg.particle_color.isEmpty()) {
            return "#FFFFFF";
        }

        int limit = maxOverride != null ? maxOverride : cfg.max_particle_color;
        int maxColors = Math.max(1, Math.min(7, Math.min(limit, cfg.particle_color.size())));
        int counter = COLOR_COUNTERS.getOrDefault(entityId, 0);
        int colorIndex = counter % maxColors;
        COLOR_COUNTERS.put(entityId, counter + 1);

        if (colorIndex < 0 || colorIndex >= cfg.particle_color.size()) {
            colorIndex = 0;
        }

        String color = cfg.particle_color.get(colorIndex);
        if (color != null && color.matches("^#[0-9A-Fa-f]{6}$")) {
            return color.toUpperCase(Locale.ROOT);
        }
        return "#FFFFFF";
    }

    private static String getNextColorColored(ColoredItemFrameEntity frame, PillarParticleConfig cfg, Integer maxOverride) {
        int entityId = frame.getId();
        List<String> customColors = ItemFrameParticleHandler.getParticleColorsColored(frame);

        if (customColors != null && !customColors.isEmpty()) {
            int counter = COLOR_COUNTERS.getOrDefault(entityId, 0);
            int colorIndex = counter % limitedCount(customColors.size(), maxOverride);
            COLOR_COUNTERS.put(entityId, counter + 1);

            String color = customColors.get(colorIndex);
            if (color != null && color.matches("^#[0-9A-Fa-f]{6}$")) {
                return color.toUpperCase(Locale.ROOT);
            }
        }

        if (cfg.particle_color == null || cfg.particle_color.isEmpty()) {
            return "#E8FEFD";
        }

        int limit = maxOverride != null ? maxOverride : cfg.max_particle_color;
        int maxColors = Math.max(1, Math.min(7, Math.min(limit, cfg.particle_color.size())));
        int counter = COLOR_COUNTERS.getOrDefault(entityId, 0);
        int colorIndex = counter % maxColors;
        COLOR_COUNTERS.put(entityId, counter + 1);

        if (colorIndex < 0 || colorIndex >= cfg.particle_color.size()) {
            colorIndex = 0;
        }

        String color = cfg.particle_color.get(colorIndex);
        if (color != null && color.matches("^#[0-9A-Fa-f]{6}$")) {
            return color.toUpperCase(Locale.ROOT);
        }
        return "#E8FEFD";
    }
}
