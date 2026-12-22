package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.BuildscapeCommon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityExperienceFluidMixin {
    @Unique
    private static final ResourceKey<Fluid> BUILDSCAPE$EXPERIENCE_STILL =
            ResourceKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "experience_still"));
    @Unique
    private static final ResourceKey<Fluid> BUILDSCAPE$EXPERIENCE_FLOWING =
            ResourceKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "experience_flowing"));

    @Shadow
    @Final
    protected EntityFluidInteraction fluidInteraction;

    @Inject(method = "isInWater()Z", at = @At("RETURN"), cancellable = true)
    private void buildscape$experienceIsInWater(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && this.fluidInteraction != null
                && (this.fluidInteraction.isInFluid(BUILDSCAPE$EXPERIENCE_STILL)
                        || this.fluidInteraction.isInFluid(BUILDSCAPE$EXPERIENCE_FLOWING))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isUnderWater()Z", at = @At("RETURN"), cancellable = true)
    private void buildscape$experienceIsUnderWater(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && this.fluidInteraction != null
                && (this.fluidInteraction.isEyeInFluid(BUILDSCAPE$EXPERIENCE_STILL)
                        || this.fluidInteraction.isEyeInFluid(BUILDSCAPE$EXPERIENCE_FLOWING))) {
            cir.setReturnValue(true);
        }
    }
}
