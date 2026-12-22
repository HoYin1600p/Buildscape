package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.RemovedBlockEntityMigration;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntity.class)
public abstract class LegacyBlockEntityMigrationMixin {
    @Inject(method = "loadStatic", at = @At("HEAD"), cancellable = true)
    private static void buildscape$migrateRemovedType(BlockPos pos, BlockState state, CompoundTag tag,
            CallbackInfoReturnable<BlockEntity> callback) {
        RemovedBlockEntityMigration.load(pos, state, tag, null, callback::setReturnValue);
    }
}
