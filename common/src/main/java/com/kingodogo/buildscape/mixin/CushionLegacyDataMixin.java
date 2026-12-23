package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.CushionEntityMigration;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reads legacy BuildScape cushion NBT directly into vanilla {@link Cushion} entities. */
@Mixin(Cushion.class)
public abstract class CushionLegacyDataMixin {
    @Inject(method = "readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V", at = @At("HEAD"), cancellable = true)
    private void buildscape$migrateLegacyCushion(ValueInput input, CallbackInfo ci) {
        if (CushionEntityMigration.migrateLegacySaveData((Cushion) (Object) this, input)) {
            ci.cancel();
        }
    }
}
