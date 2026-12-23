package com.kingodogo.buildscape.data;

import com.kingodogo.buildscape.adapter.PlatformAdapterBase;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PersistentDataTest {
    @Test
    void playerCountersCooldownAndHomemakerIdSurviveDiskFormatRoundTrip() throws Exception {
        CompoundTag data = new CompoundTag();
        data.putInt("BS_Stat_PillarsInteracted", 69);
        data.putLong("WanderingHomemakerCooldownRealTime", 1_800_000_000_000L);
        data.putString("WanderingHomemakerUUID", "12f08421-241d-4500-808a-71fce7f9573e");
        data.putBoolean("HasEnteredBuildscape", true);
        CompoundTag restored = roundTrip(data);
        assertEquals(data, restored);
        assertNotSame(data, restored);
        restored.putInt("BS_Stat_PillarsInteracted", 70);
        assertEquals(69, data.getInt("BS_Stat_PillarsInteracted").orElseThrow());
    }

    @Test
    void frameAndSignTagsIncludingArbitraryNestedDataSurviveRoundTrip() throws Exception {
        CompoundTag data = new CompoundTag();
        data.putString("BuildScapeFrameId", "mangrove_42");
        data.putString("BuildScapeParticlePattern", "spiral");
        data.putString("BuildscapeSignFrame", "copper");
        ListTag colors = new ListTag();
        colors.add(StringTag.valueOf("#ABCDEF"));
        CompoundTag nested = new CompoundTag();
        nested.put("colors", colors);
        nested.putIntArray("positions", new int[] {1, 2, 3});
        data.put("extension", nested);
        CompoundTag restored = roundTrip(data);
        assertEquals(data, restored);
        assertNotSame(nested, restored.getCompound("extension").orElseThrow());
        restored.getCompound("extension").orElseThrow().getList("colors").orElseThrow().clear();
        assertEquals(1, colors.size());
    }

    @Test
    void deletedKeysStayDeletedAndEmptyOwnersRemainEmpty() throws Exception {
        CompoundTag data = new CompoundTag();
        data.putString("BuildscapeSignFrame", "copper");
        data.remove("BuildscapeSignFrame");
        assertTrue(roundTrip(data).isEmpty());
    }

    @Test
    void fabricCodecRestoresIndependentMutableOwners() {
        CompoundTag source = new CompoundTag();
        CompoundTag child = new CompoundTag();
        child.putInt("count", 1);
        source.put("milestones", child);
        var encoded = PersistentData.CODEC.encodeStart(NbtOps.INSTANCE, source).getOrThrow();
        CompoundTag first = PersistentData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        CompoundTag second = PersistentData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        first.getCompound("milestones").orElseThrow().putInt("count", 2);
        assertEquals(1, second.getCompound("milestones").orElseThrow().getInt("count").orElseThrow());
        assertEquals(1, child.getInt("count").orElseThrow());
    }

    @Test
    void tagUuidHelpersReadLegacyIntArrayAndStringAndRejectInvalidValues() {
        UUID expected = UUID.fromString("12f08421-241d-4500-808a-71fce7f9573e");

        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putIntArray("Owner", UUIDUtil.uuidToIntArray(expected));
        assertTrue(PlatformAdapterBase.hasTagUuidValue(legacyTag, "Owner"));
        assertEquals(expected, PlatformAdapterBase.getTagUuidValue(legacyTag, "Owner"));

        CompoundTag stringTag = new CompoundTag();
        stringTag.putString("Owner", expected.toString());
        assertTrue(PlatformAdapterBase.hasTagUuidValue(stringTag, "Owner"));
        assertEquals(expected, PlatformAdapterBase.getTagUuidValue(stringTag, "Owner"));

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
        assertFalse(PlatformAdapterBase.hasTagUuidValue(stringTag, null));
        assertNull(PlatformAdapterBase.getTagUuidValue(stringTag, null));
    }

    private static CompoundTag roundTrip(CompoundTag data) throws Exception {
        CompoundTag encoded = (CompoundTag) PersistentData.MAP_CODEC.codec().encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NbtIo.write(encoded, new DataOutputStream(bytes));
        CompoundTag saved = NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assertNotNull(saved);
        return PersistentData.MAP_CODEC.codec().parse(NbtOps.INSTANCE, saved).getOrThrow();
    }
}
