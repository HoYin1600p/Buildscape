package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.data.LegacyPersistentData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Worlds saved by Fabric 1.21.x and older stored the mod's entity data under ForgeData; 26.x uses an attachment. */
@Mixin(Entity.class)
public abstract class EntityLegacyDataMixin implements LegacyPersistentData {
    @Unique private CompoundTag buildscape$legacyData;

    @Override
    public CompoundTag buildscape$takeLegacyPersistentData() {
        CompoundTag legacy = buildscape$legacyData;
        buildscape$legacyData = null;
        return legacy;
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void buildscape$captureLegacyData(ValueInput input, CallbackInfo ci) {
        buildscape$legacyData = input.read("ForgeData", CompoundTag.CODEC).orElse(null);
    }
}
