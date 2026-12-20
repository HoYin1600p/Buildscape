package com.kingodogo.buildscape.data;

import net.minecraft.nbt.CompoundTag;

/** Entities and block entities that remember the pre-26 ForgeData tag read from their save, for the one-time migration. */
public interface LegacyPersistentData {
    /** Returns the ForgeData tag read on load (null if none) and forgets it, so the migration runs at most once. */
    CompoundTag buildscape$takeLegacyPersistentData();
}
