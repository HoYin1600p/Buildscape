package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.api.preview.BuildscapePreviewEffects;
import com.kingodogo.buildscape.particle.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;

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
        ParticleOptions type = (ParticleOptions) ModParticles.CONFETTI.get();
        java.util.Random colorRandom = customColors ? new java.util.Random(seed ^ 0x9E3779B97F4A7C15L) : null;
        BuildscapePreviewEffects.confettiParticles(lookX, lookY, lookZ, burstLevel, seed,
                (px, py, pz, vx, vy, vz) -> {
                    if (customColors) {
                        int rgb = (colors != null && colors.length > 0)
                                ? (colors[colorRandom.nextInt(colors.length)] & 0xFFFFFF)
                                : 0xFFFFFF;
                        PENDING_COLOR.set(rgb);
                        try {
                            level.addParticle(type, startX + px, startY + py, startZ + pz, vx, vy, vz);
                        } finally {
                            PENDING_COLOR.set(-1);
                        }
                    } else {
                        level.addParticle(type, startX + px, startY + py, startZ + pz, vx, vy, vz);
                    }
                });
    }
}
