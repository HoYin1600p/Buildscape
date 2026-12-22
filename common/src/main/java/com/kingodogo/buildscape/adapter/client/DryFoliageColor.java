package com.kingodogo.buildscape.adapter.client;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;

/** Uses vanilla's resource-reloaded dry colormap with the reference 3x3 biome blend. */
public final class DryFoliageColor {
    public static final ColorResolver DRY_FOLIAGE_RESOLVER = BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER;
    private DryFoliageColor() {}

    public static int get(double temperature, double humidity) {
        return net.minecraft.world.level.DryFoliageColor.get(
                Math.max(0, Math.min(1, temperature)), Math.max(0, Math.min(1, humidity)));
    }

    public static int getDefaultColor() { return get(0.5, 1.0); }

    public static int getDryFoliageColor(BlockAndTintGetter level, BlockPos pos) {
        if (level == null || pos == null) return getDefaultColor();
        Integer painted = com.kingodogo.buildscape.client.biome.BiomeTintRendering.color(
                level, pos, BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER);
        return painted != null ? painted : level.getBlockTint(pos, BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER);
    }
}
