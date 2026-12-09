package com.kingodogo.buildscape.api.preview;

import com.kingodogo.buildscape.firework.CustomFireworkRenderer;
import com.kingodogo.buildscape.firework.CustomFireworkShape;
import com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

import java.util.Locale;
import java.util.Random;

/**
 * Public client-safe preview effect helpers backed by Buildscape's own firework and confetti logic.
 */
public final class BuildscapePreviewEffects {

    @FunctionalInterface
    public interface ParticleSink {
        void spawn(double px, double py, double pz, double vx, double vy, double vz);
    }

    @FunctionalInterface
    public interface PatternSink {
        void spawn(double px, double py, double pz, double vx, double vy, double vz, float size);
    }

    public static final String[] PILLAR_PATTERNS = {
            "default", "beam", "spiral", "fountain", "pulse", "ring", "burst", "snowflake"
    };

    // Matches ConfettiParticle constants
    public static final double CONFETTI_FRICTION_XZ = 0.98D;
    public static final float CONFETTI_GRAVITY_MIN = 0.05F;
    public static final float CONFETTI_GRAVITY_RANGE = 0.04F;
    public static final int CONFETTI_LIFETIME_MIN = 70;
    public static final int CONFETTI_LIFETIME_RANGE = 40;
    public static final int[] CONFETTI_COLORS = {
            0xFF0000, 0x00FFFF, 0x1919EA, 0x3CDFFF, 0xFFFF00, 0xFF5C00,
            0xBFFE00, 0x39FF14, 0xF686B7, 0xAB87FF, 0xFF00FF
    };

    // Matches vanilla FireworkParticles.SparkParticle constants
    public static final double SPARK_FRICTION = 0.91D;
    public static final double SPARK_GRAVITY = 0.1D;
    public static final int SPARK_LIFETIME_MIN = 48;
    public static final int SPARK_LIFETIME_RANGE = 12;

    private BuildscapePreviewEffects() {}

    public static void fireworkSparks(String itemId, ItemStack stackOrEmpty, float yaw,
                                      CustomFireworkRenderer.SparkSpawner spawner) {
        if (spawner == null) return;
        CustomFireworkShape shape = null;
        int[] colors = null;
        int[] fades = new int[0];
        boolean trail = false;
        boolean flicker = false;

        if (stackOrEmpty != null && !stackOrEmpty.isEmpty()) {
            CustomData customData = stackOrEmpty.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag root = customData.copyTag();
                CompoundTag exp = root.getCompound("Explosion").orElse(null);
                if (exp == null || exp.isEmpty()) {
                    ListTag list = root.getList("Explosions").orElse(null);
                    if (list == null || list.isEmpty()) {
                        CompoundTag fwTag = root.getCompound("Fireworks").orElse(null);
                        if (fwTag != null && !fwTag.isEmpty()) {
                            list = fwTag.getList("Explosions").orElse(null);
                        }
                    }
                    if (list != null && !list.isEmpty()) {
                        exp = list.getCompound(0).orElse(null);
                    }
                }
                if (exp != null && !exp.isEmpty()) {
                    byte typeId = exp.getByteOr("Type", (byte) 0);
                    shape = CustomFireworkShapeRegistry.getByNumericId(typeId).orElse(null);
                    int[] c = exp.getIntArray("Colors").orElse(null);
                    if (c != null && c.length > 0) colors = c;
                    int[] f = exp.getIntArray("FadeColors").orElse(null);
                    if (f != null && f.length > 0) fades = f;
                    trail = exp.getBooleanOr("Trail", false);
                    flicker = exp.getBooleanOr("Flicker", false);
                }
            }
            FireworkExplosion fe = stackOrEmpty.get(DataComponents.FIREWORK_EXPLOSION);
            if (fe == null) {
                Fireworks fw = stackOrEmpty.get(DataComponents.FIREWORKS);
                if (fw != null && !fw.explosions().isEmpty()) fe = fw.explosions().get(0);
            }
            if (fe != null) {
                if (colors == null && !fe.colors().isEmpty()) {
                    colors = fe.colors().stream().mapToInt(Integer::intValue).toArray();
                }
                if (fades.length == 0 && !fe.fadeColors().isEmpty()) {
                    fades = fe.fadeColors().stream().mapToInt(Integer::intValue).toArray();
                }
                trail = trail || fe.hasTrail();
                flicker = flicker || fe.hasTwinkle();
            }
        }

