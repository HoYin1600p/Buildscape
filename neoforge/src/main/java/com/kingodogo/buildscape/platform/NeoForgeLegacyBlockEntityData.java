package com.kingodogo.buildscape.platform;

import net.minecraft.nbt.CompoundTag;

/** Block entities that remember legacy ForgeData or BuildscapeData tags read on load for one-time migration. */
public interface NeoForgeLegacyBlockEntityData {
    CompoundTag buildscape$takeLegacyPersistentData();

    CompoundTag buildscape$peekLegacyPersistentData();
}
