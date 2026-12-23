package com.kingodogo.buildscape.platform;

import net.minecraft.nbt.CompoundTag;

/** Entities that remember legacy ForgeData or BuildscapeData tags read on load for one-time migration. */
public interface NeoForgeLegacyEntityData {
    CompoundTag buildscape$getLegacyEntityData();

    void buildscape$clearLegacyEntityData();
}
