package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.data.FabricPersistentData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public abstract class BlockEntityDataMixin implements FabricPersistentData {
    @Unique private CompoundTag buildscape$data = new CompoundTag();
    @Override public CompoundTag buildscape$getPersistentData() { return buildscape$data; }
    // saveAdditional also feeds saveCustomOnly, which builds the client update tag of signs.
    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void buildscape$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!buildscape$data.isEmpty()) tag.put("ForgeData", buildscape$data.copy());
    }
    // As on Forge, a tag without ForgeData (a partial update tag) leaves the current data alone.
    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void buildscape$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (tag.contains("ForgeData", Tag.TAG_COMPOUND)) buildscape$data = tag.getCompound("ForgeData").copy();
    }
}
