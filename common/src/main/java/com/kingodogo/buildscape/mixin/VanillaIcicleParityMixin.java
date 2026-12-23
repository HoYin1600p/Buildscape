package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.block.IcicleCauldronBlock;
import com.kingodogo.buildscape.block.IcicleCauldronBlockEntity;
import com.kingodogo.buildscape.block.ModBlocks;
import com.kingodogo.buildscape.block.PackedIcicleBlock;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores BuildScape custom icicle mechanics on vanilla 26.4 {@code minecraft:icicle}:
 * growth under {@code buildscape:icicle_block} and packed icicle cauldron creation.
 */
@Mixin(net.minecraft.world.level.block.IcicleBlock.class)
public abstract class VanillaIcicleParityMixin extends SpeleothemBlock {
    protected VanillaIcicleParityMixin(BlockState defaultState, Properties properties) {
        super(defaultState, properties);
    }

    @Shadow
    private boolean wouldMelt(LevelReader level, BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(method = "canGrow", at = @At("HEAD"), cancellable = true)
    private void buildscape$allowGrowthUnderIcicleBlock(
            LevelReader level,
            BlockPos pos,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (level.getBlockState(pos.above()).getBlock() instanceof com.kingodogo.buildscape.block.IcicleBlock
                && level.getBlockState(pos.above(2)).getFluidState().is(FluidTags.WATER)
                && !this.wouldMelt(level, pos)
                && SpeleothemBlock.isStalactite(level.getBlockState(pos))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "randomTick", at = @At("TAIL"))
    private void buildscape$tryCreatePackedIcicleCauldron(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci
    ) {
        BlockState current = level.getBlockState(pos);
        if (!current.is(Blocks.ICICLE) || current.getValue(SpeleothemBlock.TIP_DIRECTION) != Direction.DOWN) {
            return;
        }
        SpeleothemThickness thickness = current.getValue(SpeleothemBlock.THICKNESS);
        if (thickness != SpeleothemThickness.TIP && thickness != SpeleothemThickness.TIP_MERGE) {
            return;
        }

        BlockPos cauldronPos = null;
        for (int step = 1; step <= 11; step++) {
            BlockPos target = pos.below(step);
            BlockState check = level.getBlockState(target);
            if (check.is(Blocks.CAULDRON) || check.getBlock() instanceof IcicleCauldronBlock) {
                cauldronPos = target;
                break;
            }
            if (!check.isAir()) {
                return;
            }
        }
        if (cauldronPos == null) {
            return;
        }

        BlockPos supportPos = pos.above();
        for (int i = 0; i < 11; i++) {
            BlockState check = level.getBlockState(supportPos);
            if (check.is(Blocks.ICICLE) && check.getValue(SpeleothemBlock.TIP_DIRECTION) == Direction.DOWN) {
                supportPos = supportPos.above();
            } else {
                break;
            }
        }

        Block supportBlock = level.getBlockState(supportPos).getBlock();
        boolean isIcicleSource = supportBlock instanceof PackedIcicleBlock
                || supportBlock == Blocks.PACKED_ICE
                || supportBlock instanceof com.kingodogo.buildscape.block.IcicleBlock
                || (ModBlocks.PACKED_ICICLE_BLOCK != null && ModBlocks.PACKED_ICICLE_BLOCK.get() != null
                    && supportBlock == ModBlocks.PACKED_ICICLE_BLOCK.get().getBlock())
                || (ModBlocks.ICICLE_BLOCK != null && ModBlocks.ICICLE_BLOCK.get() != null
                    && supportBlock == ModBlocks.ICICLE_BLOCK.get().getBlock());
        if (!isIcicleSource) {
            return;
        }
        if (!level.getBlockState(supportPos.above()).getFluidState().is(FluidTags.WATER)) {
            return;
        }

        if (random.nextInt(10) != 0) {
            return;
        }

        BlockState cauldronState = level.getBlockState(cauldronPos);
        if (cauldronState.is(Blocks.CAULDRON)) {
            Block icicleCauldron = ModBlocks.ICICLE_CAULDRON != null && ModBlocks.ICICLE_CAULDRON.get() != null
                    ? ModBlocks.ICICLE_CAULDRON.get().getBlock()
                    : null;
            if (icicleCauldron != null) {
                level.setBlock(cauldronPos, icicleCauldron.defaultBlockState(), 3);
            }
        }

        BlockEntity blockEntity = level.getBlockEntity(cauldronPos);
        if (blockEntity instanceof IcicleCauldronBlockEntity cauldron && cauldron.isEmpty()) {
            Item packedItem = Services.PLATFORM.getItem(new CommonId("buildscape", "packed_icicle_block"));
            if (packedItem != null && packedItem != Items.AIR) {
                cauldron.setStoredIcicle(new ItemStack(packedItem, 1));
                Services.PLATFORM.playBlockSound(level, cauldronPos,
                        new CommonId("minecraft", "block.pointed_dripstone.drip_water_into_cauldron"));
            }
        }
    }
}
