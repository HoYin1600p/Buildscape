package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.event.ModCommonEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockPlacementMixin {
    // A locked reward fails here, before anything is placed or the stack shrinks, so the player keeps the
    // exact stack. shouldBlockPlacement resends the inventory; resend the blocks a client may have predicted.
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void buildscape$guardLockedReward(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Level level = context.getLevel();
        if (level.isClientSide() || !context.canPlace()) return;
        BlockPos pos = context.getClickedPos();
        BlockState state = ((BlockItem) (Object) this).getBlock().defaultBlockState();
        if (ModCommonEvents.shouldBlockPlacement(level, pos, state, context.getPlayer())) {
            for (BlockPos target : new BlockPos[] {pos, pos.above()}) {
                // pos.above() can be past the build ceiling; resending it there would crash the chunk update.
                if (level.isOutsideBuildHeight(target)) continue;
                BlockState current = level.getBlockState(target);
                level.sendBlockUpdated(target, current, current, Block.UPDATE_ALL);
            }
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Redirect(method = "place", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void buildscape$placed(Block block, Level level, BlockPos pos, BlockState state,
                                  LivingEntity placer, ItemStack stack) {
        block.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            ModCommonEvents.onBlockPlaced(level, pos, level.getBlockState(pos),
                    placer instanceof Player player ? player : null);
        }
    }
}

