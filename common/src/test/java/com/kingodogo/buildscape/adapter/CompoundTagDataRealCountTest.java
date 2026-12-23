package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.entity.CompoundTagData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Validates RealCount handling when reading stored item stacks in 1.20.6. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class CompoundTagDataRealCountTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static CompoundTagData data(CompoundTag tag) {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        return new CompoundTagData(tag, registries);
    }

    private static CompoundTag legacyStack(String id, int count) {
        CompoundTag item = new CompoundTag();
        item.putString("id", id);
        item.putByte("Count", (byte) count);
        return item;
    }

    private static CompoundTag modernStack(String id, int count) {
        CompoundTag item = new CompoundTag();
        item.putString("id", id);
        item.putInt("count", count);
        return item;
    }

    @Test
    void editedCountWithStaleRealCountUsesEditedCount() {
        CompoundTag modern = modernStack("minecraft:apple", 4);
        modern.putInt("RealCount", 12);
        CompoundTag modernRoot = new CompoundTag();
        modernRoot.put("StoredItem", modern);

        CompoundTag legacy = legacyStack("minecraft:apple", 4);
        legacy.putInt("RealCount", 12);
        CompoundTag legacyRoot = new CompoundTag();
        legacyRoot.put("StoredItem", legacy);

        ItemStack modernResult = data(modernRoot).getItemOrEmpty("StoredItem");
        assertTrue(modernResult.is(Items.APPLE));
        assertEquals(4, modernResult.getCount());

        ItemStack legacyResult = data(legacyRoot).getItemOrEmpty("StoredItem");
        assertTrue(legacyResult.is(Items.APPLE));
        assertEquals(4, legacyResult.getCount());
    }

    @Test
    void legacyCountWithMatchingRealCountRestoresRealCount() {
        CompoundTag item = legacyStack("minecraft:apple", 300);
        item.putInt("RealCount", 300);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);

        ItemStack stack = data(root).getItemOrEmpty("StoredItem");
        assertTrue(stack.is(Items.APPLE));
        assertEquals(300, stack.getCount());
    }

    @Test
    void nonPositiveRealCountDoesNotOverrideValidCount() {
        CompoundTag modernZero = modernStack("minecraft:apple", 5);
        modernZero.putInt("RealCount", 0);
        CompoundTag modernZeroRoot = new CompoundTag();
        modernZeroRoot.put("StoredItem", modernZero);

        CompoundTag legacyNeg = legacyStack("minecraft:apple", 5);
        legacyNeg.putInt("RealCount", -251);
        CompoundTag legacyNegRoot = new CompoundTag();
        legacyNegRoot.put("StoredItem", legacyNeg);

        assertEquals(5, data(modernZeroRoot).getItemOrEmpty("StoredItem").getCount());
        assertEquals(5, data(legacyNegRoot).getItemOrEmpty("StoredItem").getCount());
    }
}
