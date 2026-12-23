package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.IcicleBlockStateMigration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Migrates legacy {@code buildscape:icicle[sideless=true]} NBT blockstates read via {@link NbtUtils#readBlockState}. */
@Mixin(NbtUtils.class)
public abstract class NbtUtilsBlockStateMigrationMixin {
    @ModifyVariable(method = "readBlockState", at = @At("HEAD"), argsOnly = true)
    private static CompoundTag buildscape$normalizeIcicleState(CompoundTag stateTag) {
        return IcicleBlockStateMigration.normalizeCompoundTag(stateTag);
    }
}
