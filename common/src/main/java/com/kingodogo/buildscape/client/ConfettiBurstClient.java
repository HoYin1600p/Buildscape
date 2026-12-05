package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.api.preview.BuildscapePreviewEffects;
import com.kingodogo.buildscape.particle.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;

public final class ConfettiBurstClient {

    private ConfettiBurstClient() {}

    public static void spawn(Level level, double startX, double startY, double startZ,
                             double lookX, double lookY, double lookZ, int burstLevel, long seed) {
        if (level == null) return;
        ParticleOptions type = (ParticleOptions) ModParticles.CONFETTI.get();
        BuildscapePreviewEffects.confettiParticles(lookX, lookY, lookZ, burstLevel, seed,
                (px, py, pz, vx, vy, vz) ->
                        level.addParticle(type, startX + px, startY + py, startZ + pz, vx, vy, vz));
    }
}
