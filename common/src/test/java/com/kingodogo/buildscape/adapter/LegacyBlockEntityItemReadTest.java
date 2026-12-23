package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.entity.CompoundTagData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Items saved inside mod block entities before 1.20.5 ({id, Count, tag}) must go through the item data fixer. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class LegacyBlockEntityItemReadTest {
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
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Legacy\"}");
        CompoundTag tag = new CompoundTag();
        tag.put("display", display);
        item.put("tag", tag);
        return item;
    }

    @Test
    void legacyStackKeepsItsCountAndItemData() {
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", legacyStack("minecraft:apple", 5));
        ItemStack stack = data(root).getItemOrEmpty("StoredItem");
        assertTrue(stack.is(Items.APPLE));
        assertEquals(5, stack.getCount());
        assertTrue(stack.has(DataComponents.CUSTOM_NAME), "the legacy display.Name tag becomes a custom name");
    }

    @Test
    void legacyStacksInAListKeepTheirSlotAndCount() {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        CompoundTag entry = legacyStack("minecraft:bread", 3);
        entry.putByte("Slot", (byte) 2);
        list.add(entry);
        CompoundTag root = new CompoundTag();
        root.put("Items", list);
        var items = data(root).getItemListOrEmpty("Items", 4);
        assertTrue(items.get(2).is(Items.BREAD));
        assertEquals(3, items.get(2).getCount());
        assertTrue(items.get(0).isEmpty());
    }

    @Test
    void goatHornFromThe120xKeepsItsInstrument() {
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:goat_horn");
        item.putByte("Count", (byte) 1);
        CompoundTag tag = new CompoundTag();
        tag.putString("instrument", "minecraft:sing_goat_horn");
        item.put("tag", tag);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);
        ItemStack stack = data(root).getItemOrEmpty("StoredItem");
        assertTrue(stack.is(Items.GOAT_HORN));
        var instrument = stack.get(DataComponents.INSTRUMENT);
        assertTrue(instrument != null && instrument.is(net.minecraft.world.item.Instruments.SING_GOAT_HORN),
                "a 1.20.x horn must not be turned into a ponder horn");
    }

    @Test
    void currentFormatStacksStillRoundTrip() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        CompoundTag root = new CompoundTag();
        new CompoundTagData(root, registries).putItem("StoredItem", new ItemStack(Items.CARROT, 7));
        ItemStack stack = data(root).getItemOrEmpty("StoredItem");
        assertTrue(stack.is(Items.CARROT));
        assertEquals(7, stack.getCount());
    }

    @Test
    void editedCountWithStaleRealCountUsesEditedCount() {
        CompoundTag modern = new CompoundTag();
        modern.putString("id", "minecraft:apple");
        modern.putInt("count", 4);
        modern.putInt("RealCount", 12);
        CompoundTag modernRoot = new CompoundTag();
        modernRoot.put("StoredItem", modern);

        CompoundTag legacy = new CompoundTag();
        legacy.putString("id", "minecraft:apple");
        legacy.putByte("Count", (byte) 4);
        legacy.putInt("RealCount", 12);
        CompoundTag legacyRoot = new CompoundTag();
        legacyRoot.put("StoredItem", legacy);

        assertEquals(4, data(modernRoot).getItemOrEmpty("StoredItem").getCount());
        assertEquals(4, data(legacyRoot).getItemOrEmpty("StoredItem").getCount());
    }

    @Test
    void legacyCountWithMatchingRealCountRestoresRealCount() {
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:apple");
        item.putByte("Count", (byte) 300);
        item.putInt("RealCount", 300);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);

        ItemStack stack = data(root).getItemOrEmpty("StoredItem");
        assertTrue(stack.is(Items.APPLE));
        assertEquals(300, stack.getCount());
    }

    @Test
    void nonPositiveRealCountDoesNotOverrideValidCount() {
        CompoundTag modernZero = new CompoundTag();
        modernZero.putString("id", "minecraft:apple");
        modernZero.putInt("count", 5);
        modernZero.putInt("RealCount", 0);
        CompoundTag modernZeroRoot = new CompoundTag();
        modernZeroRoot.put("StoredItem", modernZero);

        CompoundTag legacyNeg = new CompoundTag();
        legacyNeg.putString("id", "minecraft:apple");
        legacyNeg.putByte("Count", (byte) 5);
        legacyNeg.putInt("RealCount", -251);
        CompoundTag legacyNegRoot = new CompoundTag();
        legacyNegRoot.put("StoredItem", legacyNeg);

        assertEquals(5, data(modernZeroRoot).getItemOrEmpty("StoredItem").getCount());
        assertEquals(5, data(legacyNegRoot).getItemOrEmpty("StoredItem").getCount());
    }
}
