package com.kingodogo.buildscape.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores BuildScape slab and pointed-dripstone placement/survival parity for vanilla 26.4 {@code minecraft:icicle}.
 */
@Mixin(SpeleothemBlock.class)
public abstract class SpeleothemParityMixin {
    @Inject(method = "isValidSpeleothemPlacement", at = @At("RETURN"), cancellable = true)
    private void buildscape$allowIcicleSlabAndDripstoneSupport(
            LevelReader level,
            BlockPos pos,
            Direction tipDir,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (cir.getReturnValue() || !((Object) this instanceof net.minecraft.world.level.block.IcicleBlock)) {
            return;
        }
        BlockState support = level.getBlockState(pos.relative(tipDir.getOpposite()));
        if (support.getBlock() instanceof SlabBlock
                || (support.is(Blocks.POINTED_DRIPSTONE)
                    && support.getValue(SpeleothemBlock.TIP_DIRECTION) == tipDir)) {
            cir.setReturnValue(true);
        }
    }
}
