package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.client.biome.BiomeTintRendering;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ColorResolver;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

public class DryFoliageColor {
    // Published whole once filled; chunk mesh threads read it while a resource reload replaces it.
    private static volatile int[] pixels;

    private static java.util.function.ToDoubleFunction<net.minecraft.world.level.biome.Biome> humidity;

    public static void installHumidityAccess(java.util.function.ToDoubleFunction<net.minecraft.world.level.biome.Biome> access) {
        humidity = java.util.Objects.requireNonNull(access);
    }

    private static double humidity(net.minecraft.world.level.biome.Biome biome) {
        if (humidity == null) throw new IllegalStateException("Client biome climate access has not been installed");
        return humidity.applyAsDouble(biome);
    }

    public static final ColorResolver DRY_FOLIAGE_RESOLVER = (biome, x, z) -> get(biome.getBaseTemperature(), humidity(biome));

    public static void init() {
        int[] colors = new int[65536];
        try {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/colormap/dry_foliage.png");
            Resource resource = Minecraft.getInstance().getResourceManager().getResource(loc).orElseThrow();
            try (InputStream stream = resource.open()) {
                BufferedImage image = ImageIO.read(stream);
                if (image != null) {
                    image.getRGB(0, 0, 256, 256, colors, 0, 256);
                } else {
                    java.util.Arrays.fill(colors, 0x867E36);
                }
                pixels = colors;
            }
        } catch (Exception e) {
            java.util.Arrays.fill(colors, 0x867E36);
            pixels = colors;
        }
    }

    public static int get(double temperature, double humidity) {
        int[] colors = pixels;
        if (colors == null) {
            init();
            colors = pixels;
        }
        temperature = Mth.clamp(temperature, 0.0D, 1.0D);
        humidity = Mth.clamp(humidity, 0.0D, 1.0D);
        humidity *= temperature;
        int i = (int) ((1.0D - temperature) * 255.0D);
        int j = (int) ((1.0D - humidity) * 255.0D);
        i = Math.max(0, Math.min(255, i));
        j = Math.max(0, Math.min(255, j));
        int index = j << 8 | i;
        return (colors == null || index >= colors.length) ? 0x867E36 : (colors[index] & 0xFFFFFF);
    }

    public static int getDefaultColor() {
        return get(0.5D, 1.0D);
    }

    public static int getDryFoliageColor(net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
        if (level == null || pos == null) {
            return getDefaultColor();
        }
        Integer painted = BiomeTintRendering.color(level, pos, DRY_FOLIAGE_RESOLVER);
        if (painted != null) return painted;
        // ClientLevel only caches vanilla resolvers, so calculate the biome-blended tint directly.
        net.minecraft.client.multiplayer.ClientLevel tintLevel =
                level instanceof net.minecraft.client.multiplayer.ClientLevel own ? own : Minecraft.getInstance().level;
        if (tintLevel == null) return getDefaultColor();
        try {
            return tintLevel.calculateBlockTint(pos, DRY_FOLIAGE_RESOLVER);
        } catch (UnsupportedOperationException | ClassCastException | IllegalArgumentException | NullPointerException e) {
            return getDefaultColor();
        }
    }
}
