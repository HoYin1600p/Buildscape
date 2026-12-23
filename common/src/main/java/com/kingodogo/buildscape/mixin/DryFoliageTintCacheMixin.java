package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.DryFoliageColor;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.color.block.BlockTintCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The level only caches resolvers it knows; getBlockTint fails for any other. */
@Mixin(ClientLevel.class)
abstract class DryFoliageTintCacheMixin {
    @Shadow @Final private Object2ObjectArrayMap<ColorResolver, BlockTintCache> tintCaches;

    @Shadow public abstract int calculateBlockTint(BlockPos pos, ColorResolver resolver);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void buildscape$dryFoliageTint(CallbackInfo callback) {
        tintCaches.put(DryFoliageColor.DRY_FOLIAGE_RESOLVER,
                new BlockTintCache(pos -> calculateBlockTint(pos, DryFoliageColor.DRY_FOLIAGE_RESOLVER)));
    }
}
