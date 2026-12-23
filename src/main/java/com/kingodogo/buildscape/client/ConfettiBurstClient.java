package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.particle.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;

import java.util.Random;

public final class ConfettiBurstClient {

    private static final ThreadLocal<Integer> PENDING_COLOR = ThreadLocal.withInitial(() -> -1);

    private ConfettiBurstClient() {}

    public static int consumePendingColor() {
        int val = PENDING_COLOR.get();
        PENDING_COLOR.set(-1);
        return val;
    }

    public static void spawn(Level level, double startX, double startY, double startZ,
                             double lookX, double lookY, double lookZ, int burstLevel, long seed) {
        spawn(level, startX, startY, startZ, lookX, lookY, lookZ, burstLevel, seed, false, null);
    }

    public static void spawn(Level level, double startX, double startY, double startZ,
                             double lookX, double lookY, double lookZ, int burstLevel, long seed,
                             boolean customColors, int[] colors) {
        if (level == null || !Double.isFinite(startX) || !Double.isFinite(startY) || !Double.isFinite(startZ)) return;
        burstLevel = Math.max(1, Math.min(5, burstLevel));

        Random random = new Random(seed);
        Random colorRandom = customColors ? new Random(seed ^ 0x9E3779B97F4A7C15L) : null;
        int particleCount = (75 + random.nextInt(46)) * burstLevel;
        double speedMultiplier = 1.0 + (burstLevel - 1) * 0.2D;
        double spreadMultiplier = 1.0 + (burstLevel - 1) * 0.1D;
        ParticleOptions type = (ParticleOptions) ModParticles.CONFETTI.get();

        for (int i = 0; i < particleCount; i++) {
            double speed = (0.15D + random.nextDouble() * 0.25D) * speedMultiplier;
            double spread = (0.30D + random.nextDouble() * 0.35D) * spreadMultiplier;

            double vx = lookX * speed + (random.nextDouble() - 0.5D) * spread;
            double vy = lookY * speed + (random.nextDouble() - 0.5D) * spread + 0.12D;
            double vz = lookZ * speed + (random.nextDouble() - 0.5D) * spread;

            double px = startX + (random.nextDouble() - 0.5D) * 0.4D;
            double py = startY + (random.nextDouble() - 0.5D) * 0.4D;
            double pz = startZ + (random.nextDouble() - 0.5D) * 0.4D;

            if (customColors) {
                int rgb = (colors != null && colors.length > 0)
                        ? (colors[colorRandom.nextInt(colors.length)] & 0xFFFFFF)
                        : 0xFFFFFF;
                PENDING_COLOR.set(rgb);
                try {
                    level.addParticle(type, px, py, pz, vx, vy, vz);
                } finally {
                    PENDING_COLOR.set(-1);
                }
            } else {
                level.addParticle(type, px, py, pz, vx, vy, vz);
            }
        }
    }
}
