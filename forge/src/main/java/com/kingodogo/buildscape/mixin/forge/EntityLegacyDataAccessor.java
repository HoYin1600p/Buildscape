package com.kingodogo.buildscape.mixin.forge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads Forge's {@code ForgeData} tag without allocating an empty {@link CompoundTag}. */
@Mixin(Entity.class)
public interface EntityLegacyDataAccessor {
    @Accessor("persistentData")
    CompoundTag buildscape$getRawPersistentData();
}
