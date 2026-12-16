package com.kingodogo.buildscape.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class AuroraParticle extends SingleQuadParticle {

    private final float baseSize;
    private static final float MAX_ALPHA = 0.36F;
    private static final float GROW = 0.20F;

    public AuroraParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            double xSpeed,
            double ySpeed,
            double zSpeed,
            SpriteSet sprites
    ) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 50 + this.random.nextInt(35);

        float size = 4.0F + this.random.nextFloat() * 2.5F;
        if (ySpeed > 0.0) {
            size *= (float) ySpeed;
        }
        this.baseSize = size;
        this.quadSize = this.baseSize;

        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;

        float t = Math.max(0.0F, Math.min(1.0F, (float) xSpeed));
        float r = Mth.lerp(t, 0.15F, 0.48F);
        float g = Mth.lerp(t, 0.68F, 0.18F);
        float b = Mth.lerp(t, 0.50F, 0.68F);
        this.setColor(r, g, b);

        this.alpha = 0.0F;
    }

    @Override
    public void tick() {
        super.tick();

        float progress = (float) this.age / (float) this.lifetime;
        float alphaFactor = Math.min(Math.min(1.0F, progress * 5.0F), (1.0F - progress) * 3.0F);
        this.alpha = Math.max(0.0F, Math.min(1.0F, alphaFactor * MAX_ALPHA));
        this.quadSize = this.baseSize * Math.max(0.05F, 1.0F + GROW * progress);
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return FacingCameraMode.LOOKAT_Y;
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return 15728880;
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.SINGLE_QUADS;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
                SimpleParticleType type,
                ClientLevel level,
                double x,
                double y,
                double z,
                double xSpeed,
                double ySpeed,
                double zSpeed,
                RandomSource random
        ) {
            return new AuroraParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}