        if (shape == null) {
            String low = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
            if (low.contains("snowflake")) shape = CustomFireworkShapeRegistry.SNOWFLAKE;
            else if (low.contains("tree")) shape = CustomFireworkShapeRegistry.CHRISTMAS_TREE;
            else if (low.contains("crown")) shape = CustomFireworkShapeRegistry.CROWN;
            else if (low.contains("cake")) shape = CustomFireworkShapeRegistry.CAKE;
            else if (low.contains("trophy")) shape = CustomFireworkShapeRegistry.TROPHY;
            else if (low.contains("present")) shape = CustomFireworkShapeRegistry.PRESENTS;
            else if (low.contains("candy")) shape = CustomFireworkShapeRegistry.CANDY_CANE;
            else shape = CustomFireworkShapeRegistry.PHOENIX;
        }
        if (colors == null || colors.length == 0) {
            colors = defaultColorsForShape(shape.getNumericId());
            if (shape.getNumericId() == CustomFireworkShapeRegistry.PHOENIX_ID) {
                trail = true;
                flicker = true;
            }
        }
        CustomFireworkRenderer.renderExplosion(shape, 0.0D, 0.0D, 0.0D, colors, fades, trail, flicker, yaw, spawner);
    }

    private static int[] defaultColorsForShape(byte id) {
        return switch (id) {
            case CustomFireworkShapeRegistry.CAKE_ID -> new int[]{0xFFFDD0, 0x8B4513, 0xFF2D55};
            case CustomFireworkShapeRegistry.CROWN_ID -> new int[]{0xFFD700, 0xFFFF77, 0xFF0044, 0x0066FF};
            case CustomFireworkShapeRegistry.TROPHY_ID -> new int[]{0xFFD700, 0xFFFF88, 0x00FFFF};
            case CustomFireworkShapeRegistry.CHRISTMAS_TREE_ID -> new int[]{0x227733, 0xFF3030, 0xFFD700};
            case CustomFireworkShapeRegistry.PRESENTS_ID -> new int[]{0xFF2233, 0xFFD700};
            case CustomFireworkShapeRegistry.CANDY_CANE_ID -> new int[]{0xFF0033};
            case CustomFireworkShapeRegistry.SNOWFLAKE_ID -> new int[]{0xFFFFFF, 0xE0F7FF, 0x5AC8FF};
            default -> new int[]{0xFFFFFF, 0xFFF200, 0xFFB000, 0xFF6500, 0xE52B00};
        };
    }

    public static void confettiParticles(double lookX, double lookY, double lookZ,
                                         int burstLevel, long seed, ParticleSink sink) {
        if (sink == null) return;
        Random random = new Random(seed);
        int particleCount = (75 + random.nextInt(46)) * burstLevel;
        double speedMultiplier = 1.0D + (burstLevel - 1) * 0.2D;
        double spreadMultiplier = 1.0D + (burstLevel - 1) * 0.1D;

        for (int i = 0; i < particleCount; i++) {
            double speed = (0.15D + random.nextDouble() * 0.25D) * speedMultiplier;
            double spread = (0.30D + random.nextDouble() * 0.35D) * spreadMultiplier;

            double vx = lookX * speed + (random.nextDouble() - 0.5D) * spread;
            double vy = lookY * speed + (random.nextDouble() - 0.5D) * spread + 0.12D;
            double vz = lookZ * speed + (random.nextDouble() - 0.5D) * spread;

            double px = (random.nextDouble() - 0.5D) * 0.4D;
            double py = (random.nextDouble() - 0.5D) * 0.4D;
            double pz = (random.nextDouble() - 0.5D) * 0.4D;

            sink.spawn(px, py, pz, vx, vy, vz);
        }
    }

    public static void pillarPattern(String pattern, double speed, double spread, double intensity,
                                     long time, int count, long seed, PatternSink sink) {
        if (sink == null || "none".equals(pattern)) return;
        int n = Math.max(1, count);
        Random rand = new Random(seed);
        for (int i = 0; i < n; i++) {
            double[] d = com.kingodogo.buildscape.block.PillarBlockEntity.previewPatternParticle(
                    pattern, speed, spread, intensity, time, i, n, rand);
            sink.spawn(d[0], d[1], d[2], d[3], d[4], d[5], (float) d[6]);
        }
    }
}
