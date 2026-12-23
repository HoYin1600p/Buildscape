package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.block.ExperienceFluidBlock;
import com.kingodogo.buildscape.block.CushionBlock;
import com.kingodogo.buildscape.block.CushionSupport;
import com.kingodogo.buildscape.fluid.ModFluids;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Unique
    private static final Map<Block, Boolean> buildscape$chainBlocks = new ConcurrentHashMap<>();

    @Inject(method = "getOnPos", at = @At("RETURN"), cancellable = true)
    private void buildscape$cushionOnPos(CallbackInfoReturnable<BlockPos> callback) {
        Entity self = (Entity) (Object) this;
        Level level = Services.PLATFORM.getEntityLevel(self);
        if (level == null) {
            return;
        }
        BlockPos vanilla = callback.getReturnValue();
        BlockPos fixed = CushionSupport.supportingPos(vanilla, self.getX(), self.getY(), self.getZ(),
                pos -> level.getBlockState(pos).getBlock() instanceof CushionBlock);
        if (!fixed.equals(vanilla)) {
            callback.setReturnValue(fixed);
        }
    }

    @Inject(method = "move", at = @At("TAIL"))
    private void onMove(
            net.minecraft.world.entity.MoverType type,
            Vec3 movement,
            CallbackInfo ci
    ) {
        Entity self = (Entity) (Object) this;

        if (self instanceof Player) {
            return;
        }

        Level level = Services.PLATFORM.getEntityLevel(self);
        if (level != null) {
            BlockPos pos = self.blockPosition();
            if (isChainBlock(level.getBlockState(pos))) {
                self.setOnGround(false);
            }
        }
    }

    @Inject(method = "doWaterSplashEffect", at = @At("HEAD"), cancellable = true)
    private void onDoWaterSplashEffect(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (isEntityInExperienceFluid(self)) {
            ci.cancel();
        }
    }

    private static boolean isEntityInExperienceFluid(Entity entity) {
        Level level = Services.PLATFORM.getEntityLevel(entity);
        if (entity == null || level == null) return false;
        BlockPos pos = entity.blockPosition();
        return isExperienceFluid(level.getFluidState(pos), level.getBlockState(pos)) ||
               isExperienceFluid(level.getFluidState(pos.above()), level.getBlockState(pos.above())) ||
               isExperienceFluid(level.getFluidState(pos.below()), level.getBlockState(pos.below()));
    }

    private static boolean isExperienceFluid(FluidState fluidState, BlockState blockState) {
        if (fluidState != null && !fluidState.isEmpty()) {
            Fluid fluid = fluidState.getType();
            if (ModFluids.isExperience(fluid)) {
                return true;
            }
        }
        return blockState != null && blockState.getBlock() instanceof ExperienceFluidBlock;
    }

    private static boolean isChainBlock(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof ChainBlock) {
            return true;
        }
        // Runs for every moving entity each tick, so the ID string is only built once per block.
        Boolean cached = buildscape$chainBlocks.get(block);
        if (cached == null) {
            CommonId key = Services.PLATFORM.getBlockId(block);
            cached = key != null && "buildscape".equals(key.getNamespace()) && key.getPath().contains("chain");
            buildscape$chainBlocks.put(block, cached);
        }
        return cached;
    }
}
