package com.kingodogo.buildscape.adapter.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class AuroraParticle extends TextureSheetParticle {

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
        super(level, x, y, z);
        this.pickSprite(sprites);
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

        float t = Mth.clamp((float) xSpeed, 0.0F, 1.0F);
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
        this.alpha = Mth.clamp(alphaFactor * MAX_ALPHA, 0.0F, 1.0F);
        this.quadSize = this.baseSize * Math.max(0.05F, 1.0F + GROW * progress);
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        if (this.alpha <= 0.0F) return;
        Vec3 cam = camera.getPosition();
        float cx = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cam.x());
        float cy = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cam.y());
        float cz = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cam.z());
        float size = this.getQuadSize(partialTick);
        float yawRad = camera.getYRot() * ((float) Math.PI / 180.0F);
        float rx = Mth.cos(yawRad) * size;
        float rz = Mth.sin(yawRad) * size;
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTick);
        emitVertex(consumer, cx - rx, cy - size, cz - rz, u1, v1, light);
        emitVertex(consumer, cx - rx, cy + size, cz - rz, u1, v0, light);
        emitVertex(consumer, cx + rx, cy + size, cz + rz, u0, v0, light);
        emitVertex(consumer, cx + rx, cy - size, cz + rz, u0, v1, light);
    }

    private void emitVertex(VertexConsumer consumer, float x, float y, float z, float u, float v, int light) {
        consumer.addVertex(x, y, z).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 15728880;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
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
                double zSpeed
        ) {
            return new AuroraParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}
