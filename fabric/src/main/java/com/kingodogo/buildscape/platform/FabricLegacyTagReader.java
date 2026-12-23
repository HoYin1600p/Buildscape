package com.kingodogo.buildscape.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;

/** Reads and merges legacy persistent data tags saved under older Fabric/Forge/NeoForge keys. */
public final class FabricLegacyTagReader {
    private static final String[] LEGACY_KEYS = {"NeoForgeData", "ForgeData", "BuildscapeData"};

    private FabricLegacyTagReader() {}

    public static CompoundTag readLegacyTags(ValueInput input) {
        CompoundTag merged = null;
        for (String key : LEGACY_KEYS) {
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
}
