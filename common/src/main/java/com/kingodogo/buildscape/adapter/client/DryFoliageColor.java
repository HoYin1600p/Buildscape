package com.kingodogo.buildscape.adapter.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.ColorResolver;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

public class DryFoliageColor {
    private static final int[] pixels = new int[65536];
    private static boolean loaded = false;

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
        try {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/colormap/dry_foliage.png");
            Resource resource = Minecraft.getInstance().getResourceManager().getResource(loc).orElseThrow();
            try (InputStream stream = resource.open()) {
                BufferedImage image = ImageIO.read(stream);
                if (image != null) {
                    image.getRGB(0, 0, 256, 256, pixels, 0, 256);
                    loaded = true;
                }
            }
        } catch (Exception e) {
            java.util.Arrays.fill(pixels, 0x867E36);
            loaded = true;
        }
    }

    public static int get(double temperature, double humidity) {
        if (!loaded) {
            init();
        }
        humidity *= temperature;
        int i = (int) ((1.0D - temperature) * 255.0D);
        int j = (int) ((1.0D - humidity) * 255.0D);
        i = Math.max(0, Math.min(255, i));
        j = Math.max(0, Math.min(255, j));
        int index = j << 8 | i;
        return (index < 0 || index >= pixels.length) ? 0x867E36 : (pixels[index] & 0xFFFFFF);
    }

    public static int getDefaultColor() {
        return get(0.5D, 1.0D);
    }

    public static int getDryFoliageColor(net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
        if (level == null || pos == null) {
            return getDefaultColor();
        }
        return level.getBlockTint(pos, DRY_FOLIAGE_RESOLVER);
    }
}


