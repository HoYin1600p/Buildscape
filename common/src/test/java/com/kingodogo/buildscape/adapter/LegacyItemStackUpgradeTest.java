package com.kingodogo.buildscape.adapter;

import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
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
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (DataComponentInitializers.PendingComponents<?> pending
                : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())) {
            pending.apply();
        }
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
        var lookup = VanillaRegistries.createWorldLookup();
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
            // Stamp current DataVersion to represent a modern 26.x save.
            saved.putInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());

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

        var lookup = VanillaRegistries.createWorldLookup();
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

    @Test
    void upgradesCountBasedLegacyItemNestedInsideModernContainerWithoutDowngradingParent() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag legacySword = new CompoundTag();
        legacySword.putString("id", "minecraft:diamond_sword");
        legacySword.putByte("Count", (byte) 1);
        CompoundTag tag = new CompoundTag();
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Old Blade\"}");
        tag.put("display", display);
        legacySword.put("tag", tag);

        CompoundTag containerEntry = new CompoundTag();
        containerEntry.putInt("slot", 0);
        containerEntry.put("item", legacySword);
        ListTag container = new ListTag();
        container.add(containerEntry);

        String literalBoxName = "{\"text\":\"literal box\"}";
        CompoundTag shulkerComponents = new CompoundTag();
        shulkerComponents.putString("minecraft:custom_name", literalBoxName);
        shulkerComponents.put("minecraft:container", container);

        CompoundTag shulker = new CompoundTag();
        shulker.putString("id", "minecraft:shulker_box");
        shulker.putInt("count", 1);
        shulker.putInt("DataVersion", current);
        shulker.put("components", shulkerComponents);

        assertTrue(ValueInputData.detectLegacyStackVersion(shulker) > 0);
        CompoundTag upgraded = ValueInputData.upgradeStackTag(shulker, current);
        assertEquals(literalBoxName, upgraded.getCompound("components").orElseThrow()
                .getStringOr("minecraft:custom_name", ""),
                "Modern parent literal JSON-shaped name must not be rewritten");

        CompoundTag upgradedSword = ((CompoundTag) upgraded.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:container").get(0)).getCompound("item").orElseThrow();
        assertEquals("minecraft:diamond_sword", upgradedSword.getStringOr("id", ""));
        assertEquals(1, upgradedSword.getIntOr("count", 0));
        assertFalse(upgradedSword.contains("Count"));
        assertFalse(upgradedSword.contains("tag"));

        var lookup = VanillaRegistries.createWorldLookup();
        var shulkerInput = TagValueInput.create(ProblemReporter.DISCARDING, lookup, shulker);
        ItemStack loadedShulker = ValueInputData.readSavedItem(shulkerInput);
        assertEquals(Items.SHULKER_BOX, loadedShulker.getItem());
        assertEquals(literalBoxName, loadedShulker.get(DataComponents.CUSTOM_NAME).getString());
        var containerItems = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        loadedShulker.get(DataComponents.CONTAINER).copyInto(containerItems);
        ItemStack loadedSword = containerItems.get(0);
        assertEquals(Items.DIAMOND_SWORD, loadedSword.getItem());
        assertEquals("Old Blade", loadedSword.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void preservesJsonShapedLiteralTextOnModernValueOutputRoundTrip() {
        var lookup = VanillaRegistries.createWorldLookup();
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        String jsonObjLiteral = "{\"text\":\"literal\"}";
        String jsonArrLiteral = "[\"a\"]";

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal(jsonObjLiteral));
        sword.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(
                java.util.List.of(Component.literal(jsonArrLiteral), Component.literal(jsonObjLiteral))));

        CompoundTag rawBook = new CompoundTag();
        rawBook.putString("id", "minecraft:written_book");
        rawBook.putInt("count", 1);
        rawBook.putInt("DataVersion", current);
        CompoundTag page0 = new CompoundTag();
        page0.putString("raw", jsonObjLiteral);
        CompoundTag page1 = new CompoundTag();
        page1.putString("raw", jsonArrLiteral);
        ListTag pages = new ListTag();
        pages.add(page0);
        pages.add(page1);
        CompoundTag bookContent = new CompoundTag();
        CompoundTag title = new CompoundTag();
        title.putString("raw", "Notes");
        bookContent.put("title", title);
        bookContent.putString("author", "Author");
        bookContent.put("pages", pages);
        CompoundTag bookComp = new CompoundTag();
        bookComp.put("minecraft:written_book_content", bookContent);
        rawBook.put("components", bookComp);

        assertEquals(0, ValueInputData.detectLegacyStackVersion(rawBook));
        ItemStack book = ValueInputData.readSavedItem(TagValueInput.create(ProblemReporter.DISCARDING, lookup, rawBook));
        assertEquals(Items.WRITTEN_BOOK, book.getItem());

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        ValueOutputData writer = new ValueOutputData(out);
        writer.putItem("Sword", sword);
        writer.putItem("Book", book);
        CompoundTag saved = out.buildResult();
        assertEquals(current, saved.getIntOr("DataVersion", 0));

        ValueInputData reader = new ValueInputData(TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved));
        ItemStack loadedSword = reader.getItemOrEmpty("Sword");
        assertEquals(jsonObjLiteral, loadedSword.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(jsonArrLiteral, loadedSword.get(DataComponents.LORE).lines().get(0).getString());
        assertEquals(jsonObjLiteral, loadedSword.get(DataComponents.LORE).lines().get(1).getString());

        ItemStack loadedBook = reader.getItemOrEmpty("Book");
        var loadedPages = loadedBook.get(DataComponents.WRITTEN_BOOK_CONTENT).pages();
        assertEquals(jsonObjLiteral, loadedPages.get(0).raw().getString());
        assertEquals(jsonArrLiteral, loadedPages.get(1).raw().getString());
    }

    @Test
    void upgradesLegacyJsonStringAndArrayTextComponentsWhenDataVersionIsLegacy() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:diamond_sword");
        stack.putInt("count", 1);
        stack.putInt("DataVersion", 4189);
        CompoundTag components = new CompoundTag();
        components.putString("minecraft:custom_name", "\"Old Blade\"");
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf("[\"\",{\"text\":\"Old Lore\"}]"));
        components.put("minecraft:lore", lore);
        stack.put("components", components);

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(stack));
        assertTrue(ValueInputData.looksLikeJsonTextComponent("[\"\",{\"text\":\"Old Lore\"}]"));
        assertFalse(ValueInputData.looksLikeJsonTextComponent("[\"a\"]"));

        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, current);
        assertNotSame(stack, upgraded);
        var lookup = VanillaRegistries.createWorldLookup();
        ItemStack loaded = ValueInputData.readSavedItem(TagValueInput.create(ProblemReporter.DISCARDING, lookup, stack));
        assertEquals(Items.DIAMOND_SWORD, loaded.getItem());
        assertEquals("Old Blade", loaded.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals("Old Lore", loaded.get(DataComponents.LORE).lines().get(0).getString());
    }

    @Test
    void upgradesUnstamped1211QuotedCustomNameViaFallbackDataVersion() {
        var lookup = VanillaRegistries.createWorldLookup();

        CompoundTag sword = new CompoundTag();
        sword.putString("id", "minecraft:diamond_sword");
        sword.putInt("count", 1);
        CompoundTag components = new CompoundTag();
        components.putString("minecraft:custom_name", "\"Old Blade\"");
        sword.put("components", components);

        CompoundTag container = new CompoundTag();
        container.put("DisplayItem", sword);

        ValueInputData reader = new ValueInputData(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, container),
                ValueInputData.PRE_26_2_ITEM_VERSION);
        ItemStack loaded = reader.getItemOrEmpty("DisplayItem");
        assertEquals(Items.DIAMOND_SWORD, loaded.getItem());
        assertEquals("Old Blade", loaded.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void upgradesNumericCustomModelDataToFloats() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:stick");
        stack.putInt("count", 1);
        CompoundTag components = new CompoundTag();
        components.putInt("minecraft:custom_model_data", 42);
        stack.put("components", components);

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(stack));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, current);
        CompoundTag cmd = upgraded.getCompound("components").orElseThrow()
                .getCompound("minecraft:custom_model_data").orElseThrow();
        ListTag floats = cmd.getListOrEmpty("floats");
        assertEquals(1, floats.size());
        assertEquals(42.0f, floats.getFloatOr(0, -1.0f));
    }

    @Test
    void upgradesGenericPrefixedAttributeModifier() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag modifier = new CompoundTag();
        modifier.putString("type", "minecraft:generic.attack_damage");
        modifier.putString("id", "minecraft:base_attack_damage");
        modifier.putDouble("amount", 9.0);
        modifier.putString("operation", "add_value");
        modifier.putString("slot", "mainhand");
        ListTag modifiersList = new ListTag();
        modifiersList.add(modifier);
        CompoundTag attributeModifiers = new CompoundTag();
        attributeModifiers.put("modifiers", modifiersList);

        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:diamond_sword");
        stack.putInt("count", 1);
        CompoundTag components = new CompoundTag();
        components.put("minecraft:attribute_modifiers", attributeModifiers);
        stack.put("components", components);

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(stack));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, current);
        ListTag upgradedModifiers = upgraded.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:attribute_modifiers");
        assertEquals(1, upgradedModifiers.size());
        CompoundTag upgradedMod = upgradedModifiers.getCompound(0).orElseThrow();
        assertEquals("minecraft:attack_damage", upgradedMod.getStringOr("type", ""));

        var lookup = VanillaRegistries.createWorldLookup();
        ItemStack loaded = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, stack));
        assertEquals(Items.DIAMOND_SWORD, loaded.getItem());
        assertEquals(1, loaded.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().size());
        assertEquals(9.0, loaded.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().get(0).modifier().amount());
    }

    @Test
    void upgrades1204HomemakerOffersPreservingCounts() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag buy = new CompoundTag();
        buy.putString("id", "minecraft:diamond");
        buy.putByte("Count", (byte) 12);

        CompoundTag buyB = new CompoundTag();
        buyB.putString("id", "minecraft:air");
        buyB.putByte("Count", (byte) 1);

        CompoundTag sellConfetti = new CompoundTag();
        sellConfetti.putString("id", "buildscape:confetti");
        sellConfetti.putByte("Count", (byte) 32);

        CompoundTag confettiRecipe = new CompoundTag();
        confettiRecipe.put("buy", buy.copy());
        confettiRecipe.put("buyB", buyB.copy());
        confettiRecipe.put("sell", sellConfetti);
        confettiRecipe.putInt("uses", 0);
        confettiRecipe.putInt("maxUses", 5);
        confettiRecipe.putBoolean("rewardExp", false);
        confettiRecipe.putInt("specialPrice", 0);
        confettiRecipe.putInt("demand", 0);
        confettiRecipe.putFloat("priceMultiplier", 0.05f);
        confettiRecipe.putInt("xp", 1);

        ListTag confettiRecipes = new ListTag();
        confettiRecipes.add(confettiRecipe);
        CompoundTag confettiOffersTag = new CompoundTag();
        confettiOffersTag.put("Recipes", confettiRecipes);

        CompoundTag upgradedConfetti = ValueInputData.upgradeLegacyOffersTag(
                confettiOffersTag, current, ValueInputData.PRE_26_2_ITEM_VERSION);
        assertNotNull(upgradedConfetti);
        CompoundTag upgradedConfettiRecipe = upgradedConfetti.getListOrEmpty("Recipes").getCompound(0).orElseThrow();
        assertFalse(upgradedConfettiRecipe.contains("buyB"), "air buyB should be dropped");
        assertEquals("minecraft:diamond", upgradedConfettiRecipe.getCompound("buy").orElseThrow().getStringOr("id", ""));
        assertEquals(12, upgradedConfettiRecipe.getCompound("buy").orElseThrow().getIntOr("count", 0));
        assertEquals("buildscape:confetti", upgradedConfettiRecipe.getCompound("sell").orElseThrow().getStringOr("id", ""));
        assertEquals(32, upgradedConfettiRecipe.getCompound("sell").orElseThrow().getIntOr("count", 0));

        // Vanilla-only registry parse check via readUpgradedLegacyOffers.
        CompoundTag sellEmerald = new CompoundTag();
        sellEmerald.putString("id", "minecraft:emerald");
        sellEmerald.putByte("Count", (byte) 32);

        CompoundTag vanillaRecipe = confettiRecipe.copy();
        vanillaRecipe.put("sell", sellEmerald);
        ListTag vanillaRecipes = new ListTag();
        vanillaRecipes.add(vanillaRecipe);
        CompoundTag vanillaOffersTag = new CompoundTag();
        vanillaOffersTag.put("Recipes", vanillaRecipes);

        CompoundTag entityTag = new CompoundTag();
        entityTag.put("Offers", vanillaOffersTag);
        var lookup = VanillaRegistries.createWorldLookup();
        var offers = ValueInputData.readUpgradedLegacyOffers(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, entityTag),
                ValueInputData.PRE_26_2_ITEM_VERSION);
        assertNotNull(offers);
        assertEquals(1, offers.size());
        assertEquals(Items.DIAMOND, offers.get(0).getBaseCostA().getItem());
        assertEquals(12, offers.get(0).getBaseCostA().getCount());
        assertTrue(offers.get(0).getItemCostB().isEmpty());
        assertEquals(Items.EMERALD, offers.get(0).getResult().getItem());
        assertEquals(32, offers.get(0).getResult().getCount());
    }

    @Test
    void preservesNestedCustomModelDataForShulkerAndBundle() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag swordComponents = new CompoundTag();
        swordComponents.putInt("minecraft:custom_model_data", 42);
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
        shulkerComponents.putInt("minecraft:custom_model_data", 7);
        shulkerComponents.put("minecraft:container", container);
        CompoundTag shulker = new CompoundTag();
        shulker.putString("id", "minecraft:shulker_box");
        shulker.putInt("count", 1);
        shulker.put("components", shulkerComponents);

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(shulker));
        CompoundTag upgradedShulker = ValueInputData.upgradeStackTag(shulker, current);
        CompoundTag shulkerCmd = upgradedShulker.getCompound("components").orElseThrow()
                .getCompound("minecraft:custom_model_data").orElseThrow();
        assertEquals(7.0f, shulkerCmd.getListOrEmpty("floats").getFloatOr(0, -1.0f));
        CompoundTag upgradedSwordCmd = ((CompoundTag) upgradedShulker.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:container").get(0))
                .getCompound("item").orElseThrow()
                .getCompound("components").orElseThrow()
                .getCompound("minecraft:custom_model_data").orElseThrow();
        assertEquals(42.0f, upgradedSwordCmd.getListOrEmpty("floats").getFloatOr(0, -1.0f),
                "Inner shulker item custom_model_data must not be double-upgraded/zeroed");

        var lookup = VanillaRegistries.createWorldLookup();
        ItemStack loadedShulker = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, shulker));
        assertEquals(7.0f, loadedShulker.get(DataComponents.CUSTOM_MODEL_DATA).getFloat(0));
        var containerItems = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        loadedShulker.get(DataComponents.CONTAINER).copyInto(containerItems);
        assertEquals(42.0f, containerItems.get(0).get(DataComponents.CUSTOM_MODEL_DATA).getFloat(0));

        CompoundTag stickComponents = new CompoundTag();
        stickComponents.putInt("minecraft:custom_model_data", 99);
        CompoundTag stick = new CompoundTag();
        stick.putString("id", "minecraft:stick");
        stick.putInt("count", 1);
        stick.put("components", stickComponents);
        ListTag bundleContents = new ListTag();
        bundleContents.add(stick);

        CompoundTag bundleComponents = new CompoundTag();
        bundleComponents.putInt("minecraft:custom_model_data", 11);
        bundleComponents.put("minecraft:bundle_contents", bundleContents);
        CompoundTag bundle = new CompoundTag();
        bundle.putString("id", "minecraft:bundle");
        bundle.putInt("count", 1);
        bundle.put("components", bundleComponents);

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(bundle));
        CompoundTag upgradedBundle = ValueInputData.upgradeStackTag(bundle, current);
        CompoundTag bundleCmd = upgradedBundle.getCompound("components").orElseThrow()
                .getCompound("minecraft:custom_model_data").orElseThrow();
        assertEquals(11.0f, bundleCmd.getListOrEmpty("floats").getFloatOr(0, -1.0f));
        CompoundTag upgradedStickCmd = upgradedBundle.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:bundle_contents").getCompound(0).orElseThrow()
                .getCompound("components").orElseThrow()
                .getCompound("minecraft:custom_model_data").orElseThrow();
        assertEquals(99.0f, upgradedStickCmd.getListOrEmpty("floats").getFloatOr(0, -1.0f),
                "Inner bundle item custom_model_data must not be double-upgraded/zeroed");
    }

    @Test
    void upgradesAllLegacyAttributePrefixesAnd1206UuidModifiers() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag playerRange = new CompoundTag();
        playerRange.putString("type", "minecraft:player.block_interaction_range");
        playerRange.putString("id", "minecraft:reach_bonus");
        playerRange.putDouble("amount", 1.5);
        playerRange.putString("operation", "add_value");
        playerRange.putString("slot", "mainhand");

        CompoundTag unprefixedZombie = new CompoundTag();
        unprefixedZombie.putString("type", "zombie.spawn_reinforcements");
        unprefixedZombie.putString("id", "minecraft:reinforce_bonus");
        unprefixedZombie.putDouble("amount", 0.25);
        unprefixedZombie.putString("operation", "add_value");
        unprefixedZombie.putString("slot", "mainhand");

        ListTag prefixedModifiers = new ListTag();
        prefixedModifiers.add(playerRange);
        prefixedModifiers.add(unprefixedZombie);
        CompoundTag prefixedAttr = new CompoundTag();
        prefixedAttr.put("modifiers", prefixedModifiers);

        CompoundTag prefixedStack = new CompoundTag();
        prefixedStack.putString("id", "minecraft:diamond_pickaxe");
        prefixedStack.putInt("count", 1);
        CompoundTag prefixedComp = new CompoundTag();
        prefixedComp.put("minecraft:attribute_modifiers", prefixedAttr);
        prefixedStack.put("components", prefixedComp);

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(prefixedStack));
        CompoundTag upgradedPrefixed = ValueInputData.upgradeStackTag(prefixedStack, current);
        ListTag upgradedPrefixedList = upgradedPrefixed.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:attribute_modifiers");
        assertEquals("minecraft:block_interaction_range",
                upgradedPrefixedList.getCompound(0).orElseThrow().getStringOr("type", ""));
        assertEquals("minecraft:spawn_reinforcements",
                upgradedPrefixedList.getCompound(1).orElseThrow().getStringOr("type", ""));

        // 1.20.6 uuid-style modifier combined with numeric custom_model_data must pick version 3837.
        java.util.UUID baseDamageUuid = java.util.UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
        CompoundTag uuidModifier = new CompoundTag();
        uuidModifier.putString("type", "minecraft:generic.attack_damage");
        uuidModifier.putIntArray("uuid", net.minecraft.core.UUIDUtil.uuidToIntArray(baseDamageUuid));
        uuidModifier.putString("name", "Weapon modifier");
        uuidModifier.putDouble("amount", 8.0);
        uuidModifier.putString("operation", "add_value");
        uuidModifier.putString("slot", "mainhand");

        ListTag uuidModifiers = new ListTag();
        uuidModifiers.add(uuidModifier);
        CompoundTag uuidAttr = new CompoundTag();
        uuidAttr.put("modifiers", uuidModifiers);

        CompoundTag uuidStack = new CompoundTag();
        uuidStack.putString("id", "minecraft:diamond_sword");
        uuidStack.putInt("count", 1);
        CompoundTag uuidComp = new CompoundTag();
        uuidComp.put("minecraft:attribute_modifiers", uuidAttr);
        uuidComp.putInt("minecraft:custom_model_data", 5);
        uuidStack.put("components", uuidComp);

        assertEquals(3837, ValueInputData.detectLegacyStackVersion(uuidStack));
        CompoundTag upgradedUuid = ValueInputData.upgradeStackTag(uuidStack, current);
        CompoundTag upgradedUuidComp = upgradedUuid.getCompound("components").orElseThrow();
        CompoundTag upgradedUuidMod = upgradedUuidComp.getListOrEmpty("minecraft:attribute_modifiers")
                .getCompound(0).orElseThrow();
        assertEquals("minecraft:attack_damage", upgradedUuidMod.getStringOr("type", ""));
        assertEquals("minecraft:base_attack_damage", upgradedUuidMod.getStringOr("id", ""));
        assertFalse(upgradedUuidMod.contains("uuid"));
        assertEquals(5.0f, upgradedUuidComp.getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f));
    }

    @Test
    void preservesUnstampedBracketedRareNameAndRejectsLenientJson() {
        var lookup = VanillaRegistries.createWorldLookup();

        CompoundTag rareStack = new CompoundTag();
        rareStack.putString("id", "minecraft:diamond_sword");
        rareStack.putInt("count", 1);
        CompoundTag rareComp = new CompoundTag();
        rareComp.putString("minecraft:custom_name", "[Rare]");
        rareStack.put("components", rareComp);

        assertEquals(0, ValueInputData.detectLegacyStackVersion(rareStack, ValueInputData.PRE_26_2_ITEM_VERSION));
        assertFalse(ValueInputData.looksLikeJsonTextComponent("[Rare]"));

        CompoundTag container = new CompoundTag();
        container.put("DisplayItem", rareStack);
        ValueInputData reader = new ValueInputData(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, container),
                ValueInputData.PRE_26_2_ITEM_VERSION);
        ItemStack loaded = reader.getItemOrEmpty("DisplayItem");
        assertEquals("[Rare]", loaded.get(DataComponents.CUSTOM_NAME).getString());

        CompoundTag stamped4189 = rareStack.copy();
        stamped4189.putInt("DataVersion", ValueInputData.PRE_26_2_ITEM_VERSION);
        assertEquals(0, ValueInputData.detectLegacyStackVersion(stamped4189));

        CompoundTag numericArrayName = rareStack.copy();
        numericArrayName.putInt("DataVersion", ValueInputData.PRE_26_2_ITEM_VERSION);
        numericArrayName.getCompound("components").orElseThrow().putString("minecraft:custom_name", "[1]");
        assertEquals(0, ValueInputData.detectLegacyStackVersion(numericArrayName));

        CompoundTag unquotedObjectName = rareStack.copy();
        unquotedObjectName.putInt("DataVersion", ValueInputData.PRE_26_2_ITEM_VERSION);
        unquotedObjectName.getCompound("components").orElseThrow().putString("minecraft:custom_name", "{text:hi}");
        assertEquals(0, ValueInputData.detectLegacyStackVersion(unquotedObjectName));

        CompoundTag validQuotedArray = rareStack.copy();
        validQuotedArray.putInt("DataVersion", ValueInputData.PRE_26_2_ITEM_VERSION);
        validQuotedArray.getCompound("components").orElseThrow().putString("minecraft:custom_name", "[\"Rare\"]");
        assertEquals(ValueInputData.PRE_26_2_ITEM_VERSION, ValueInputData.detectLegacyStackVersion(validQuotedArray));
    }

    @Test
    void dropsEmptyBuyBCompoundInHomemakerOffers() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();

        CompoundTag buy = new CompoundTag();
        buy.putString("id", "minecraft:emerald");
        buy.putInt("count", 1);
        CompoundTag sell = new CompoundTag();
        sell.putString("id", "minecraft:apple");
        sell.putInt("count", 2);

        CompoundTag recipe = new CompoundTag();
        recipe.put("buy", buy);
        recipe.put("buyB", new CompoundTag());
        recipe.put("sell", sell);
        recipe.putInt("uses", 0);
        recipe.putInt("maxUses", 5);
        recipe.putBoolean("rewardExp", false);
        recipe.putInt("specialPrice", 0);
        recipe.putInt("demand", 0);
        recipe.putFloat("priceMultiplier", 0.05f);
        recipe.putInt("xp", 1);

        ListTag recipes = new ListTag();
        recipes.add(recipe);
        CompoundTag offersTag = new CompoundTag();
        offersTag.put("Recipes", recipes);

        CompoundTag upgraded = ValueInputData.upgradeLegacyOffersTag(
                offersTag, current, ValueInputData.PRE_26_2_ITEM_VERSION);
        assertNotNull(upgraded);
        CompoundTag upgradedRecipe = upgraded.getListOrEmpty("Recipes").getCompound(0).orElseThrow();
        assertFalse(upgradedRecipe.contains("buyB"), "empty {} buyB should be dropped");

        CompoundTag entityTag = new CompoundTag();
        entityTag.put("Offers", offersTag);
        var lookup = VanillaRegistries.createWorldLookup();
        var offers = ValueInputData.readUpgradedLegacyOffers(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, entityTag),
                ValueInputData.PRE_26_2_ITEM_VERSION);
        assertNotNull(offers);
        assertEquals(1, offers.size());
        assertEquals(Items.EMERALD, offers.get(0).getBaseCostA().getItem());
        assertTrue(offers.get(0).getItemCostB().isEmpty());
        assertEquals(Items.APPLE, offers.get(0).getResult().getItem());
        assertEquals(2, offers.get(0).getResult().getCount());
    }

    private static CompoundTag makeLegacyDecoratedPot() {
        ListTag decorations = new ListTag();
        decorations.add(StringTag.valueOf("minecraft:angler_pottery_sherd"));
        CompoundTag components = new CompoundTag();
        components.put("minecraft:pot_decorations", decorations);
        CompoundTag pot = new CompoundTag();
        pot.putString("id", "minecraft:decorated_pot");
        pot.putInt("count", 1);
        pot.put("components", components);
        return pot;
    }

    private static CompoundTag makeLegacyCanBreakPickaxe() {
        CompoundTag blockPred = new CompoundTag();
        blockPred.putString("blocks", "minecraft:stone");
        ListTag predicates = new ListTag();
        predicates.add(blockPred);
        CompoundTag canBreak = new CompoundTag();
        canBreak.put("predicates", predicates);
        canBreak.putBoolean("show_in_tooltip", true);
        CompoundTag components = new CompoundTag();
        components.put("minecraft:can_break", canBreak);
        CompoundTag pickaxe = new CompoundTag();
        pickaxe.putString("id", "minecraft:diamond_pickaxe");
        pickaxe.putInt("count", 1);
        pickaxe.put("components", components);
        return pickaxe;
    }

    private static CompoundTag makeLegacyFireResistantStick() {
        CompoundTag components = new CompoundTag();
        components.put("minecraft:fire_resistant", new CompoundTag());
        CompoundTag stick = new CompoundTag();
        stick.putString("id", "minecraft:stick");
        stick.putInt("count", 1);
        stick.put("components", components);
        return stick;
    }

    private static void assertUpgradedLegacyTrio(ItemStack loadedPot, ItemStack loadedPickaxe, ItemStack loadedStick,
            CompoundTag upgradedPot, CompoundTag upgradedPickaxe, CompoundTag upgradedStick) {
        CompoundTag potComp = upgradedPot.getCompound("components").orElseThrow();
        assertTrue(potComp.get("minecraft:pot_decorations") instanceof CompoundTag,
                "pot_decorations should be unflattened to compound form in 26.4");
        assertEquals(Items.DECORATED_POT, loadedPot.getItem());
        assertEquals(Items.ANGLER_POTTERY_SHERD,
                loadedPot.get(DataComponents.POT_DECORATIONS).back().orElseThrow().item().value());

        assertTrue(upgradedPickaxe.getCompound("components").orElseThrow().get("minecraft:can_break") instanceof ListTag,
                "can_break should be unwrapped to a ListTag");
        assertEquals(Items.DIAMOND_PICKAXE, loadedPickaxe.getItem());
        assertNotNull(loadedPickaxe.get(DataComponents.CAN_BREAK));

        CompoundTag stickComp = upgradedStick.getCompound("components").orElseThrow();
        assertFalse(stickComp.contains("minecraft:fire_resistant"));
        assertEquals("#minecraft:is_fire",
                stickComp.getCompound("minecraft:damage_resistant").orElseThrow().getStringOr("types", ""));
        assertEquals(Items.STICK, loadedStick.getItem());
        assertNotNull(loadedStick.get(DataComponents.DAMAGE_RESISTANT));
    }

    @Test
    void upgradesRenamedShulkerAndBundleWithNestedLegacyItems() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        var lookup = VanillaRegistries.createWorldLookup();

        // Renamed shulker box holding decorated pot, legacy can_break pickaxe, and fire_resistant stick.
        ListTag container = new ListTag();
        CompoundTag slot0 = new CompoundTag();
        slot0.putInt("slot", 0);
        slot0.put("item", makeLegacyDecoratedPot());
        container.add(slot0);
        CompoundTag slot1 = new CompoundTag();
        slot1.putInt("slot", 1);
        slot1.put("item", makeLegacyCanBreakPickaxe());
        container.add(slot1);
        CompoundTag slot2 = new CompoundTag();
        slot2.putInt("slot", 2);
        slot2.put("item", makeLegacyFireResistantStick());
        container.add(slot2);

        CompoundTag shulkerComp = new CompoundTag();
        shulkerComp.putString("minecraft:custom_name", "{\"text\":\"Renamed Box\"}");
        shulkerComp.put("minecraft:container", container);
        CompoundTag shulker = new CompoundTag();
        shulker.putString("id", "minecraft:shulker_box");
        shulker.putInt("count", 1);
        shulker.put("components", shulkerComp);

        CompoundTag upgradedShulker = ValueInputData.upgradeStackTag(shulker, current);
        ListTag upgradedContainer = upgradedShulker.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:container");
        CompoundTag upgradedPot = upgradedContainer.getCompound(0).orElseThrow().getCompound("item").orElseThrow();
        CompoundTag upgradedPickaxe = upgradedContainer.getCompound(1).orElseThrow().getCompound("item").orElseThrow();
        CompoundTag upgradedStick = upgradedContainer.getCompound(2).orElseThrow().getCompound("item").orElseThrow();

        ItemStack loadedShulker = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, shulker));
        assertEquals("Renamed Box", loadedShulker.get(DataComponents.CUSTOM_NAME).getString());
        var containerItems = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        loadedShulker.get(DataComponents.CONTAINER).copyInto(containerItems);
        assertUpgradedLegacyTrio(containerItems.get(0), containerItems.get(1), containerItems.get(2),
                upgradedPot, upgradedPickaxe, upgradedStick);

        // Renamed bundle holding the same 3 items.
        ListTag bundleContents = new ListTag();
        bundleContents.add(makeLegacyDecoratedPot());
        bundleContents.add(makeLegacyCanBreakPickaxe());
        bundleContents.add(makeLegacyFireResistantStick());

        CompoundTag bundleComp = new CompoundTag();
        bundleComp.putString("minecraft:custom_name", "{\"text\":\"Renamed Bundle\"}");
        bundleComp.put("minecraft:bundle_contents", bundleContents);
        CompoundTag bundle = new CompoundTag();
        bundle.putString("id", "minecraft:bundle");
        bundle.putInt("count", 1);
        bundle.put("components", bundleComp);

        CompoundTag upgradedBundle = ValueInputData.upgradeStackTag(bundle, current);
        ListTag upgradedContents = upgradedBundle.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:bundle_contents");
        CompoundTag bPot = upgradedContents.getCompound(0).orElseThrow();
        CompoundTag bPickaxe = upgradedContents.getCompound(1).orElseThrow();
        CompoundTag bStick = upgradedContents.getCompound(2).orElseThrow();

        ItemStack loadedBundle = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, bundle));
        assertEquals("Renamed Bundle", loadedBundle.get(DataComponents.CUSTOM_NAME).getString());
        java.util.List<ItemStack> bundleItems = loadedBundle.get(DataComponents.BUNDLE_CONTENTS).itemCopies().toList();
        assertEquals(3, bundleItems.size());
        assertUpgradedLegacyTrio(bundleItems.get(0), bundleItems.get(1), bundleItems.get(2),
                bPot, bPickaxe, bStick);
    }

    @Test
    void upgradesStandaloneUnnestedLegacyComponentItems() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        var lookup = VanillaRegistries.createWorldLookup();

        CompoundTag pot = makeLegacyDecoratedPot();
        assertEquals(4903, ValueInputData.detectLegacyStackVersion(pot));
        CompoundTag upgradedPot = ValueInputData.upgradeStackTag(pot, current);
        ItemStack loadedPot = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, pot));

        CompoundTag pickaxe = makeLegacyCanBreakPickaxe();
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(pickaxe));
        CompoundTag upgradedPickaxe = ValueInputData.upgradeStackTag(pickaxe, current);
        ItemStack loadedPickaxe = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, pickaxe));

        CompoundTag stick = makeLegacyFireResistantStick();
        assertEquals(3955, ValueInputData.detectLegacyStackVersion(stick));
        CompoundTag upgradedStick = ValueInputData.upgradeStackTag(stick, current);
        ItemStack loadedStick = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, stick));

        assertUpgradedLegacyTrio(loadedPot, loadedPickaxe, loadedStick,
                upgradedPot, upgradedPickaxe, upgradedStick);

        // Additional TooltipDisplay / Jukebox / removed MapColor checks.
        CompoundTag hideTooltip = new CompoundTag();
        hideTooltip.putString("id", "minecraft:stick");
        hideTooltip.putInt("count", 1);
        CompoundTag hideComp = new CompoundTag();
        hideComp.put("minecraft:hide_tooltip", new CompoundTag());
        hideTooltip.put("components", hideComp);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(hideTooltip));

        CompoundTag hideAdditional = new CompoundTag();
        hideAdditional.putString("id", "minecraft:stick");
        hideAdditional.putInt("count", 1);
        CompoundTag hideAddComp = new CompoundTag();
        hideAddComp.put("minecraft:hide_additional_tooltip", new CompoundTag());
        hideAdditional.put("components", hideAddComp);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(hideAdditional));

        CompoundTag legacyJukebox = new CompoundTag();
        legacyJukebox.putString("id", "minecraft:music_disc_cat");
        legacyJukebox.putInt("count", 1);
        CompoundTag jbVal = new CompoundTag();
        jbVal.putString("song", "minecraft:cat");
        jbVal.putBoolean("show_in_tooltip", false);
        CompoundTag jbComp = new CompoundTag();
        jbComp.put("minecraft:jukebox_playable", jbVal);
        legacyJukebox.put("components", jbComp);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(legacyJukebox));

        CompoundTag modernJukebox = new CompoundTag();
        modernJukebox.putString("id", "minecraft:music_disc_cat");
        modernJukebox.putInt("count", 1);
        CompoundTag modernJbComp = new CompoundTag();
        modernJbComp.putString("minecraft:jukebox_playable", "minecraft:cat");
        modernJukebox.put("components", modernJbComp);
        assertEquals(0, ValueInputData.detectLegacyStackVersion(modernJukebox));

        CompoundTag legacyMapColor = new CompoundTag();
        legacyMapColor.putString("id", "minecraft:filled_map");
        legacyMapColor.putInt("count", 1);
        CompoundTag mapComp = new CompoundTag();
        mapComp.putInt("minecraft:map_color", 0x112233);
        legacyMapColor.put("components", mapComp);
        assertEquals(5007, ValueInputData.detectLegacyStackVersion(legacyMapColor));
        CompoundTag upgradedMap = ValueInputData.upgradeStackTag(legacyMapColor, current);
        assertFalse(upgradedMap.getCompound("components").orElseThrow().contains("minecraft:map_color"));
    }

    @Test
    void preservesUnstampedModernItemsWithJsonObjectLiteralNames() {
        var lookup = VanillaRegistries.createWorldLookup();
        String[] literalNames = {"{}", "{\"a\":1}"};
        for (String name : literalNames) {
            assertFalse(ValueInputData.looksLikeJsonTextComponent(name));

            CompoundTag sword = new CompoundTag();
            sword.putString("id", "minecraft:diamond_sword");
            sword.putInt("count", 1);
            CompoundTag comp = new CompoundTag();
            comp.putString("minecraft:custom_name", name);
            sword.put("components", comp);

            assertEquals(0, ValueInputData.detectLegacyStackVersion(sword));
            assertEquals(0, ValueInputData.detectLegacyStackVersion(sword, ValueInputData.PRE_26_2_ITEM_VERSION),
                    "Non-text JSON object literal must not trigger legacy upgrade even with legacy parent DV: " + name);

            ItemStack loaded = ValueInputData.readSavedItem(
                    TagValueInput.create(ProblemReporter.DISCARDING, lookup, sword));
            assertEquals(name, loaded.get(DataComponents.CUSTOM_NAME).getString());
        }
    }

    @Test
    void preservesExplicitDataVersionOnNestedStackInsideLegacyParent() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        var lookup = VanillaRegistries.createWorldLookup();

        String literalName = "{\"text\":\"literal\"}";
        CompoundTag modernSword = new CompoundTag();
        modernSword.putString("id", "minecraft:diamond_sword");
        modernSword.putInt("count", 1);
        modernSword.putInt("DataVersion", current);
        CompoundTag swordComp = new CompoundTag();
        swordComp.putString("minecraft:custom_name", literalName);
        modernSword.put("components", swordComp);

        CompoundTag slot0 = new CompoundTag();
        slot0.putInt("slot", 0);
        slot0.put("item", modernSword);
        ListTag container = new ListTag();
        container.add(slot0);

        CompoundTag shulkerComp = new CompoundTag();
        shulkerComp.putString("minecraft:custom_name", "{\"text\":\"Old Box\"}");
        shulkerComp.put("minecraft:container", container);
        CompoundTag shulker = new CompoundTag();
        shulker.putString("id", "minecraft:shulker_box");
        shulker.putInt("count", 1);
        shulker.put("components", shulkerComp);

        CompoundTag upgraded = ValueInputData.upgradeStackTag(shulker, current);
        CompoundTag upgradedSword = upgraded.getCompound("components").orElseThrow()
                .getListOrEmpty("minecraft:container").getCompound(0).orElseThrow()
                .getCompound("item").orElseThrow();
        assertEquals(literalName, upgradedSword.getCompound("components").orElseThrow()
                .getStringOr("minecraft:custom_name", ""),
                "Explicitly stamped nested modern stack must not inherit parent upgrade floor");

        ItemStack loadedShulker = ValueInputData.readSavedItem(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, shulker));
        assertEquals("Old Box", loadedShulker.get(DataComponents.CUSTOM_NAME).getString());
        var containerItems = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        loadedShulker.get(DataComponents.CONTAINER).copyInto(containerItems);
        assertEquals(literalName, containerItems.get(0).get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void preservesModernCanBreakAndCanPlaceOnWithComponentPredicates() {
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        for (String componentKey : new String[]{"minecraft:can_break", "minecraft:can_place_on"}) {
            CompoundTag subPredicates = new CompoundTag();
            subPredicates.putInt("minecraft:damage", 0);
            CompoundTag singlePredicate = new CompoundTag();
            singlePredicate.putString("blocks", "minecraft:chest");
            singlePredicate.put("predicates", subPredicates);

            CompoundTag components = new CompoundTag();
            components.put(componentKey, singlePredicate);
            CompoundTag stack = new CompoundTag();
            stack.putString("id", "minecraft:diamond_pickaxe");
            stack.putInt("count", 1);
            stack.putInt("DataVersion", current);
            stack.put("components", components);

            assertEquals(0, ValueInputData.detectLegacyStackVersion(stack, current),
                    "Modern " + componentKey + " single predicate with compound predicates must not be detected as legacy");
            CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, current, current);
            CompoundTag kept = upgraded.getCompound("components").orElseThrow().getCompound(componentKey).orElseThrow();
            assertEquals("minecraft:chest", kept.getStringOr("blocks", ""),
                    "Modern " + componentKey + " block restriction must remain intact");
            assertTrue(kept.get("predicates") instanceof CompoundTag,
                    "Modern " + componentKey + " component predicates compound must remain intact");
        }
    }
}
