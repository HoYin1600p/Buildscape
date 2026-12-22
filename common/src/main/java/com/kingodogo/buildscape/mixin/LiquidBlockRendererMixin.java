package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import com.kingodogo.buildscape.client.renderer.PipeSpillVertexConsumer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LiquidBlockRenderer.class)
public class LiquidBlockRendererMixin {
    @Dynamic
    @ModifyVariable(require = 0, method = "tesselate", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private VertexConsumer buildscape$pipeOutletSpill(VertexConsumer original,
            BlockAndTintGetter level, BlockPos pos, VertexConsumer buffer, BlockState state, FluidState fluid) {
        return PipeSpillVertexConsumer.wrap(original, level, pos, state, fluid);
    }

    @Dynamic
    @Inject(require = 0, method = "tesselate", at = @At("HEAD"), cancellable = true)
    private void buildscape$cancelHollowChunkFluidRender(
            BlockAndTintGetter level,
            BlockPos pos,
            VertexConsumer buffer,
            BlockState state,
            FluidState fluidState,
            CallbackInfo ci
    ) {
        // 1.19.2's tesselate returns void (the boolean result was dropped in 1.19).
        if (state.getBlock() instanceof HollowPipeBlock || state.getBlock() instanceof HollowLogBlock) {
            ci.cancel();
        }
    }

    @Dynamic
    @Inject(require = 0, method = "getHeight(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)F", at = @At("HEAD"), cancellable = true)
    private void buildscape$hollowFluidHeightFromState(
            BlockAndTintGetter level,
            Fluid fluid,
            BlockPos pos,
            BlockState state,
            FluidState fluidState,
            CallbackInfoReturnable<Float> cir
    ) {
        if (state.getBlock() instanceof HollowPipeBlock || state.getBlock() instanceof HollowLogBlock) {
            cir.setReturnValue(-1.0F);
        }
    }

    @Dynamic
    @Inject(require = 0, method = "getHeight(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/core/BlockPos;)F", at = @At("HEAD"), cancellable = true)
    private void buildscape$hollowFluidHeight(
            BlockAndTintGetter level,
            Fluid fluid,
            BlockPos pos,
            CallbackInfoReturnable<Float> cir
    ) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof HollowPipeBlock || state.getBlock() instanceof HollowLogBlock) {
            cir.setReturnValue(-1.0F);
            return;
        }
    }
}
