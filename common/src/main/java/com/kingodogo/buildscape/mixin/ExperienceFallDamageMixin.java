package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.fluid.ModFluids;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ExperienceFallDamageMixin {
    @Inject(method = "checkFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"))
    private void buildscape$resetFallDamageInExperience(double y, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        Level level = Services.PLATFORM.getEntityLevel(self);
        if (level == null) return;
        BlockPos feetPos = self.blockPosition();
        FluidState feetFluid = level.getFluidState(feetPos);
        if (ModFluids.isExperience(feetFluid.getType())
                && self.getY() < feetPos.getY() + feetFluid.getHeight(level, feetPos)) {
            self.resetFallDistance();
            return;
        }
        if (pos != null && !pos.equals(feetPos)) {
            FluidState landingFluid = level.getFluidState(pos);
            if (ModFluids.isExperience(landingFluid.getType())) {
                self.resetFallDistance();
            }
        }
    }
}
