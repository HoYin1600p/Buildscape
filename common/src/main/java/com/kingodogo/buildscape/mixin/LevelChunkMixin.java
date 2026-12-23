package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.block.GlassJarBlock;
import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import com.kingodogo.buildscape.block.PillarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
    // Main's onRemove ran for every replacement, including the setblock command. 26.2 only calls
    // preRemoveSideEffects/affectNeighborsAfterRemoval when side effects are allowed (the command passes
    // flag 256), and removes the block entity before affectNeighborsAfterRemoval, so hollow logs, pipes
    // and pillars run their removal here while their block entity data is still readable.
    @Inject(method = "setBlockState", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/chunk/LevelChunk;removeBlockEntity(Lnet/minecraft/core/BlockPos;)V"))
    private void buildscape$hollowRemoved(BlockPos pos, BlockState newState, int flags, CallbackInfoReturnable<BlockState> cir) {
        LevelChunk chunk = (LevelChunk) (Object) this;
        if (chunk.getLevel().isClientSide()) {
            return;
        }
        BlockEntity entity = chunk.getBlockEntity(pos);
        if (entity == null) {
            return;
        }
        BlockState oldState = entity.getBlockState();
        if (oldState.getBlock() instanceof HollowLogBlock log) {
            log.onBlockRemoved(chunk.getLevel(), pos, oldState);
        } else if (oldState.getBlock() instanceof HollowPipeBlock pipe) {
            pipe.onBlockRemoved(chunk.getLevel(), pos, oldState);
        } else if (!oldState.is(newState.getBlock()) && oldState.getBlock() instanceof PillarBlock pillar) {
            pillar.onBlockRemoved(chunk.getLevel(), pos, oldState);
        } else if (!oldState.is(newState.getBlock()) && oldState.getBlock() instanceof GlassJarBlock jar) {
            // The jar is not a Container, so the generic container drop skips its food and liquid.
            jar.onBlockRemoved(chunk.getLevel(), pos, oldState);
        }
    }
}
