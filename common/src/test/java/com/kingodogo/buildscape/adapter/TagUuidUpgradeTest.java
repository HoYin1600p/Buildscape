package com.kingodogo.buildscape.adapter;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TagUuidUpgradeTest {
    @Test
    void readsLegacyIntArrayAndStringUuidsIdentically() {
        UUID expected = UUID.fromString("12f08421-241d-4500-808a-71fce7f9573e");

        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putIntArray("Owner", UUIDUtil.uuidToIntArray(expected));
        assertTrue(PlatformAdapterBase.hasTagUuidValue(legacyTag, "Owner"));
        assertEquals(expected, PlatformAdapterBase.getTagUuidValue(legacyTag, "Owner"));

        CompoundTag stringTag = new CompoundTag();
        stringTag.putString("Owner", expected.toString());
        assertTrue(PlatformAdapterBase.hasTagUuidValue(stringTag, "Owner"));
        assertEquals(expected, PlatformAdapterBase.getTagUuidValue(stringTag, "Owner"));
    }

    @Test
    void rejectsInvalidEmptyMissingAndNullTagsWithoutThrowing() {
        CompoundTag invalidTag = new CompoundTag();
        invalidTag.putString("Empty", "");
        invalidTag.putString("BadString", "not-a-uuid");
        invalidTag.putIntArray("ShortArray", new int[] {1, 2, 3});
        invalidTag.putInt("WrongType", 42);

        for (String key : new String[] {"Missing", "Empty", "BadString", "ShortArray", "WrongType"}) {
            assertFalse(PlatformAdapterBase.hasTagUuidValue(invalidTag, key), "Expected false for key " + key);
            assertNull(PlatformAdapterBase.getTagUuidValue(invalidTag, key), "Expected null for key " + key);
        }

        assertFalse(PlatformAdapterBase.hasTagUuidValue(null, "Owner"));
        assertNull(PlatformAdapterBase.getTagUuidValue(null, "Owner"));
        assertFalse(PlatformAdapterBase.hasTagUuidValue(invalidTag, null));
        assertNull(PlatformAdapterBase.getTagUuidValue(invalidTag, null));
    }
}
