package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.MixinFactory;

import com.kingodogo.buildscape.block.PlanterHelper;
import com.kingodogo.buildscape.block.PlanterHelper.PlanterType;
import com.kingodogo.buildscape.cosmetic.sign.SignFrameAttachment;
import com.kingodogo.buildscape.cosmetic.sign.SignFrameType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStatePlanterMixin {

    @Inject(method = "hasOffsetFunction", at = @At("HEAD"), cancellable = true, require = 0)
    private void buildscape$hasOffsetFunction(CallbackInfoReturnable<Boolean> cir) {
        BlockState state = (BlockState) (Object) this;
        if (com.kingodogo.buildscape.world.ModGameRules.isFlowerStackingEnabled()
                && state.getBlock() instanceof net.minecraft.world.level.block.FlowerBlock) {
            cir.setReturnValue(false);
            return;
        }
        if (state.hasProperty(com.kingodogo.buildscape.block.OverlaySupport.DROP_Y)
                && state.getValue(com.kingodogo.buildscape.block.OverlaySupport.DROP_Y) > 0) {
            var support = state.getValue(com.kingodogo.buildscape.block.OverlaySupport.SUPPORT);
            if (support == com.kingodogo.buildscape.block.OverlaySupport.SupportType.FULL
                    || support == com.kingodogo.buildscape.block.OverlaySupport.SupportType.SLAB) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "getOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void buildscape$centerFlowers(BlockPos pos, CallbackInfoReturnable<net.minecraft.world.phys.Vec3> cir) {
        BlockState state = (BlockState) (Object) this;
        if (com.kingodogo.buildscape.world.ModGameRules.isFlowerStackingEnabled()
                && state.getBlock() instanceof net.minecraft.world.level.block.FlowerBlock) {
            cir.setReturnValue(net.minecraft.world.phys.Vec3.ZERO);
            return;
        }
        if (state.hasProperty(com.kingodogo.buildscape.block.OverlaySupport.DROP_Y)) {
            int dropY = state.getValue(com.kingodogo.buildscape.block.OverlaySupport.DROP_Y);
            if (dropY > 0) {
                var support = state.getValue(com.kingodogo.buildscape.block.OverlaySupport.SUPPORT);
                if (support == com.kingodogo.buildscape.block.OverlaySupport.SupportType.FULL) {
                    cir.setReturnValue(new net.minecraft.world.phys.Vec3(0.0D, -dropY / 16.0D, 0.0D));
                } else if (support == com.kingodogo.buildscape.block.OverlaySupport.SupportType.SLAB) {
                    cir.setReturnValue(new net.minecraft.world.phys.Vec3(0.0D, (dropY - 8) / 16.0D, 0.0D));
                }
            }
        }
    }

    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void onCanSurvive(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!buildscape$isPlanterPlant(((BlockState) (Object) this).getBlock())) {
            return;
        }
        BlockPos belowPos = pos.below();
        BlockState belowState = level.getBlockState(belowPos);
        if (belowState.is(Blocks.COMPOSTER)) {
            if (belowState.hasProperty(PlanterHelper.PLANTER) && belowState.getValue(PlanterHelper.PLANTER) != PlanterType.NONE) {
                cir.setReturnValue(true);
            }
        }
    }

    private static boolean buildscape$isPlanterPlant(net.minecraft.world.level.block.Block block) {
        return MixinFactory.isPlanterPlant(block);
    }

    // 26.2 removal hook; absent on 1.18.2 (require = 0 keeps each cluster's missing hook non-fatal).
    @Inject(method = "affectNeighborsAfterRemoval(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Z)V", at = @At("HEAD"), require = 0)
    private void buildscape$onSignRemove(ServerLevel level, BlockPos pos, boolean isMoving, CallbackInfo ci) {
        BlockState state = (BlockState) (Object) this;
        if (!state.is(level.getBlockState(pos).getBlock())) {
            buildscape$dropSignFrame(state, level, pos);
        }
    }

    private static void buildscape$dropSignFrame(BlockState state, net.minecraft.world.level.Level level, BlockPos pos) {
        if (state.getBlock() instanceof SignBlock) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SignBlockEntity sign) {
                SignFrameType frame = SignFrameAttachment.getFrame(sign);
                if (frame != SignFrameType.NONE && frame.getItem() != null) {
                    Containers.dropItemStack(
                            level,
                            (double) pos.getX() + 0.5D,
                            (double) pos.getY() + 0.5D,
                            (double) pos.getZ() + 0.5D,
                            new ItemStack(frame.getItem())
                    );
                    SignFrameAttachment.setFrame(sign, SignFrameType.NONE);
                }
            }
        }
    }
}
