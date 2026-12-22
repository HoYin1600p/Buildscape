package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.TestBootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class LegacyItemStackUpgradeTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }

    @Test
    void upgrades1204CountTagStack() {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("id", "minecraft:diamond_sword");
        legacy.putByte("Count", (byte) 1);
        CompoundTag tag = new CompoundTag();
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Old Blade\"}");
        tag.put("display", display);
        legacy.put("tag", tag);

        assertEquals(3465, ValueInputData.detectLegacyStackVersion(legacy));
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag upgraded = ValueInputData.upgradeStackTag(legacy, current);
        assertEquals("minecraft:diamond_sword", upgraded.getStringOr("id", ""));
        assertEquals(1, upgraded.getIntOr("count", 0));
        assertFalse(upgraded.contains("Count"));
        assertFalse(upgraded.contains("tag"));
    }

    @Test
    void upgrades1214LegacyComponentStructures() {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:leather_chestplate");
        stack.putInt("count", 1);
        CompoundTag components = new CompoundTag();
        CompoundTag ench = new CompoundTag();
        CompoundTag levels = new CompoundTag();
        levels.putInt("minecraft:unbreaking", 3);
        ench.put("levels", levels);
        components.put("minecraft:enchantments", ench);
        CompoundTag dyed = new CompoundTag();
        dyed.putInt("rgb", 0xFF0000);
        components.put("minecraft:dyed_color", dyed);
        components.putString("minecraft:custom_name", "{\"text\":\"Sword\"}");
        stack.put("components", components);

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(stack));
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, current);
        CompoundTag upgradedComponents = upgraded.getCompound("components").orElseThrow();
        CompoundTag upgradedEnch = upgradedComponents.getCompound("minecraft:enchantments").orElseThrow();
        assertFalse(upgradedEnch.contains("levels"));
        assertEquals(3, upgradedEnch.getIntOr("minecraft:unbreaking", 0));
        assertEquals(0xFF0000, upgradedComponents.getIntOr("minecraft:dyed_color", 0));
        var name = upgradedComponents.get("minecraft:custom_name");
        assertNotNull(name);
        assertFalse(name instanceof StringTag s && s.value().startsWith("{"),
                "JSON custom_name should be unflattened: " + name);
    }

    @Test
    void renamesChainToIronChainAndSkipsModernStacks() {
        CompoundTag chain = new CompoundTag();
        chain.putString("id", "minecraft:chain");
        chain.putInt("count", 4);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(chain));
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag upgraded = ValueInputData.upgradeStackTag(chain, current);
        assertEquals("minecraft:iron_chain", upgraded.getStringOr("id", ""));
        assertEquals(4, upgraded.getIntOr("count", 0));

        CompoundTag modern = new CompoundTag();
        modern.putString("id", "minecraft:stone");
        modern.putInt("count", 1);
        assertEquals(0, ValueInputData.detectLegacyStackVersion(modern));
    }

    @Test
    void preservesModernBracketedAndQuotedCustomNames() {
        var lookup = VanillaRegistries.createLookup();
        String[] trickyNames = {"[1]", "[64]", "[]", "{}", "[Rare]", "\"Excalibur\""};
        for (String name : trickyNames) {
            assertFalse(ValueInputData.looksLikeJsonTextComponent(name),
                    "Plain modern name must not be classified as JSON text component: " + name);

            ItemStack original = new ItemStack(Items.DIAMOND_SWORD);
            original.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            original.set(DataComponents.ITEM_NAME, Component.literal(name));

            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
            out.store(ItemStack.MAP_CODEC, original);
            CompoundTag saved = out.buildResult();

            assertEquals(0, ValueInputData.detectLegacyStackVersion(saved),
                    "Modern stack with name " + name + " must not trigger legacy DFU");

            var in = TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved);
            assertFalse(ValueInputData.isLegacyStack(in));
            ItemStack loaded = ValueInputData.readSavedItem(in);
            assertFalse(loaded.isEmpty(), "Loaded stack must not be empty for name " + name);
            assertEquals(name, loaded.get(DataComponents.CUSTOM_NAME).getString());
            assertEquals(name, loaded.get(DataComponents.ITEM_NAME).getString());
        }

        assertTrue(ValueInputData.looksLikeJsonTextComponent("{\"text\":\"hi\"}"));
        assertTrue(ValueInputData.looksLikeJsonTextComponent("{\"translate\":\"item.minecraft.sword\"}"));
        assertFalse(ValueInputData.looksLikeJsonTextComponent("{\"foo\":\"bar\"}"));
    }

    @Test
    void upgradesNestedShulkerLoreAndAttributeModifiers() {
        CompoundTag swordComponents = new CompoundTag();
        CompoundTag ench = new CompoundTag();
        CompoundTag levels = new CompoundTag();
        levels.putInt("minecraft:sharpness", 5);
        ench.put("levels", levels);
        swordComponents.put("minecraft:enchantments", ench);

        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf("{\"text\":\"hi\"}"));
        swordComponents.put("minecraft:lore", lore);

        CompoundTag modifier = new CompoundTag();
        modifier.putString("type", "minecraft:attack_damage");
        modifier.putString("id", "minecraft:base_attack_damage");
        modifier.putDouble("amount", 7.0);
        modifier.putString("operation", "add_value");
        modifier.putString("slot", "mainhand");
        ListTag modifiersList = new ListTag();
        modifiersList.add(modifier);
        CompoundTag attributeModifiers = new CompoundTag();
        attributeModifiers.put("modifiers", modifiersList);
        swordComponents.put("minecraft:attribute_modifiers", attributeModifiers);

        CompoundTag sword = new CompoundTag();
        sword.putString("id", "minecraft:diamond_sword");
        sword.putInt("count", 1);
        sword.put("components", swordComponents);

        CompoundTag containerEntry = new CompoundTag();
        containerEntry.putInt("slot", 0);
        containerEntry.put("item", sword);
        ListTag container = new ListTag();
        container.add(containerEntry);

        CompoundTag shulkerComponents = new CompoundTag();
        shulkerComponents.put("minecraft:container", container);
        CompoundTag shulker = new CompoundTag();
        shulker.putString("id", "minecraft:shulker_box");
        shulker.putInt("count", 1);
        shulker.put("components", shulkerComponents);

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(shulker));
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag upgraded = ValueInputData.upgradeStackTag(shulker, current);
        CompoundTag upgradedContainerEntry = (CompoundTag) upgraded.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:container").get(0);
        CompoundTag upgradedSwordComponents = upgradedContainerEntry.getCompound("item").orElseThrow()
                .getCompound("components").orElseThrow();

        CompoundTag upgradedEnch = upgradedSwordComponents.getCompound("minecraft:enchantments").orElseThrow();
        assertFalse(upgradedEnch.contains("levels"));
        assertEquals(5, upgradedEnch.getIntOr("minecraft:sharpness", 0));

        var upgradedLoreEntry = upgradedSwordComponents.getListOrEmpty("minecraft:lore").get(0);
        assertFalse(upgradedLoreEntry instanceof StringTag s && s.value().startsWith("{"),
                "JSON lore should be unflattened: " + upgradedLoreEntry);
        assertTrue(upgradedSwordComponents.get("minecraft:attribute_modifiers") instanceof ListTag,
                "attribute_modifiers should be upgraded to list form");

        var lookup = VanillaRegistries.createLookup();
        var shulkerInput = TagValueInput.create(ProblemReporter.DISCARDING, lookup, shulker);
        assertTrue(ValueInputData.isLegacyStack(shulkerInput));
        ItemStack loadedShulker = ValueInputData.readSavedItem(shulkerInput);
        assertFalse(loadedShulker.isEmpty());
        assertEquals(Items.SHULKER_BOX, loadedShulker.getItem());
        var containerItems = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        loadedShulker.get(DataComponents.CONTAINER).copyInto(containerItems);
        ItemStack loadedSword = containerItems.get(0);
        assertEquals(Items.DIAMOND_SWORD, loadedSword.getItem());
        assertFalse(loadedSword.get(DataComponents.LORE).lines().isEmpty());
        assertFalse(loadedSword.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().isEmpty());

        CompoundTag loreOnly = new CompoundTag();
        loreOnly.putString("id", "minecraft:stick");
        loreOnly.putInt("count", 1);
        CompoundTag loreOnlyComp = new CompoundTag();
        loreOnlyComp.put("minecraft:lore", lore.copy());
        loreOnly.put("components", loreOnlyComp);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(loreOnly));

        CompoundTag attrOnly = new CompoundTag();
        attrOnly.putString("id", "minecraft:stick");
        attrOnly.putInt("count", 1);
        CompoundTag attrOnlyComp = new CompoundTag();
        attrOnlyComp.put("minecraft:attribute_modifiers", attributeModifiers.copy());
        attrOnly.put("components", attrOnlyComp);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(attrOnly));

        CompoundTag bookOnly = new CompoundTag();
        bookOnly.putString("id", "minecraft:written_book");
        bookOnly.putInt("count", 1);
        CompoundTag bookPage = new CompoundTag();
        bookPage.putString("raw", "{\"text\":\"chapter 1\"}");
        ListTag pages = new ListTag();
        pages.add(bookPage);
        CompoundTag bookContent = new CompoundTag();
        bookContent.put("pages", pages);
        CompoundTag bookComp = new CompoundTag();
        bookComp.put("minecraft:written_book_content", bookContent);
        bookOnly.put("components", bookComp);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(bookOnly));
    }
}
