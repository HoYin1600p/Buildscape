package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores BuildScape pickaxe base-plate toggling on vanilla 26.4 {@code minecraft:icicle}.
 */
@Mixin(BlockBehaviour.class)
public abstract class IcicleBlockUseMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void buildscape$toggleIcicleAttached(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!state.is(Blocks.ICICLE)) {
            return;
        }
        if (player.mayBuild() && !player.isShiftKeyDown() && stack.is(ItemTags.PICKAXES)) {
            Direction tipDir = state.getValue(SpeleothemBlock.TIP_DIRECTION);
            BlockPos supportPos = pos.relative(tipDir.getOpposite());
            BlockState support = level.getBlockState(supportPos);
            boolean canToggle = state.getValue(BlockStateProperties.ATTACHED)
                    || (!support.is(Blocks.ICICLE)
                        && !support.is(Blocks.POINTED_DRIPSTONE)
                        && support.isFaceSturdy(level, supportPos, tipDir));
            if (canToggle) {
                if (!level.isClientSide()) {
                    level.setBlock(pos, state.cycle(BlockStateProperties.ATTACHED), 3);
                    Services.PLATFORM.playBlockSound(level, pos, new CommonId("minecraft", "block.glass.hit"));
                    if (!player.getAbilities().instabuild) {
                        Services.PLATFORM.hurtAndBreak(stack, 1, player, hand);
                    }
                }
                cir.setReturnValue(Services.PLATFORM.sidedSuccess(level.isClientSide()));
            }
        }
    }
}
