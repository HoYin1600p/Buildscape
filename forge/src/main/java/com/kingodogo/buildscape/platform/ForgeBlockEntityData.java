package com.kingodogo.buildscape.platform;

import net.minecraft.nbt.CompoundTag;

public interface ForgeBlockEntityData {
    CompoundTag buildscape$getPersistentData();

    default CompoundTag buildscape$peekPersistentData() {
        return null;
    }
}
