package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.entity.CompoundTagData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Saved data outside vanilla's fixer schema must be upgraded by the mod. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class LegacyStoredDataUpgradeTest {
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
    void legacyOfferStacksKeepTheirCounts() {
        CompoundTag recipe = new CompoundTag();
        recipe.put("buy", legacyStack("minecraft:diamond", 12));
        recipe.put("buyB", legacyStack("minecraft:air", 0));
        recipe.put("sell", legacyStack("buildscape:confetti", 32));
        ListTag recipes = new ListTag();
        recipes.add(recipe);
        CompoundTag offers = new CompoundTag();
        offers.put("Recipes", recipes);
        CompoundTag entity = new CompoundTag();
        entity.put("Offers", offers);

        CompoundTagData.upgradeLegacyOffers(entity);

        assertEquals("minecraft:diamond", recipe.getCompound("buy").getString("id"));
        assertEquals(12, recipe.getCompound("buy").getInt("count"));
        assertEquals("buildscape:confetti", recipe.getCompound("sell").getString("id"));
        assertEquals(32, recipe.getCompound("sell").getInt("count"));
        assertFalse(recipe.contains("buyB"));
    }

    @Test
    void numericCustomModelDataBecomesAFloat() {
        CompoundTag components = new CompoundTag();
        components.putInt("minecraft:custom_model_data", 3);
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:stick");
        item.putInt("count", 2);
        item.put("components", components);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);

        ItemStack stack = new CompoundTagData(root, registries).getItemOrEmpty("StoredItem");

        assertEquals(2, stack.getCount());
        assertEquals(java.util.List.of(3.0F), stack.get(DataComponents.CUSTOM_MODEL_DATA).floats());
    }

    @Test
    void adapterStoredItemsUpgradeNumericCustomModelData() {
        CompoundTag components = new CompoundTag();
        components.putInt("minecraft:custom_model_data", 3);
        CompoundTag item = new CompoundTag();
        item.putByte("Slot", (byte) 0);
        item.putString("id", "minecraft:stick");
        item.putInt("count", 2);
        item.put("components", components);
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);

        ItemStack stack = PlatformAdapterBase.parseStoredItemNormalized(item, registries);

        assertEquals(2, stack.getCount());
        assertEquals(java.util.List.of(3.0F), stack.get(DataComponents.CUSTOM_MODEL_DATA).floats());
    }

    private static CompoundTag numericModelDataStack(String id, int count, int modelData) {
        CompoundTag components = new CompoundTag();
        components.putInt("minecraft:custom_model_data", modelData);
        CompoundTag item = new CompoundTag();
        item.putString("id", id);
        item.putInt("count", count);
        item.put("components", components);
        return item;
    }

    @Test
    void containerItemsUpgradeNestedNumericCustomModelData() {
        CompoundTag slot = new CompoundTag();
        slot.putInt("slot", 0);
        slot.put("item", numericModelDataStack("minecraft:stick", 2, 5));
        ListTag container = new ListTag();
        container.add(slot);
        CompoundTag components = new CompoundTag();
        components.put("minecraft:container", container);
        CompoundTag box = new CompoundTag();
        box.putString("id", "minecraft:shulker_box");
        box.putInt("count", 1);
        box.put("components", components);
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);

        ItemStack stack = PlatformAdapterBase.parseStoredItemNormalized(box, registries);

        ItemStack held = stack.get(DataComponents.CONTAINER).nonEmptyItems().iterator().next();
        assertEquals(2, held.getCount());
        assertEquals(java.util.List.of(5.0F), held.get(DataComponents.CUSTOM_MODEL_DATA).floats());
    }

    @Test
    void modernCountOffersUpgradeNumericCustomModelData() {
        CompoundTag recipe = new CompoundTag();
        recipe.put("sell", numericModelDataStack("minecraft:stick", 2, 3));

        CompoundTagData.upgradeLegacyOffers(entityWithOffer(recipe));

        CompoundTag sell = recipe.getCompound("sell");
        assertEquals(2, sell.getInt("count"));
        assertEquals(3.0F, sell.getCompound("components").getCompound("minecraft:custom_model_data")
                .getList("floats", net.minecraft.nbt.Tag.TAG_FLOAT).getFloat(0));
    }

    @Test
    void legacyCountsOfAnyNumericTypeAreKept() {
        CompoundTag intCount = legacyStack("minecraft:diamond", 0);
        intCount.putInt("Count", 64);
        CompoundTag recipe = new CompoundTag();
        recipe.put("buy", intCount);
        recipe.put("sell", legacyStack("minecraft:diamond", -128));

        CompoundTagData.upgradeLegacyOffers(entityWithOffer(recipe));

        assertEquals(64, recipe.getCompound("buy").getInt("count"));
        assertEquals(128, recipe.getCompound("sell").getInt("count"));
    }

    @Test
    void editedCountWithStaleRealCountUsesEditedCount() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        CompoundTag modern = new CompoundTag();
        modern.putString("id", "minecraft:apple");
        modern.putInt("count", 4);
        modern.putInt("RealCount", 12);
        CompoundTag modernRoot = new CompoundTag();
        modernRoot.put("StoredItem", modern);

        CompoundTag legacy = legacyStack("minecraft:apple", 4);
        legacy.putInt("RealCount", 12);
        CompoundTag legacyRoot = new CompoundTag();
        legacyRoot.put("StoredItem", legacy);

        assertEquals(4, new CompoundTagData(modernRoot, registries).getItemOrEmpty("StoredItem").getCount());
        assertEquals(4, new CompoundTagData(legacyRoot, registries).getItemOrEmpty("StoredItem").getCount());
    }

    @Test
    void legacyCountWithMatchingRealCountRestoresRealCount() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        CompoundTag item = legacyStack("minecraft:apple", 300);
        item.putInt("RealCount", 300);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);

        ItemStack stack = new CompoundTagData(root, registries).getItemOrEmpty("StoredItem");
        assertEquals(300, stack.getCount());
    }

    @Test
    void nonPositiveRealCountDoesNotOverrideValidCount() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        CompoundTag modernZero = new CompoundTag();
        modernZero.putString("id", "minecraft:apple");
        modernZero.putInt("count", 5);
        modernZero.putInt("RealCount", 0);
        CompoundTag modernZeroRoot = new CompoundTag();
        modernZeroRoot.put("StoredItem", modernZero);

        CompoundTag legacyNeg = legacyStack("minecraft:apple", 5);
        legacyNeg.putInt("RealCount", -251);
        CompoundTag legacyNegRoot = new CompoundTag();
        legacyNegRoot.put("StoredItem", legacyNeg);

        assertEquals(5, new CompoundTagData(modernZeroRoot, registries).getItemOrEmpty("StoredItem").getCount());
        assertEquals(5, new CompoundTagData(legacyNegRoot, registries).getItemOrEmpty("StoredItem").getCount());
    }

    @Test
    void oversizedRestoredStackCapsTo99OnSave() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        CompoundTag item = legacyStack("minecraft:apple", 300);
        item.putInt("RealCount", 300);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);

        ItemStack loaded = new CompoundTagData(root, registries).getItemOrEmpty("StoredItem");
        assertEquals(300, loaded.getCount());

        CompoundTag savedRoot = new CompoundTag();
        CompoundTagData writer = new CompoundTagData(savedRoot, registries);
        writer.putItem("StoredItem", loaded);
        writer.putItemList("Items", java.util.List.of(loaded));

        assertEquals(99, savedRoot.getCompound("StoredItem").getInt("count"));
        assertEquals(99, savedRoot.getCompound("StoredItem").getInt("RealCount"));
        assertEquals(99, new CompoundTagData(savedRoot, registries).getItemOrEmpty("StoredItem").getCount());
        assertEquals(99, new CompoundTagData(savedRoot, registries).getItemListOrEmpty("Items", 1).get(0).getCount());
    }

    @Test
    void unsignedLegacyByteCountWithoutRealCountLoadsAndSavesAs99() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        CompoundTag item = legacyStack("minecraft:apple", -128);
        CompoundTag root = new CompoundTag();
        root.put("StoredItem", item);

        ItemStack loaded = new CompoundTagData(root, registries).getItemOrEmpty("StoredItem");
        assertEquals(99, loaded.getCount());

        CompoundTag savedRoot = new CompoundTag();
        new CompoundTagData(savedRoot, registries).putItem("StoredItem", loaded);
        assertEquals(99, savedRoot.getCompound("StoredItem").getInt("count"));
        assertEquals(99, savedRoot.getCompound("StoredItem").getInt("RealCount"));
        assertEquals(99, new CompoundTagData(savedRoot, registries).getItemOrEmpty("StoredItem").getCount());
    }

    private static CompoundTag entityWithOffer(CompoundTag recipe) {
        ListTag recipes = new ListTag();
        recipes.add(recipe);
        CompoundTag offers = new CompoundTag();
        offers.put("Recipes", recipes);
        CompoundTag entity = new CompoundTag();
        entity.put("Offers", offers);
        return entity;
    }
}
