package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.RecipeFactory;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the feature flags of the last finalizeRecipeLoading so a later recipe injection can finalize again. */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerFinalizeMixin implements RecipeFactory.FinalizedRecipeManager {
    @Unique
    private FeatureFlagSet buildscape$finalizedFlags;

    @Inject(method = "finalizeRecipeLoading", at = @At("HEAD"))
    private void buildscape$rememberFlags(FeatureFlagSet flags, CallbackInfo ci) {
        buildscape$finalizedFlags = flags;
    }

    @Override
    public FeatureFlagSet buildscape$finalizedFlags() {
        return buildscape$finalizedFlags;
    }
}
