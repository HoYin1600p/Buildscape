package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.block.BuildersWorkbenchBlockEntity;
import com.kingodogo.buildscape.block.TrappedDecoratedPotBlockEntity;
import com.kingodogo.buildscape.cosmetic.sign.SignFrameAttachment;
import com.kingodogo.buildscape.cosmetic.sign.SignFrameType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public abstract class BlockEntityPreRemoveMixin {
    // Runs before vanilla's generic container drop in preRemoveSideEffects so sign frames, trapped pot contents,
    // and workbench preview slots are handled before the block entity is removed.
    @Inject(method = "preRemoveSideEffects", at = @At("HEAD"))
    private void buildscape$preserveRemovalData(BlockPos pos, BlockState state, CallbackInfo ci) {
        BlockEntity entity = (BlockEntity) (Object) this;
        if (entity instanceof SignBlockEntity sign) {
            SignFrameType frame = SignFrameAttachment.getFrame(sign);
            if (frame != SignFrameType.NONE && frame.getItem() != null && entity.getLevel() != null) {
                Containers.dropItemStack(entity.getLevel(), pos.getX() + 0.5D, pos.getY() + 0.5D,
                        pos.getZ() + 0.5D, new ItemStack(frame.getItem()));
                SignFrameAttachment.setFrame(sign, SignFrameType.NONE);
            }
        }
        // Main's onRemove released a spawn egg from a trapped pot as its mob; the generic container drop would drop the egg item.
        if (entity instanceof TrappedDecoratedPotBlockEntity pot && entity.getLevel() != null && !pot.isEmpty()) {
            pot.dropContents(entity.getLevel(), pos);
            pot.setStoredItem(ItemStack.EMPTY, false);
        }
        // The workbench keeps generated preview stacks in its Container slots; vanilla's generic container drop
        // would give every one of them away, so clear them and let only the player's own items drop.
        if (entity instanceof BuildersWorkbenchBlockEntity workbench) {
            workbench.clearGeneratedResults();
        }
    }
}
