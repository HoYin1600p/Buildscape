package com.kingodogo.buildscape.mixin.forge;

import com.kingodogo.buildscape.platform.ForgeBlockEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Retains custom block-entity data through the 26.2 value serialization API. */
@Mixin(BlockEntity.class)
public abstract class BlockEntityDataMixin implements ForgeBlockEntityData {
    @Unique private CompoundTag buildscape$persistentData;

    @Override public CompoundTag buildscape$getPersistentData() {
        if (buildscape$persistentData == null) buildscape$persistentData = new CompoundTag();
        return buildscape$persistentData;
    }

    @Override public CompoundTag buildscape$peekPersistentData() {
        return buildscape$persistentData != null && !buildscape$persistentData.isEmpty() ? buildscape$persistentData : null;
    }

    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void buildscape$loadPersistentData(ValueInput input, CallbackInfo ci) {
        var buildscapeOpt = input.read("BuildscapeData", CompoundTag.CODEC);
        var forgeOpt = input.read("ForgeData", CompoundTag.CODEC);
        var neoforgeOpt = input.read("NeoForgeData", CompoundTag.CODEC);
        if (buildscapeOpt.isEmpty() && forgeOpt.isEmpty() && neoforgeOpt.isEmpty()) {
            return;
        }
        CompoundTag merged = buildscapeOpt.map(CompoundTag::copy).orElseGet(CompoundTag::new);
        buildscape$mergeMissing(merged, forgeOpt.orElse(null));
        buildscape$mergeMissing(merged, neoforgeOpt.orElse(null));
        buildscape$persistentData = merged;
    }

    @Unique
    private static void buildscape$mergeMissing(CompoundTag target, CompoundTag source) {
        if (source == null) return;
        for (String key : source.keySet()) {
            var value = source.get(key);
            if (value == null) continue;
            if (!target.contains(key)) {
                target.put(key, value.copy());
            } else if (target.get(key) instanceof CompoundTag targetCompound
                    && value instanceof CompoundTag sourceCompound) {
                buildscape$mergeMissing(targetCompound, sourceCompound);
            }
        }
    }

    @Inject(method = "saveAdditional", at = @At("HEAD"))
    private void buildscape$savePersistentData(ValueOutput output, CallbackInfo ci) {
        if (buildscape$persistentData != null) {
            output.store("BuildscapeData", CompoundTag.CODEC, buildscape$persistentData.copy());
        }
    }
}
