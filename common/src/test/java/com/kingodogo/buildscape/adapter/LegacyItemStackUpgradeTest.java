package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.TestBootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class LegacyItemStackUpgradeTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }

    private static int currentVersion() {
        return SharedConstants.getCurrentVersion().dataVersion().version();
    }

    private static HolderLookup.Provider createLookup() {
        return VanillaRegistries.createLookup();
    }

    private static CompoundTag itemTag(String id, int count) {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", id);
        stack.putInt("count", count);
        return stack;
    }

    private static CompoundTag itemTag(String id, int count, CompoundTag components) {
        CompoundTag stack = itemTag(id, count);
        stack.put("components", components);
        return stack;
    }

    private static CompoundTag itemWithComponent(String id, String key, Tag value) {
        CompoundTag components = new CompoundTag();
        components.put(key, value);
        return itemTag(id, 1, components);
    }

    private static CompoundTag legacyCountItem(String id, int count) {
        CompoundTag item = new CompoundTag();
        item.putString("id", id);
        item.putByte("Count", (byte) count);
        return item;
    }

    private static CompoundTag legacyNamedSword(String jsonName) {
        CompoundTag legacy = legacyCountItem("minecraft:diamond_sword", 1);
        CompoundTag display = new CompoundTag();
        display.putString("Name", jsonName);
        CompoundTag tag = new CompoundTag();
        tag.put("display", display);
        legacy.put("tag", tag);
        return legacy;
    }

    private static CompoundTag componentsOf(CompoundTag stack) {
        return stack.getCompound("components").orElseThrow();
    }

    private static CompoundTag containerSlot(int slot, CompoundTag item) {
        CompoundTag entry = new CompoundTag();
        entry.putInt("slot", slot);
        entry.put("item", item);
        return entry;
    }

    private static CompoundTag shulkerWithItems(CompoundTag extraComponents, CompoundTag... items) {
        ListTag container = new ListTag();
        for (int i = 0; i < items.length; i++) {
            container.add(containerSlot(i, items[i]));
        }
        CompoundTag components = extraComponents != null ? extraComponents.copy() : new CompoundTag();
        components.put("minecraft:container", container);
        return itemTag("minecraft:shulker_box", 1, components);
    }

    private static CompoundTag bundleWithItems(CompoundTag extraComponents, CompoundTag... items) {
        ListTag contents = new ListTag();
        for (CompoundTag item : items) {
            contents.add(item);
        }
        CompoundTag components = extraComponents != null ? extraComponents.copy() : new CompoundTag();
        components.put("minecraft:bundle_contents", contents);
        return itemTag("minecraft:bundle", 1, components);
    }

    private static CompoundTag nestedContainerItem(CompoundTag shulker, int index) {
        return componentsOf(shulker).getListOrEmpty("minecraft:container")
                .getCompound(index).orElseThrow()
                .getCompound("item").orElseThrow();
    }

    private static NonNullList<ItemStack> readContainerItems(ItemStack shulker) {
        NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        shulker.get(DataComponents.CONTAINER).copyInto(items);
        return items;
    }

    private static CompoundTag cmdCompound(float... floats) {
        ListTag floatList = new ListTag();
        for (float f : floats) {
            floatList.add(FloatTag.valueOf(f));
        }
        CompoundTag cmd = new CompoundTag();
        cmd.put("floats", floatList);
        return cmd;
    }

    private static CompoundTag attributeModifier(String type, String id, double amount) {
        CompoundTag modifier = new CompoundTag();
        modifier.putString("type", type);
        modifier.putString("id", id);
        modifier.putDouble("amount", amount);
        modifier.putString("operation", "add_value");
        modifier.putString("slot", "mainhand");
        return modifier;
    }

    private static CompoundTag attributeModifiersTag(CompoundTag... modifiers) {
        ListTag list = new ListTag();
        for (CompoundTag modifier : modifiers) {
            list.add(modifier);
        }
        CompoundTag attr = new CompoundTag();
        attr.put("modifiers", list);
        return attr;
    }

    private static CompoundTag offerRecipe(CompoundTag buy, CompoundTag buyB, CompoundTag sell) {
        CompoundTag recipe = new CompoundTag();
        recipe.put("buy", buy);
        recipe.put("buyB", buyB);
        recipe.put("sell", sell);
        recipe.putInt("uses", 0);
        recipe.putInt("maxUses", 5);
        recipe.putBoolean("rewardExp", false);
        recipe.putInt("specialPrice", 0);
        recipe.putInt("demand", 0);
        recipe.putFloat("priceMultiplier", 0.05f);
        recipe.putInt("xp", 1);
        return recipe;
    }

    private static CompoundTag offersTag(CompoundTag... recipes) {
        ListTag list = new ListTag();
        for (CompoundTag recipe : recipes) {
            list.add(recipe);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Recipes", list);
        return tag;
    }

    private static MerchantOffers readOffers(HolderLookup.Provider lookup, CompoundTag offers, int fallbackDv) {
        CompoundTag entityTag = new CompoundTag();
        entityTag.put("Offers", offers);
        return ValueInputData.readUpgradedLegacyOffers(
                TagValueInput.create(ProblemReporter.DISCARDING, lookup, entityTag),
                fallbackDv);
    }

    private static void assertBasicOffer(MerchantOffers offers, Item buyA, int countA, Item sell, int sellCount) {
        assertNotNull(offers);
        assertEquals(1, offers.size());
        assertEquals(buyA, offers.get(0).getBaseCostA().getItem());
        assertEquals(countA, offers.get(0).getBaseCostA().getCount());
        assertEquals(sell, offers.get(0).getResult().getItem());
        assertEquals(sellCount, offers.get(0).getResult().getCount());
    }

    private static ItemStack readItem(HolderLookup.Provider lookup, CompoundTag stack) {
        return ValueInputData.readSavedItem(TagValueInput.create(ProblemReporter.DISCARDING, lookup, stack));
    }

    private static ItemStack readItem(HolderLookup.Provider lookup, CompoundTag stack, int parentDv) {
        return ValueInputData.readSavedItem(TagValueInput.create(ProblemReporter.DISCARDING, lookup, stack), parentDv);
    }

    private static ValueInputData readerFor(HolderLookup.Provider lookup, CompoundTag tag, int fallbackDv) {
        return new ValueInputData(TagValueInput.create(ProblemReporter.DISCARDING, lookup, tag), fallbackDv);
    }

    private static void assertRealCountSurvivesResave(int legacyCount, int realCount, int expected) {
        var lookup = createLookup();
        CompoundTag legacy = legacyCountItem("minecraft:stone", legacyCount);
        legacy.putInt("RealCount", realCount);

        ItemStack loaded = readItem(lookup, legacy);
        assertEquals(Items.STONE, loaded.getItem());
        assertEquals(expected, loaded.getCount());

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        new ValueOutputData(out).putItem("item", loaded);
        CompoundTag saved = out.buildResult();

        ItemStack reloaded = readerFor(lookup, saved, 0).getItemOrEmpty("item");
        assertEquals(Items.STONE, reloaded.getItem(), "Restored stack must survive a re-save");
        assertEquals(expected, reloaded.getCount());
    }

    @Test
    void capsOversizedRealCountSoTheStackSurvivesResave() {
        assertRealCountSurvivesResave(44, 300, 99);
        assertRealCountSurvivesResave(120, 120, 99);
    }

    @Test
    void restoresUnsignedAndOversizedLegacyByteCountWithoutRealCount() {
        var lookup = createLookup();

        CompoundTag unsigned128 = legacyCountItem("minecraft:stone", -128);
        ItemStack loaded128 = readItem(lookup, unsigned128);
        assertEquals(Items.STONE, loaded128.getItem());
        assertEquals(99, loaded128.getCount());

        CompoundTag over120 = legacyCountItem("minecraft:stone", 120);
        ItemStack loaded120 = readItem(lookup, over120);
        assertEquals(Items.STONE, loaded120.getItem());
        assertEquals(99, loaded120.getCount());

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        new ValueOutputData(out).putItem("item", loaded128);
        ItemStack reloaded = readerFor(lookup, out.buildResult(), 0).getItemOrEmpty("item");
        assertEquals(Items.STONE, reloaded.getItem());
        assertEquals(99, reloaded.getCount());
    }

    @Test
    void restoresCurrentRealCountAndIgnoresStaleRealCount() {
        assertRealCountSurvivesResave(64, 80, 80);
        assertRealCountSurvivesResave(4, 12, 4);
    }

    @Test
    void upgrades1204CountTagStack() {
        CompoundTag legacy = legacyNamedSword("{\"text\":\"Old Blade\"}");

        assertEquals(3465, ValueInputData.detectLegacyStackVersion(legacy));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(legacy, currentVersion());
        assertEquals("minecraft:diamond_sword", upgraded.getStringOr("id", ""));
        assertEquals(1, upgraded.getIntOr("count", 0));
        assertFalse(upgraded.contains("Count"));
        assertFalse(upgraded.contains("tag"));
    }

    @Test
    void upgrades1214LegacyComponentStructures() {
        CompoundTag levels = new CompoundTag();
        levels.putInt("minecraft:unbreaking", 3);
        CompoundTag ench = new CompoundTag();
        ench.put("levels", levels);
        CompoundTag dyed = new CompoundTag();
        dyed.putInt("rgb", 0xFF0000);
        CompoundTag components = new CompoundTag();
        components.put("minecraft:enchantments", ench);
        components.put("minecraft:dyed_color", dyed);
        components.putString("minecraft:custom_name", "{\"text\":\"Sword\"}");
        CompoundTag stack = itemTag("minecraft:leather_chestplate", 1, components);

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(stack));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, currentVersion());
        CompoundTag upgradedComponents = componentsOf(upgraded);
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
        CompoundTag chain = itemTag("minecraft:chain", 4);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(chain));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(chain, currentVersion());
        assertEquals("minecraft:iron_chain", upgraded.getStringOr("id", ""));
        assertEquals(4, upgraded.getIntOr("count", 0));

        assertEquals(0, ValueInputData.detectLegacyStackVersion(itemTag("minecraft:stone", 1)));
    }

    @Test
    void preservesModernBracketedAndQuotedCustomNames() {
        var lookup = createLookup();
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
            saved.putInt("DataVersion", currentVersion());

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
        CompoundTag levels = new CompoundTag();
        levels.putInt("minecraft:sharpness", 5);
        CompoundTag ench = new CompoundTag();
        ench.put("levels", levels);

        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf("{\"text\":\"hi\"}"));

        CompoundTag attributeModifiers = attributeModifiersTag(
                attributeModifier("minecraft:attack_damage", "minecraft:base_attack_damage", 7.0));

        CompoundTag swordComponents = new CompoundTag();
        swordComponents.put("minecraft:enchantments", ench);
        swordComponents.put("minecraft:lore", lore);
        swordComponents.put("minecraft:attribute_modifiers", attributeModifiers);
        CompoundTag shulker = shulkerWithItems(null, itemTag("minecraft:diamond_sword", 1, swordComponents));

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(shulker));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(shulker, currentVersion());
        CompoundTag upgradedSwordComponents = componentsOf(nestedContainerItem(upgraded, 0));

        CompoundTag upgradedEnch = upgradedSwordComponents.getCompound("minecraft:enchantments").orElseThrow();
        assertFalse(upgradedEnch.contains("levels"));
        assertEquals(5, upgradedEnch.getIntOr("minecraft:sharpness", 0));

        var upgradedLoreEntry = upgradedSwordComponents.getListOrEmpty("minecraft:lore").get(0);
        assertFalse(upgradedLoreEntry instanceof StringTag s && s.value().startsWith("{"),
                "JSON lore should be unflattened: " + upgradedLoreEntry);
        assertTrue(upgradedSwordComponents.get("minecraft:attribute_modifiers") instanceof ListTag,
                "attribute_modifiers should be upgraded to list form");

        var lookup = createLookup();
        var shulkerInput = TagValueInput.create(ProblemReporter.DISCARDING, lookup, shulker);
        assertTrue(ValueInputData.isLegacyStack(shulkerInput));
        ItemStack loadedShulker = ValueInputData.readSavedItem(shulkerInput);
        assertFalse(loadedShulker.isEmpty());
        assertEquals(Items.SHULKER_BOX, loadedShulker.getItem());
        ItemStack loadedSword = readContainerItems(loadedShulker).get(0);
        assertEquals(Items.DIAMOND_SWORD, loadedSword.getItem());
        assertFalse(loadedSword.get(DataComponents.LORE).lines().isEmpty());
        assertFalse(loadedSword.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().isEmpty());

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:stick", "minecraft:lore", lore.copy())));
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:stick", "minecraft:attribute_modifiers", attributeModifiers.copy())));

        CompoundTag bookPage = new CompoundTag();
        bookPage.putString("raw", "{\"text\":\"chapter 1\"}");
        ListTag pages = new ListTag();
        pages.add(bookPage);
        CompoundTag bookContent = new CompoundTag();
        bookContent.put("pages", pages);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:written_book", "minecraft:written_book_content", bookContent)));
    }

    @Test
    void upgradesCountBasedLegacyItemNestedInsideModernContainerWithoutDowngradingParent() {
        int current = currentVersion();
        String literalBoxName = "{\"text\":\"literal box\"}";
        CompoundTag shulkerExtra = new CompoundTag();
        shulkerExtra.putString("minecraft:custom_name", literalBoxName);
        CompoundTag shulker = shulkerWithItems(shulkerExtra, legacyNamedSword("{\"text\":\"Old Blade\"}"));
        shulker.putInt("DataVersion", current);

        assertTrue(ValueInputData.detectLegacyStackVersion(shulker) > 0);
        CompoundTag upgraded = ValueInputData.upgradeStackTag(shulker, current);
        assertEquals(literalBoxName, componentsOf(upgraded).getStringOr("minecraft:custom_name", ""),
                "Modern parent literal JSON-shaped name must not be rewritten");

        CompoundTag upgradedSword = nestedContainerItem(upgraded, 0);
        assertEquals("minecraft:diamond_sword", upgradedSword.getStringOr("id", ""));
        assertEquals(1, upgradedSword.getIntOr("count", 0));
        assertFalse(upgradedSword.contains("Count"));
        assertFalse(upgradedSword.contains("tag"));

        ItemStack loadedShulker = readItem(createLookup(), shulker);
        assertEquals(Items.SHULKER_BOX, loadedShulker.getItem());
        assertEquals(literalBoxName, loadedShulker.get(DataComponents.CUSTOM_NAME).getString());
        ItemStack loadedSword = readContainerItems(loadedShulker).get(0);
        assertEquals(Items.DIAMOND_SWORD, loadedSword.getItem());
        assertEquals("Old Blade", loadedSword.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void preservesJsonShapedLiteralTextOnModernValueOutputRoundTrip() {
        var lookup = createLookup();
        int current = currentVersion();
        String jsonObjLiteral = "{\"text\":\"literal\"}";
        String jsonArrLiteral = "[\"a\"]";

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal(jsonObjLiteral));
        sword.set(DataComponents.LORE, new ItemLore(
                List.of(Component.literal(jsonArrLiteral), Component.literal(jsonObjLiteral))));

        CompoundTag page0 = new CompoundTag();
        page0.putString("raw", jsonObjLiteral);
        CompoundTag page1 = new CompoundTag();
        page1.putString("raw", jsonArrLiteral);
        ListTag pages = new ListTag();
        pages.add(page0);
        pages.add(page1);
        CompoundTag title = new CompoundTag();
        title.putString("raw", "Notes");
        CompoundTag bookContent = new CompoundTag();
        bookContent.put("title", title);
        bookContent.putString("author", "Author");
        bookContent.put("pages", pages);
        CompoundTag rawBook = itemWithComponent("minecraft:written_book", "minecraft:written_book_content", bookContent);
        rawBook.putInt("DataVersion", current);

        assertEquals(0, ValueInputData.detectLegacyStackVersion(rawBook));
        ItemStack book = readItem(lookup, rawBook);
        assertEquals(Items.WRITTEN_BOOK, book.getItem());

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        ValueOutputData writer = new ValueOutputData(out);
        writer.putItem("Sword", sword);
        writer.putItem("Book", book);
        CompoundTag saved = out.buildResult();
        assertEquals(current, saved.getIntOr("DataVersion", 0));

        ValueInputData reader = readerFor(lookup, saved, 0);
        ItemStack loadedSword = reader.getItemOrEmpty("Sword");
        assertEquals(jsonObjLiteral, loadedSword.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(jsonArrLiteral, loadedSword.get(DataComponents.LORE).lines().get(0).getString());
        assertEquals(jsonObjLiteral, loadedSword.get(DataComponents.LORE).lines().get(1).getString());

        var loadedPages = reader.getItemOrEmpty("Book").get(DataComponents.WRITTEN_BOOK_CONTENT).pages();
        assertEquals(jsonObjLiteral, loadedPages.get(0).raw().getString());
        assertEquals(jsonArrLiteral, loadedPages.get(1).raw().getString());
    }

    @Test
    void preservesLiteralJsonShapedNameWithStampedCurrentDataVersion() {
        var lookup = createLookup();
        int current = currentVersion();
        String literalJson = "{\"text\":\"literal\"}";

        ItemStack original = new ItemStack(Items.DIAMOND_SWORD);
        original.set(DataComponents.CUSTOM_NAME, Component.literal(literalJson));

        // saveSingleItemStack layout with stamped DataVersion.
        TagValueOutput singleOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        singleOut.putInt("DataVersion", current);
        singleOut.store("root", ItemStack.CODEC, original);
        CompoundTag savedSingle = singleOut.buildResult();
        assertEquals(current, savedSingle.getIntOr("DataVersion", 0));

        var singleIn = TagValueInput.create(ProblemReporter.DISCARDING, lookup, savedSingle);
        ItemStack loadedSingle = ValueInputData.readSavedItem(
                singleIn.child("root").orElseThrow(), savedSingle.getIntOr("DataVersion", 0));
        assertEquals(literalJson, loadedSingle.get(DataComponents.CUSTOM_NAME).getString());

        // DataBlockEntity saveAdditional/loadAdditional layout with stamped DataVersion.
        TagValueOutput beOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        beOut.putInt("DataVersion", current);
        new ValueOutputData(beOut).putItem("DisplayItem", original);
        CompoundTag savedBe = beOut.buildResult();
        assertEquals(current, savedBe.getIntOr("DataVersion", 0));

        var beIn = TagValueInput.create(ProblemReporter.DISCARDING, lookup, savedBe);
        ItemStack loadedBe = new ValueInputData(beIn, beIn.getIntOr("DataVersion", 0)).getItemOrEmpty("DisplayItem");
        assertEquals(literalJson, loadedBe.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void preservesUnstampedLiteralQuotedAndJsonArrayCustomNames() {
        var lookup = createLookup();
        for (String name : new String[]{"\"hello\"", "[\"a\",\"b\"]"}) {
            CompoundTag stack = itemWithComponent("minecraft:diamond_sword",
                    "minecraft:custom_name", StringTag.valueOf(name));
            assertEquals(0, ValueInputData.detectLegacyStackVersion(stack, 0));

            ItemStack loadedSingle = readItem(lookup, stack, 0);
            assertEquals(Items.DIAMOND_SWORD, loadedSingle.getItem());
            assertEquals(name, loadedSingle.get(DataComponents.CUSTOM_NAME).getString());

            CompoundTag holder = new CompoundTag();
            holder.put("DisplayItem", stack);
            var in = TagValueInput.create(ProblemReporter.DISCARDING, lookup, holder);
            ItemStack loadedBe = new ValueInputData(in, in.getIntOr("DataVersion", 0)).getItemOrEmpty("DisplayItem");
            assertEquals(Items.DIAMOND_SWORD, loadedBe.getItem());
            assertEquals(name, loadedBe.get(DataComponents.CUSTOM_NAME).getString());
        }
    }

    @Test
    void upgradesLegacyJsonStringAndArrayTextComponentsWhenDataVersionIsLegacy() {
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf("[\"\",{\"text\":\"Old Lore\"}]"));
        CompoundTag components = new CompoundTag();
        components.putString("minecraft:custom_name", "\"Old Blade\"");
        components.put("minecraft:lore", lore);
        CompoundTag stack = itemTag("minecraft:diamond_sword", 1, components);
        stack.putInt("DataVersion", 4189);

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(stack));
        assertTrue(ValueInputData.looksLikeJsonTextComponent("[\"\",{\"text\":\"Old Lore\"}]"));
        assertFalse(ValueInputData.looksLikeJsonTextComponent("[\"a\"]"));

        assertNotSame(stack, ValueInputData.upgradeStackTag(stack, currentVersion()));
        ItemStack loaded = readItem(createLookup(), stack);
        assertEquals(Items.DIAMOND_SWORD, loaded.getItem());
        assertEquals("Old Blade", loaded.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals("Old Lore", loaded.get(DataComponents.LORE).lines().get(0).getString());
    }

    @Test
    void upgradesUnstamped1211QuotedCustomNameViaFallbackDataVersion() {
        CompoundTag container = new CompoundTag();
        container.put("DisplayItem", itemWithComponent("minecraft:diamond_sword",
                "minecraft:custom_name", StringTag.valueOf("\"Old Blade\"")));

        ItemStack loaded = readerFor(createLookup(), container, ValueInputData.PRE_26_2_ITEM_VERSION)
                .getItemOrEmpty("DisplayItem");
        assertEquals(Items.DIAMOND_SWORD, loaded.getItem());
        assertEquals("Old Blade", loaded.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void upgradesNumericCustomModelDataToFloats() {
        CompoundTag stack = itemWithComponent("minecraft:stick", "minecraft:custom_model_data", IntTag.valueOf(42));
        assertEquals(3955, ValueInputData.detectLegacyStackVersion(stack));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, currentVersion());
        ListTag floats = componentsOf(upgraded).getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats");
        assertEquals(1, floats.size());
        assertEquals(42.0f, floats.getFloatOr(0, -1.0f));
    }

    @Test
    void upgradesGenericPrefixedAttributeModifier() {
        CompoundTag stack = itemWithComponent("minecraft:diamond_sword", "minecraft:attribute_modifiers",
                attributeModifiersTag(attributeModifier(
                        "minecraft:generic.attack_damage", "minecraft:base_attack_damage", 9.0)));

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(stack));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, currentVersion());
        ListTag upgradedModifiers = componentsOf(upgraded).getListOrEmpty("minecraft:attribute_modifiers");
        assertEquals(1, upgradedModifiers.size());
        assertEquals("minecraft:attack_damage", upgradedModifiers.getCompound(0).orElseThrow().getStringOr("type", ""));

        ItemStack loaded = readItem(createLookup(), stack);
        assertEquals(Items.DIAMOND_SWORD, loaded.getItem());
        assertEquals(1, loaded.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().size());
        assertEquals(9.0, loaded.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().get(0).modifier().amount());
    }

    @Test
    void upgrades1204HomemakerOffersPreservingCounts() {
        CompoundTag buy = legacyCountItem("minecraft:diamond", 12);
        CompoundTag buyB = legacyCountItem("minecraft:air", 1);
        CompoundTag confettiOffers = offersTag(offerRecipe(
                buy.copy(), buyB.copy(), legacyCountItem("buildscape:confetti", 32)));

        CompoundTag upgradedConfetti = ValueInputData.upgradeLegacyOffersTag(
                confettiOffers, currentVersion(), ValueInputData.PRE_26_2_ITEM_VERSION);
        assertNotNull(upgradedConfetti);
        CompoundTag upgradedRecipe = upgradedConfetti.getListOrEmpty("Recipes").getCompound(0).orElseThrow();
        assertFalse(upgradedRecipe.contains("buyB"), "air buyB should be dropped");
        assertEquals("minecraft:diamond", upgradedRecipe.getCompound("buy").orElseThrow().getStringOr("id", ""));
        assertEquals(12, upgradedRecipe.getCompound("buy").orElseThrow().getIntOr("count", 0));
        assertEquals("buildscape:confetti", upgradedRecipe.getCompound("sell").orElseThrow().getStringOr("id", ""));
        assertEquals(32, upgradedRecipe.getCompound("sell").orElseThrow().getIntOr("count", 0));

        CompoundTag vanillaOffers = offersTag(offerRecipe(
                buy.copy(), buyB.copy(), legacyCountItem("minecraft:emerald", 32)));
        MerchantOffers offers = readOffers(createLookup(), vanillaOffers, ValueInputData.PRE_26_2_ITEM_VERSION);
        assertBasicOffer(offers, Items.DIAMOND, 12, Items.EMERALD, 32);
        assertTrue(offers.get(0).getItemCostB().isEmpty());
    }

    @Test
    void preservesNestedCustomModelDataForShulkerAndBundle() {
        int current = currentVersion();

        CompoundTag shulkerExtra = new CompoundTag();
        shulkerExtra.putInt("minecraft:custom_model_data", 7);
        CompoundTag shulker = shulkerWithItems(shulkerExtra,
                itemWithComponent("minecraft:diamond_sword", "minecraft:custom_model_data", IntTag.valueOf(42)));

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(shulker));
        CompoundTag upgradedShulker = ValueInputData.upgradeStackTag(shulker, current);
        assertEquals(7.0f, componentsOf(upgradedShulker).getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f));
        assertEquals(42.0f, componentsOf(nestedContainerItem(upgradedShulker, 0))
                .getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f),
                "Inner shulker item custom_model_data must not be double-upgraded/zeroed");

        ItemStack loadedShulker = readItem(createLookup(), shulker);
        assertEquals(7.0f, loadedShulker.get(DataComponents.CUSTOM_MODEL_DATA).getFloat(0));
        assertEquals(42.0f, readContainerItems(loadedShulker).get(0).get(DataComponents.CUSTOM_MODEL_DATA).getFloat(0));

        CompoundTag bundleExtra = new CompoundTag();
        bundleExtra.putInt("minecraft:custom_model_data", 11);
        CompoundTag bundle = bundleWithItems(bundleExtra,
                itemWithComponent("minecraft:stick", "minecraft:custom_model_data", IntTag.valueOf(99)));

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(bundle));
        CompoundTag upgradedBundle = ValueInputData.upgradeStackTag(bundle, current);
        assertEquals(11.0f, componentsOf(upgradedBundle).getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f));
        assertEquals(99.0f, componentsOf(componentsOf(upgradedBundle).getListOrEmpty("minecraft:bundle_contents")
                .getCompound(0).orElseThrow()).getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f),
                "Inner bundle item custom_model_data must not be double-upgraded/zeroed");
    }

    @Test
    void upgradesAllLegacyAttributePrefixesAnd1206UuidModifiers() {
        int current = currentVersion();

        CompoundTag prefixedStack = itemWithComponent("minecraft:diamond_pickaxe", "minecraft:attribute_modifiers",
                attributeModifiersTag(
                        attributeModifier("minecraft:player.block_interaction_range", "minecraft:reach_bonus", 1.5),
                        attributeModifier("zombie.spawn_reinforcements", "minecraft:reinforce_bonus", 0.25)));

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(prefixedStack));
        ListTag upgradedPrefixedList = componentsOf(ValueInputData.upgradeStackTag(prefixedStack, current))
                .getListOrEmpty("minecraft:attribute_modifiers");
        assertEquals("minecraft:block_interaction_range",
                upgradedPrefixedList.getCompound(0).orElseThrow().getStringOr("type", ""));
        assertEquals("minecraft:spawn_reinforcements",
                upgradedPrefixedList.getCompound(1).orElseThrow().getStringOr("type", ""));

        // 1.20.6 uuid-style modifier combined with numeric custom_model_data must pick version 3837.
        UUID baseDamageUuid = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
        CompoundTag uuidModifier = new CompoundTag();
        uuidModifier.putString("type", "minecraft:generic.attack_damage");
        uuidModifier.putIntArray("uuid", UUIDUtil.uuidToIntArray(baseDamageUuid));
        uuidModifier.putString("name", "Weapon modifier");
        uuidModifier.putDouble("amount", 8.0);
        uuidModifier.putString("operation", "add_value");
        uuidModifier.putString("slot", "mainhand");

        CompoundTag uuidComp = new CompoundTag();
        uuidComp.put("minecraft:attribute_modifiers", attributeModifiersTag(uuidModifier));
        uuidComp.putInt("minecraft:custom_model_data", 5);
        CompoundTag uuidStack = itemTag("minecraft:diamond_sword", 1, uuidComp);

        assertEquals(3837, ValueInputData.detectLegacyStackVersion(uuidStack));
        CompoundTag upgradedUuidComp = componentsOf(ValueInputData.upgradeStackTag(uuidStack, current));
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
        CompoundTag rareStack = itemWithComponent("minecraft:diamond_sword",
                "minecraft:custom_name", StringTag.valueOf("[Rare]"));

        assertEquals(0, ValueInputData.detectLegacyStackVersion(rareStack, ValueInputData.PRE_26_2_ITEM_VERSION));
        assertFalse(ValueInputData.looksLikeJsonTextComponent("[Rare]"));

        CompoundTag container = new CompoundTag();
        container.put("DisplayItem", rareStack);
        ItemStack loaded = readerFor(createLookup(), container, ValueInputData.PRE_26_2_ITEM_VERSION)
                .getItemOrEmpty("DisplayItem");
        assertEquals("[Rare]", loaded.get(DataComponents.CUSTOM_NAME).getString());

        CompoundTag stamped4189 = rareStack.copy();
        stamped4189.putInt("DataVersion", ValueInputData.PRE_26_2_ITEM_VERSION);
        assertEquals(0, ValueInputData.detectLegacyStackVersion(stamped4189));

        for (String literal : new String[]{"[1]", "{text:hi}"}) {
            CompoundTag candidate = stamped4189.copy();
            componentsOf(candidate).putString("minecraft:custom_name", literal);
            assertEquals(0, ValueInputData.detectLegacyStackVersion(candidate));
        }

        CompoundTag validQuotedArray = stamped4189.copy();
        componentsOf(validQuotedArray).putString("minecraft:custom_name", "[\"Rare\"]");
        assertEquals(ValueInputData.PRE_26_2_ITEM_VERSION, ValueInputData.detectLegacyStackVersion(validQuotedArray));
    }

    @Test
    void dropsEmptyBuyBCompoundInHomemakerOffers() {
        CompoundTag offers = offersTag(offerRecipe(
                itemTag("minecraft:emerald", 1), new CompoundTag(), itemTag("minecraft:apple", 2)));

        CompoundTag upgraded = ValueInputData.upgradeLegacyOffersTag(
                offers, currentVersion(), ValueInputData.PRE_26_2_ITEM_VERSION);
        assertNotNull(upgraded);
        assertFalse(upgraded.getListOrEmpty("Recipes").getCompound(0).orElseThrow().contains("buyB"),
                "empty {} buyB should be dropped");

        MerchantOffers parsed = readOffers(createLookup(), offers, ValueInputData.PRE_26_2_ITEM_VERSION);
        assertBasicOffer(parsed, Items.EMERALD, 1, Items.APPLE, 2);
        assertTrue(parsed.get(0).getItemCostB().isEmpty());
    }

    @Test
    void preservesLegacyBuyBWhenCountIsOmitted() {
        CompoundTag buyB = itemWithComponent("minecraft:diamond", "minecraft:custom_model_data", IntTag.valueOf(7));
        buyB.remove("count");
        CompoundTag offers = offersTag(offerRecipe(
                itemTag("minecraft:emerald", 1), buyB, itemTag("minecraft:apple", 2)));

        CompoundTag upgraded = ValueInputData.upgradeLegacyOffersTag(
                offers, currentVersion(), ValueInputData.PRE_26_2_ITEM_VERSION);
        assertNotNull(upgraded);
        CompoundTag upgradedRecipe = upgraded.getListOrEmpty("Recipes").getCompound(0).orElseThrow();
        assertTrue(upgradedRecipe.contains("buyB"), "valid buyB with omitted count should be preserved");
        CompoundTag upgradedBuyB = upgradedRecipe.getCompound("buyB").orElseThrow();
        assertEquals("minecraft:diamond", upgradedBuyB.getStringOr("id", ""));
        assertEquals(1, upgradedBuyB.getIntOr("count", 1));
        assertEquals(7.0f, componentsOf(upgradedBuyB).getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f));

        MerchantOffers parsed = readOffers(createLookup(), offers, ValueInputData.PRE_26_2_ITEM_VERSION);
        assertBasicOffer(parsed, Items.EMERALD, 1, Items.APPLE, 2);
        assertTrue(parsed.get(0).getItemCostB().isPresent(), "parsed buyB with omitted count should be preserved");
        assertEquals(Items.DIAMOND, parsed.get(0).getItemCostB().get().item().value());
        assertEquals(1, parsed.get(0).getItemCostB().get().count());
    }

    private static CompoundTag makeLegacyDecoratedPot() {
        ListTag decorations = new ListTag();
        decorations.add(StringTag.valueOf("minecraft:angler_pottery_sherd"));
        return itemWithComponent("minecraft:decorated_pot", "minecraft:pot_decorations", decorations);
    }

    private static CompoundTag makeLegacyCanBreakPickaxe() {
        CompoundTag blockPred = new CompoundTag();
        blockPred.putString("blocks", "minecraft:stone");
        ListTag predicates = new ListTag();
        predicates.add(blockPred);
        CompoundTag canBreak = new CompoundTag();
        canBreak.put("predicates", predicates);
        canBreak.putBoolean("show_in_tooltip", true);
        return itemWithComponent("minecraft:diamond_pickaxe", "minecraft:can_break", canBreak);
    }

    private static CompoundTag makeLegacyFireResistantStick() {
        return itemWithComponent("minecraft:stick", "minecraft:fire_resistant", new CompoundTag());
    }

    private static void assertUpgradedLegacyTrio(ItemStack loadedPot, ItemStack loadedPickaxe, ItemStack loadedStick,
            CompoundTag upgradedPot, CompoundTag upgradedPickaxe, CompoundTag upgradedStick) {
        // 26.2 keeps pot_decorations in ListTag form.
        assertTrue(componentsOf(upgradedPot).get("minecraft:pot_decorations") instanceof ListTag,
                "26.2 pot_decorations should remain a ListTag");
        assertEquals(Items.DECORATED_POT, loadedPot.getItem());
        assertEquals(Items.ANGLER_POTTERY_SHERD,
                loadedPot.get(DataComponents.POT_DECORATIONS).back().orElseThrow());

        assertTrue(componentsOf(upgradedPickaxe).get("minecraft:can_break") instanceof ListTag,
                "can_break should be unwrapped to a ListTag");
        assertEquals(Items.DIAMOND_PICKAXE, loadedPickaxe.getItem());
        assertNotNull(loadedPickaxe.get(DataComponents.CAN_BREAK));

        CompoundTag stickComp = componentsOf(upgradedStick);
        assertFalse(stickComp.contains("minecraft:fire_resistant"));
        assertEquals("#minecraft:is_fire",
                stickComp.getCompound("minecraft:damage_resistant").orElseThrow().getStringOr("types", ""));
        assertEquals(Items.STICK, loadedStick.getItem());
        assertNotNull(loadedStick.get(DataComponents.DAMAGE_RESISTANT));
    }

    @Test
    void upgradesRenamedShulkerAndBundleWithNestedLegacyItems() {
        int current = currentVersion();
        var lookup = createLookup();

        CompoundTag boxExtra = new CompoundTag();
        boxExtra.putString("minecraft:custom_name", "{\"text\":\"Renamed Box\"}");
        CompoundTag shulker = shulkerWithItems(boxExtra,
                makeLegacyDecoratedPot(), makeLegacyCanBreakPickaxe(), makeLegacyFireResistantStick());

        CompoundTag upgradedShulker = ValueInputData.upgradeStackTag(shulker, current);
        ItemStack loadedShulker = readItem(lookup, shulker);
        assertEquals("Renamed Box", loadedShulker.get(DataComponents.CUSTOM_NAME).getString());
        var containerItems = readContainerItems(loadedShulker);
        assertUpgradedLegacyTrio(containerItems.get(0), containerItems.get(1), containerItems.get(2),
                nestedContainerItem(upgradedShulker, 0),
                nestedContainerItem(upgradedShulker, 1),
                nestedContainerItem(upgradedShulker, 2));

        CompoundTag bundleExtra = new CompoundTag();
        bundleExtra.putString("minecraft:custom_name", "{\"text\":\"Renamed Bundle\"}");
        CompoundTag bundle = bundleWithItems(bundleExtra,
                makeLegacyDecoratedPot(), makeLegacyCanBreakPickaxe(), makeLegacyFireResistantStick());

        ListTag upgradedContents = componentsOf(ValueInputData.upgradeStackTag(bundle, current))
                .getListOrEmpty("minecraft:bundle_contents");
        ItemStack loadedBundle = readItem(lookup, bundle);
        assertEquals("Renamed Bundle", loadedBundle.get(DataComponents.CUSTOM_NAME).getString());
        List<ItemStack> bundleItems = loadedBundle.get(DataComponents.BUNDLE_CONTENTS).itemCopyStream().toList();
        assertEquals(3, bundleItems.size());
        assertUpgradedLegacyTrio(bundleItems.get(0), bundleItems.get(1), bundleItems.get(2),
                upgradedContents.getCompound(0).orElseThrow(),
                upgradedContents.getCompound(1).orElseThrow(),
                upgradedContents.getCompound(2).orElseThrow());
    }

    @Test
    void upgradesStandaloneUnnestedLegacyComponentItems() {
        int current = currentVersion();
        var lookup = createLookup();

        CompoundTag pot = makeLegacyDecoratedPot();
        assertEquals(0, ValueInputData.detectLegacyStackVersion(pot),
                "26.2 list-format pot_decorations must not false-positive as legacy");
        ItemStack loadedPot = readItem(lookup, pot);

        CompoundTag pickaxe = makeLegacyCanBreakPickaxe();
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(pickaxe));
        CompoundTag upgradedPickaxe = ValueInputData.upgradeStackTag(pickaxe, current);
        ItemStack loadedPickaxe = readItem(lookup, pickaxe);

        CompoundTag stick = makeLegacyFireResistantStick();
        assertEquals(3955, ValueInputData.detectLegacyStackVersion(stick));
        CompoundTag upgradedStick = ValueInputData.upgradeStackTag(stick, current);
        ItemStack loadedStick = readItem(lookup, stick);

        assertUpgradedLegacyTrio(loadedPot, loadedPickaxe, loadedStick,
                pot, upgradedPickaxe, upgradedStick);

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:stick", "minecraft:hide_tooltip", new CompoundTag())));
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:stick", "minecraft:hide_additional_tooltip", new CompoundTag())));

        CompoundTag jbVal = new CompoundTag();
        jbVal.putString("song", "minecraft:cat");
        jbVal.putBoolean("show_in_tooltip", false);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:music_disc_cat", "minecraft:jukebox_playable", jbVal)));
        assertEquals(0, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:music_disc_cat", "minecraft:jukebox_playable",
                        StringTag.valueOf("minecraft:cat"))));
        assertEquals(0, ValueInputData.detectLegacyStackVersion(
                itemWithComponent("minecraft:filled_map", "minecraft:map_color", IntTag.valueOf(0x112233))),
                "26.2 still supports DataComponents.MAP_COLOR");
    }

    @Test
    void preservesUnstampedModernItemsWithJsonObjectLiteralNames() {
        var lookup = createLookup();
        for (String name : new String[]{"{}", "{\"a\":1}"}) {
            assertFalse(ValueInputData.looksLikeJsonTextComponent(name));
            CompoundTag sword = itemWithComponent("minecraft:diamond_sword",
                    "minecraft:custom_name", StringTag.valueOf(name));
            assertEquals(0, ValueInputData.detectLegacyStackVersion(sword));
            assertEquals(0, ValueInputData.detectLegacyStackVersion(sword, ValueInputData.PRE_26_2_ITEM_VERSION),
                    "Non-text JSON object literal must not trigger legacy upgrade even with legacy parent DV: " + name);
            assertEquals(name, readItem(lookup, sword).get(DataComponents.CUSTOM_NAME).getString());
        }
    }

    @Test
    void preservesExplicitDataVersionOnNestedStackInsideLegacyParent() {
        int current = currentVersion();
        String literalName = "{\"text\":\"literal\"}";
        CompoundTag modernSword = itemWithComponent("minecraft:diamond_sword",
                "minecraft:custom_name", StringTag.valueOf(literalName));
        modernSword.putInt("DataVersion", current);

        CompoundTag shulkerExtra = new CompoundTag();
        shulkerExtra.putString("minecraft:custom_name", "{\"text\":\"Old Box\"}");
        CompoundTag shulker = shulkerWithItems(shulkerExtra, modernSword);

        CompoundTag upgraded = ValueInputData.upgradeStackTag(shulker, current);
        assertEquals(literalName, componentsOf(nestedContainerItem(upgraded, 0))
                .getStringOr("minecraft:custom_name", ""),
                "Explicitly stamped nested modern stack must not inherit parent upgrade floor");

        ItemStack loadedShulker = readItem(createLookup(), shulker);
        assertEquals("Old Box", loadedShulker.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(literalName, readContainerItems(loadedShulker).get(0).get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void preservesModernNestedStackInsideLegacyParent() {
        int current = currentVersion();
        String literalName = "{\"text\":\"literal\"}";
        CompoundTag modernSwordComp = new CompoundTag();
        modernSwordComp.put("minecraft:custom_model_data", cmdCompound(2.0f));
        modernSwordComp.putString("minecraft:custom_name", literalName);
        CompoundTag modernSword = itemTag("minecraft:diamond_sword", 1, modernSwordComp);

        CompoundTag shulkerExtra = new CompoundTag();
        shulkerExtra.putInt("minecraft:custom_model_data", 42);
        CompoundTag shulker = shulkerWithItems(shulkerExtra, modernSword);

        assertEquals(3955, ValueInputData.detectLegacyStackVersion(shulker));
        CompoundTag upgraded = ValueInputData.upgradeStackTag(shulker, current);
        assertEquals(42.0f, componentsOf(upgraded).getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f));
        CompoundTag upgradedSwordComp = componentsOf(nestedContainerItem(upgraded, 0));
        assertEquals(2.0f, upgradedSwordComp.getCompound("minecraft:custom_model_data").orElseThrow()
                .getListOrEmpty("floats").getFloatOr(0, -1.0f),
                "Modern nested custom_model_data must be preserved intact");
        assertEquals(literalName, upgradedSwordComp.getStringOr("minecraft:custom_name", ""),
                "Modern nested literal JSON-shaped name must not be rewritten");

        ItemStack loadedShulker = readItem(createLookup(), shulker);
        assertEquals(42.0f, loadedShulker.get(DataComponents.CUSTOM_MODEL_DATA).getFloat(0));
        ItemStack loadedSword = readContainerItems(loadedShulker).get(0);
        assertEquals(2.0f, loadedSword.get(DataComponents.CUSTOM_MODEL_DATA).getFloat(0));
        assertEquals(literalName, loadedSword.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void preservesModernCanBreakAndCanPlaceOnWithComponentPredicates() {
        int current = currentVersion();
        for (String componentKey : new String[]{"minecraft:can_break", "minecraft:can_place_on"}) {
            CompoundTag subPredicates = new CompoundTag();
            subPredicates.putInt("minecraft:damage", 0);
            CompoundTag singlePredicate = new CompoundTag();
            singlePredicate.putString("blocks", "minecraft:chest");
            singlePredicate.put("predicates", subPredicates);

            CompoundTag stack = itemWithComponent("minecraft:diamond_pickaxe", componentKey, singlePredicate);
            stack.putInt("DataVersion", current);

            assertEquals(0, ValueInputData.detectLegacyStackVersion(stack, current),
                    "Modern " + componentKey + " single predicate with compound predicates must not be detected as legacy");
            CompoundTag kept = componentsOf(ValueInputData.upgradeStackTag(stack, current, current))
                    .getCompound(componentKey).orElseThrow();
            assertEquals("minecraft:chest", kept.getStringOr("blocks", ""),
                    "Modern " + componentKey + " block restriction must remain intact");
            assertTrue(kept.get("predicates") instanceof CompoundTag,
                    "Modern " + componentKey + " component predicates compound must remain intact");
        }
    }
}
