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

    private record FrameOrigin(Direction facing, double x, double y, double z, int entityId,
            List<String> customColors, String fallbackHex, boolean coloredFrame) {}

    private record ParticleSample(double u, double v, double w, double vu, double vv, double vw) {}

    static void spawnItemFrameParticles(Level level, ItemFrame itemFrame, String pattern, PillarParticleConfig cfg, long time) {
        FrameSettings settings = FrameSettings.resolve(level, ItemFrameParticleHandler.getFrameId(itemFrame), cfg);
        FrameOrigin frame = new FrameOrigin(itemFrame.getDirection(), itemFrame.getX(), itemFrame.getY(), itemFrame.getZ(),
                itemFrame.getId(), ItemFrameParticleHandler.getParticleColors(itemFrame), "#FFFFFF", false);
        spawnFrameParticles(level, frame, pattern, cfg, settings, time);
    }

    static void spawnColoredItemFrameParticles(Level level, ColoredItemFrameEntity coloredFrame, String pattern, PillarParticleConfig cfg, long time) {
        FrameSettings settings = FrameSettings.resolve(level, ItemFrameParticleHandler.getFrameIdColored(coloredFrame), cfg);
        FrameOrigin frame = new FrameOrigin(coloredFrame.getFrameDirection(), coloredFrame.getX(), coloredFrame.getY(), coloredFrame.getZ(),
                coloredFrame.getId(), ItemFrameParticleHandler.getParticleColorsColored(coloredFrame), "#E8FEFD", true);
        spawnFrameParticles(level, frame, pattern, cfg, settings, time);
    }

    private static void spawnFrameParticles(Level level, FrameOrigin frame, String pattern,
            PillarParticleConfig cfg, FrameSettings settings, long time) {
        Random rand = new Random();
        Direction facing = frame.facing();
        Vec3 normal = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vec3 upVec = upVector(facing);
        Vec3 rightVec = rightVector(facing, normal, upVec);

        double centerX = frame.x() + normal.x * 0.0625;
        double centerY = frame.y() + normal.y * 0.0625;
        double centerZ = frame.z() + normal.z * 0.0625;

        int count = com.kingodogo.buildscape.block.PillarBlockEntity.particleCount(
                cfg.particle_density, settings.usePattern, settings.intensity);
        // As on pillars, the pattern only shapes the particles when patterns are in use.
        String shape = settings.usePattern ? pattern : "ring";
        boolean isSnowflake = "snowflake".equals(pattern);
        SimpleParticleType particleType = isSnowflake
                ? ModParticles.SNOWFLAKE_STILL.get()
                : ModParticles.GLOW_LIME_SPARKLE.get();

        for (int i = 0; i < count; i++) {
            ParticleSample s = sampleParticle(shape, rand, i, count, time, settings.spread, settings.speed, frame.coloredFrame());
            double particleX = centerX + rightVec.x * s.u + upVec.x * s.v + normal.x * s.w;
            double particleY = centerY + rightVec.y * s.u + upVec.y * s.v + normal.y * s.w;
            double particleZ = centerZ + rightVec.z * s.u + upVec.z * s.v + normal.z * s.w;
            double vx = rightVec.x * s.vu + upVec.x * s.vv + normal.x * s.vw;
            double vy = rightVec.y * s.vu + upVec.y * s.vv + normal.y * s.vw;
            double vz = rightVec.z * s.vu + upVec.z * s.vv + normal.z * s.vw;

            if (!isSnowflake) {
                String colorCode = nextColor(frame.entityId(), frame.customColors(), cfg, settings.maxColors, frame.fallbackHex());
                PillarSparkleParticle.queueColor(particleX, particleY, particleZ, colorCode);
            }
            level.addParticle(particleType, particleX, particleY, particleZ, vx, vy, vz);
        }
    }

    private static Vec3 upVector(Direction facing) {
        if (facing == Direction.UP) return new Vec3(0, 0, -1);
        if (facing == Direction.DOWN) return new Vec3(0, 0, 1);
        return new Vec3(0, 1, 0);
    }

    private static Vec3 rightVector(Direction facing, Vec3 normal, Vec3 upVec) {
        if (facing == Direction.UP || facing == Direction.DOWN) return new Vec3(1, 0, 0);
        return normal.cross(upVec).normalize();
    }

    private static ParticleSample sampleParticle(String shape, Random rand, int i, int count, long time,
            double spread, double speed, boolean coloredFrame) {
        return switch (shape) {
            case "beam" -> new ParticleSample(
                    (rand.nextDouble() - 0.5) * spread * 0.3, (rand.nextDouble() - 0.5) * spread * 0.3, 0.0,
                    (rand.nextDouble() - 0.5) * speed * 0.2, (rand.nextDouble() - 0.5) * speed * 0.2,
                    speed * (0.8 + rand.nextDouble() * 0.4));
            case "spiral" -> {
                double angle = (time * 0.1 + (i * 2.0 * Math.PI) / count) % (2.0 * Math.PI);
                double radius = spread * 0.5;
                yield new ParticleSample(Math.cos(angle) * radius, Math.sin(angle) * radius, 0.0,
                        Math.cos(angle) * speed * 0.3, Math.sin(angle) * speed * 0.3, speed * 0.6);
            }
            case "fountain" -> {
                double fAngle = rand.nextDouble() * 2.0 * Math.PI;
                double fRadius = rand.nextDouble() * spread;
                yield new ParticleSample(Math.cos(fAngle) * fRadius, Math.sin(fAngle) * fRadius, rand.nextDouble() * spread * 0.5,
                        Math.cos(fAngle) * speed * 0.5, Math.sin(fAngle) * speed * 0.5,
                        speed * 0.3 - rand.nextDouble() * speed * 0.2);
            }
            case "pulse" -> {
                double pulsePhase = (time * 0.2) % (2.0 * Math.PI);
                double pulseRadius = spread * (0.3 + Math.sin(pulsePhase) * 0.7);
                double pAngle = rand.nextDouble() * 2.0 * Math.PI;
                yield new ParticleSample(Math.cos(pAngle) * pulseRadius, Math.sin(pAngle) * pulseRadius,
                        (rand.nextDouble() - 0.5) * spread * 0.5,
                        Math.cos(pAngle) * speed * Math.sin(pulsePhase), Math.sin(pAngle) * speed * Math.sin(pulsePhase),
                        speed * 0.2);
            }
            case "ring" -> {
                double rAngle = ((i * 2.0 * Math.PI) / count) + (time * 0.05);
                double rRadius = spread * 0.8;
                yield new ParticleSample(Math.cos(rAngle) * rRadius, Math.sin(rAngle) * rRadius,
                        (rand.nextDouble() - 0.5) * spread * 0.3,
                        Math.cos(rAngle + Math.PI / 2) * speed * 0.4, Math.sin(rAngle + Math.PI / 2) * speed * 0.4,
                        speed * 0.3);
            }
            case "burst" -> sampleBurst(rand, spread, speed, coloredFrame);
            case "snowflake" -> new ParticleSample(
                    (rand.nextDouble() - 0.5) * spread * 0.3, (rand.nextDouble() - 0.5) * spread * 0.3, 2.0,
                    (rand.nextDouble() - 0.5) * speed * 0.2, (rand.nextDouble() - 0.5) * speed * 0.2,
                    -speed * (0.8 + rand.nextDouble() * 0.4));
            default -> new ParticleSample(
                    (rand.nextDouble() - 0.5) * spread, (rand.nextDouble() - 0.5) * spread, rand.nextDouble() * spread,
                    (rand.nextDouble() - 0.5) * speed, (rand.nextDouble() - 0.5) * speed, rand.nextDouble() * speed);
        };
    }

    private static ParticleSample sampleBurst(Random rand, double spread, double speed, boolean coloredFrame) {
        double angle = rand.nextDouble() * 2.0 * Math.PI;
        double elevation = (rand.nextDouble() - 0.5) * Math.PI * (coloredFrame ? 0.5 : 0.7);
        double spreadFactor = spread * (coloredFrame ? 0.3 : 0.6);
        double speedFactor = speed * (coloredFrame ? 1.0 : 1.5);
        double cosElev = Math.cos(elevation);
        double sinElev = Math.sin(elevation);
        return new ParticleSample(
                Math.cos(angle) * cosElev * spreadFactor, Math.sin(angle) * cosElev * spreadFactor, sinElev * spreadFactor,
                Math.cos(angle) * cosElev * speedFactor, Math.sin(angle) * cosElev * speedFactor, sinElev * speedFactor);
    }

    private static int limitedCount(int colorCount, Integer maxColors) {
        return maxColors == null ? colorCount : Math.max(1, Math.min(colorCount, maxColors));
    }

    private static String nextColor(int entityId, List<String> customColors, PillarParticleConfig cfg,
            Integer maxOverride, String fallbackHex) {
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
            return fallbackHex;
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
        return fallbackHex;
    }
}
