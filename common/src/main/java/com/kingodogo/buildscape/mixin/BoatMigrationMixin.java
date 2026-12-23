package com.kingodogo.buildscape.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Boat.class)
public abstract class BoatMigrationMixin {
    // The removed buildscape:mangrove_boat ID aliases to minecraft:boat, which would otherwise not load as mangrove.
    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void buildscape$restoreMangroveVariant(CompoundTag tag, CallbackInfo ci) {
        if ("buildscape:mangrove_boat".equals(tag.getString("id"))) {
            ((Boat) (Object) this).setVariant(Boat.Type.MANGROVE);
        }
    }
}
