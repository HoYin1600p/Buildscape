package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.entity.CompoundTagData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Validates RealCount handling when reading stored item stacks in 1.20.1. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class CompoundTagDataRealCountTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static CompoundTag legacyStack(String id, int count) {
        CompoundTag item = new CompoundTag();
        item.putString("id", id);
        item.putByte("Count", (byte) count);
        return item;
    }

    @Test
    void editedCountWithStaleRealCountUsesEditedCount() {
        CompoundTag item = legacyStack("minecraft:apple", 4);
        item.putInt("RealCount", 12);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);

        ItemStack stack = new CompoundTagData(root).getItemOrEmpty("StoredItem");
        assertTrue(stack.is(Items.APPLE));
        assertEquals(4, stack.getCount());
    }

    @Test
    void legacyCountWithMatchingRealCountRestoresRealCount() {
        CompoundTag item = legacyStack("minecraft:apple", 300);
        item.putInt("RealCount", 300);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);

        ItemStack stack = new CompoundTagData(root).getItemOrEmpty("StoredItem");
        assertTrue(stack.is(Items.APPLE));
        assertEquals(300, stack.getCount());
    }

    @Test
    void nonPositiveRealCountDoesNotOverrideValidCount() {
        CompoundTag zeroItem = legacyStack("minecraft:apple", 5);
        zeroItem.putInt("RealCount", 0);
        CompoundTag zeroRoot = new CompoundTag();
        zeroRoot.put("StoredItem", zeroItem);

        CompoundTag negItem = legacyStack("minecraft:apple", 5);
        negItem.putInt("RealCount", -251);
        CompoundTag negRoot = new CompoundTag();
        negRoot.put("StoredItem", negItem);

        assertEquals(5, new CompoundTagData(zeroRoot).getItemOrEmpty("StoredItem").getCount());
        assertEquals(5, new CompoundTagData(negRoot).getItemOrEmpty("StoredItem").getCount());
    }
}
