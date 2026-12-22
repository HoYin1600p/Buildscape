package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.ExperienceFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A fast fall into one block of Liquid Experience lands before the fluid update clears the distance. */
@Mixin(LivingEntity.class)
public abstract class ExperienceFallMixin {
    @Inject(method = "checkFallDamage", at = @At("HEAD"))
    private void buildscape$softenExperienceLanding(double y, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.fallDistance <= 0) return;
        if (ExperienceFluids.still().isSame(self.level().getFluidState(self.blockPosition()).getType())
                || ExperienceFluids.still().isSame(self.level().getFluidState(pos.above()).getType())) {
            self.resetFallDistance();
        }
    }
}
