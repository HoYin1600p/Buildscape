package com.kingodogo.buildscape.mixin.neoforge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads NeoForge's legacy {@code NeoForgeData} tag without allocating an empty {@link CompoundTag}. */
@Mixin(BlockEntity.class)
public interface BlockEntityLegacyDataAccessor {
    @Accessor("customPersistentData")
    CompoundTag buildscape$getRawPersistentData();
}
