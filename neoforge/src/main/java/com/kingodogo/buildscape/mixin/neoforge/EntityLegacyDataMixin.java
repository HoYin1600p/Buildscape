package com.kingodogo.buildscape.mixin.neoforge;

import com.kingodogo.buildscape.platform.NeoForgeLegacyEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Worlds upgraded from Forge 26.x or older store entity data under ForgeData or BuildscapeData. */
@Mixin(value = Entity.class, priority = 2000)
public abstract class EntityLegacyDataMixin implements NeoForgeLegacyEntityData {
    @Unique private CompoundTag buildscape$legacyEntityData;

    @Unique
    private static CompoundTag buildscape$readLegacyTags(ValueInput input) {
        CompoundTag merged = null;
        for (String key : new String[]{"ForgeData", "BuildscapeData"}) {
            CompoundTag tag = input.read(key, CompoundTag.CODEC).orElse(null);
            if (tag == null || tag.isEmpty()) continue;
            if (merged == null) {
                merged = tag.copy();
            } else {
                merged.merge(tag.copy());
            }
        }
        return merged;
    }

    @Override
    public CompoundTag buildscape$getLegacyEntityData() {
        return buildscape$legacyEntityData;
    }

    @Override
    public void buildscape$clearLegacyEntityData() {
        buildscape$legacyEntityData = null;
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void buildscape$captureLegacyData(ValueInput input, CallbackInfo ci) {
        buildscape$legacyEntityData = buildscape$readLegacyTags(input);
    }

    // Copy legacy tags into the attachment after load has restored NeoForge attachments so unloaded entities keep their data.
    @Inject(method = "load", at = @At("TAIL"))
    private void buildscape$migrateLegacyData(ValueInput input, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (buildscape$legacyEntityData != null && !buildscape$legacyEntityData.isEmpty()
                && !self.level().isClientSide()) {
            com.kingodogo.buildscape.data.PersistentData.get(self);
            buildscape$legacyEntityData = null;
        }
    }
}
