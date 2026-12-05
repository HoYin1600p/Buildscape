package com.kingodogo.buildscape.api.preview;

import com.kingodogo.buildscape.particle.PillarSparkleParticleLogic;

import java.util.Random;

/**
 * Pure-math particle motion mirroring Buildscape's real client particles
 * (GLOW_LIME_SPARKLE, ConfettiParticle, SNOWFLAKE, COPPER_FIRE_FLAME, FIREFLY, and Firework Spark)
 * so UI previews use the exact same physics, spin/roll, size, and alpha curves.
 */
public final class PreviewParticleMotion {

    public record State(double x, double y, double z, double vx, double vy, double vz,
                        float roll, float rotSpeed, float size, float alpha, int age, int lifetime, int frame) {}

    private PreviewParticleMotion() {}

    public static State spawn(String kind, double x, double y, double z, double vx, double vy, double vz, long seed) {
        Random r = new Random(seed);
        return switch (kind) {
            case "confetti" -> {
                int lt = BuildscapePreviewEffects.CONFETTI_LIFETIME_MIN + r.nextInt(BuildscapePreviewEffects.CONFETTI_LIFETIME_RANGE);
                float sz = 0.08F + r.nextFloat() * 0.12F;
                float roll = r.nextFloat() * (float) (Math.PI * 2.0D);
                float rot = (r.nextFloat() - 0.5F) * 0.5F;
                yield new State(x, y, z, vx, vy, vz, roll, rot, sz, 1.0F, 0, lt, 0);
            }
            case "snowflake" -> {
                int lt = 80 + r.nextInt(80);
                float sz = 0.1F + r.nextFloat() * 0.1F;
                double sx = vx + (r.nextDouble() - 0.5D) * 0.02D;
                double szv = vz + (r.nextDouble() - 0.5D) * 0.02D;
                yield new State(x, y, z, sx, vy, szv, 0.0F, 0.1F, sz, 0.85F, 0, lt, 0);
            }
            case "flame" -> new State(x, y, z, vx, vy, vz, 0.0F, 0.0F, 0.16F, 1.0F, 0, 12 + r.nextInt(10), 0);
            case "firefly" -> {
                int lt = 120 + r.nextInt(60);
                float sz = 0.08F + r.nextFloat() * 0.05F;
                yield new State(x, y, z, vx, vy, vz, 0.0F, 0.0F, sz, 0.0F, 0, lt, 0);
            }
            case "firework" -> {
                int lt = BuildscapePreviewEffects.SPARK_LIFETIME_MIN + r.nextInt(BuildscapePreviewEffects.SPARK_LIFETIME_RANGE);
                yield new State(x, y, z, vx, vy, vz, 0.0F, 0.0F, 0.14F, 1.0F, 0, lt, 0);
            }
            default -> new State(x, y, z, vx, vy, vz, 0.0F, 0.0F, 0.2F, 1.0F, 0, 100, 0);
        };
    }

    public static State tick(String kind, State s, Random r) {
        int age = s.age + 1;
        if (age >= s.lifetime) {
            return new State(s.x, s.y, s.z, s.vx, s.vy, s.vz, s.roll, s.rotSpeed, s.size, 0.0F, age, s.lifetime, s.frame);
        }
        double x = s.x + s.vx;
        double y = s.y + s.vy;
        double z = s.z + s.vz;
        double vx = s.vx;
        double vy = s.vy;
        double vz = s.vz;
        float roll = s.roll;
        float size = s.size;
        float alpha = s.alpha;
        int frame = s.frame;

        switch (kind) {
            case "confetti" -> {
                roll += s.rotSpeed;
                vy -= 0.04D * 0.065D;
                vx *= BuildscapePreviewEffects.CONFETTI_FRICTION_XZ;
                vz *= BuildscapePreviewEffects.CONFETTI_FRICTION_XZ;
                if (age % 5 == 0) {
                    vx += (r.nextDouble() - 0.5D) * 0.01D;
                    vz += (r.nextDouble() - 0.5D) * 0.01D;
                }
                alpha = age > s.lifetime * 0.8F ? Math.max(0.0F, 1.0F - (age - s.lifetime * 0.8F) / (s.lifetime * 0.2F)) : 1.0F;
            }
            case "snowflake" -> {
                roll += 0.1F;
                vy -= 0.04D * 0.05D;
                vx *= 0.98D;
                vy *= 0.98D;
                vz *= 0.98D;
                alpha = age > s.lifetime * 0.7F ? Math.max(0.0F, (1.0F - (age - s.lifetime * 0.7F) / (s.lifetime * 0.3F)) * 0.8F) : 0.85F;
            }
            case "flame" -> {
                vx *= 0.96D;
                vy = (vy + 0.002D) * 0.96D;
                vz *= 0.96D;
                float p = (float) age / s.lifetime;
                size = 0.16F * Math.max(0.15F, 1.0F - p * p);
                alpha = Math.max(0.1F, 1.0F - p * 0.7F);
            }
            case "firefly" -> {
                vx = Math.max(-0.02D, Math.min(0.02D, vx + (r.nextFloat() - 0.5F) * 0.002F));
                vy = Math.max(-0.01D, Math.min(0.01D, vy + (r.nextFloat() - 0.5F) * 0.001F));
                vz = Math.max(-0.02D, Math.min(0.02D, vz + (r.nextFloat() - 0.5F) * 0.002F));
                float p = (float) age / s.lifetime;
                alpha = Math.max(0.0F, Math.min(1.0F, p < 0.3F ? p / 0.3F : (p > 0.7F ? (1.0F - p) / 0.3F : 1.0F)));
            }
            case "firework" -> {
                vy -= 0.004D;
                vx *= BuildscapePreviewEffects.SPARK_FRICTION;
                vy *= BuildscapePreviewEffects.SPARK_FRICTION;
                vz *= BuildscapePreviewEffects.SPARK_FRICTION;
                float frac = (float) age / s.lifetime;
                alpha = frac > 0.70F ? Math.max(0.08F, 1.0F - (frac - 0.70F) / 0.30F) : 1.0F;
            }
            default -> {
                vx *= 0.98D;
                vy *= 0.98D;
                vz *= 0.98D;
                frame = PillarSparkleParticleLogic.frame(age, s.lifetime);
                alpha = PillarSparkleParticleLogic.alpha(age, s.lifetime);
            }
        }
        return new State(x, y, z, vx, vy, vz, roll, s.rotSpeed, size, alpha, age, s.lifetime, frame);
    }
}
