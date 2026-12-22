package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LiquidExperienceFallMixin {

    @Inject(method = "checkFallDamage", at = @At("HEAD"))
    private void buildscape$cushionFall(double y, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.fallDistance <= 0.0F) return;
        FluidState feet = self.level().getFluidState(self.blockPosition());
        FluidState above = self.level().getFluidState(pos.above());
        if ((!feet.isEmpty() && ModFluids.isExperience(feet.getType()))
                || (!above.isEmpty() && ModFluids.isExperience(above.getType()))) {
            self.resetFallDistance();
        }
    }
}
