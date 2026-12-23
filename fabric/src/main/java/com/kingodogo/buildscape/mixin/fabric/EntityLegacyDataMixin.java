package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.data.LegacyPersistentData;
import com.kingodogo.buildscape.platform.FabricLegacyTagReader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Worlds saved by older Fabric/Forge/NeoForge releases stored entity data under ForgeData, NeoForgeData, or BuildscapeData; 26.x uses an attachment. */
@Mixin(value = Entity.class, priority = 2000)
public abstract class EntityLegacyDataMixin implements LegacyPersistentData {
    @Unique private CompoundTag buildscape$legacyData;

    @Override
    public CompoundTag buildscape$takeLegacyPersistentData() {
        CompoundTag legacy = buildscape$legacyData;
        buildscape$legacyData = null;
        return legacy;
    }

    @Override
    public CompoundTag buildscape$peekLegacyPersistentData() {
        return buildscape$legacyData;
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void buildscape$captureLegacyData(ValueInput input, CallbackInfo ci) {
        buildscape$legacyData = FabricLegacyTagReader.readLegacyTags(input);
    }

    // Copy the legacy tag into the attachment now, so an owner saved or unloaded before any read keeps its data.
    @Inject(method = "load", at = @At("TAIL"))
    private void buildscape$migrateLegacyData(ValueInput input, CallbackInfo ci) {
        if (buildscape$legacyData != null && !((Entity) (Object) this).level().isClientSide()) {
            com.kingodogo.buildscape.data.PersistentData.get(this);
        }
    }
}
