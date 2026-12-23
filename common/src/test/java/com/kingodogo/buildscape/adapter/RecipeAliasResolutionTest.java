package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Regression tests verifying 26.4 retired item IDs resolve to their vanilla equivalents instead of air. */
@Tag("needs-vanilla-minecraft")
class RecipeAliasResolutionTest {
    private static Method removedItemReplacement;

    @BeforeAll
    static void bootstrapMinecraft() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (DataComponentInitializers.PendingComponents<?> pending
                : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())) {
            pending.apply();
        }
        removedItemReplacement = PlatformAdapterBase.class.getDeclaredMethod("removedItemReplacement", CommonId.class);
        removedItemReplacement.setAccessible(true);
    }

    private static Item resolveRemoved(CommonId id) throws Exception {
        return (Item) removedItemReplacement.invoke(null, id);
    }

    @Test
    void retiredBuildscapeIdsAliasToVanillaItems() throws Exception {
        assertEquals(Items.MUD_BRICKS, resolveRemoved(new CommonId("buildscape", "mud_bricks")));
        assertEquals(Items.PINK_PETALS, resolveRemoved(new CommonId("buildscape", "pink_petal")));
        assertEquals(Items.RED_SHRUB, resolveRemoved(new CommonId("buildscape", "red_bush")));
        assertEquals(Items.POPLAR_LOG, resolveRemoved(new CommonId("buildscape", "poplar_log")));
        assertEquals(Items.ICICLE, resolveRemoved(new CommonId("buildscape", "icicle")));

        Item lightningRod = resolveRemoved(new CommonId("buildscape", "copper_rod"));
        assertNotNull(lightningRod, "buildscape:copper_rod must resolve to minecraft:lightning_rod");
        assertNotEquals(Items.AIR, lightningRod);
        assertEquals("minecraft:lightning_rod", BuiltInRegistries.ITEM.getKey(lightningRod).toString());

        Item shortDryGrass = resolveRemoved(new CommonId("buildscape", "dry_grass"));
        assertNotNull(shortDryGrass, "buildscape:dry_grass must resolve to minecraft:short_dry_grass");
        assertNotEquals(Items.AIR, shortDryGrass);
        assertEquals("minecraft:short_dry_grass", BuiltInRegistries.ITEM.getKey(shortDryGrass).toString());
    }

    @Test
    void unknownBuildscapeItemReturnsNullInsteadOfAir() throws Exception {
        assertNull(resolveRemoved(new CommonId("buildscape", "nonexistent_round3_probe_item")));
    }

    @Test
    void vanillaReplacementLookupWorksInReverseForCounterpartCheck() throws Exception {
        assertEquals(Items.MUD_BRICKS, BuiltInRegistries.ITEM.getValue(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "mud_bricks")));
    }

    @Test
    void recipeFactoryResolvesRetiredBuildscapeIdsViaPlatformAdapter() throws Exception {
        Method parseResult = RecipeFactory.class.getDeclaredMethod("parseResult", String.class, String.class, int.class, String.class);
        parseResult.setAccessible(true);
        Object mudTemplate = parseResult.invoke(null, "buildscape:test_mud_alias", "buildscape:mud_bricks", 2, null);
        assertNotNull(mudTemplate, "RecipeFactory.parseResult must resolve retired buildscape:mud_bricks to vanilla");
        net.minecraft.world.item.ItemStackTemplate stackTemplate = (net.minecraft.world.item.ItemStackTemplate) mudTemplate;
        assertEquals(Items.MUD_BRICKS, stackTemplate.item().value());
        assertEquals(2, stackTemplate.count());

        Method parseIngredient = RecipeFactory.class.getDeclaredMethod("parseIngredient", String.class);
        parseIngredient.setAccessible(true);
        Object ing = parseIngredient.invoke(null, "buildscape:poplar_log");
        assertNotNull(ing, "RecipeFactory.parseIngredient must resolve retired buildscape:poplar_log to vanilla");
        net.minecraft.world.item.crafting.Ingredient ingredient = (net.minecraft.world.item.crafting.Ingredient) ing;
        assertEquals(true, ingredient.test(new net.minecraft.world.item.ItemStack(Items.POPLAR_LOG)));

        Object icicleIng = parseIngredient.invoke(null, "buildscape:icicle");
        assertNotNull(icicleIng, "RecipeFactory.parseIngredient must resolve retired buildscape:icicle to vanilla");
        net.minecraft.world.item.crafting.Ingredient icicleIngredient = (net.minecraft.world.item.crafting.Ingredient) icicleIng;
        assertEquals(true, icicleIngredient.test(new net.minecraft.world.item.ItemStack(Items.ICICLE)));
    }

    @Test
    void recipeFactoryResolvesJsonIngredientAliasesAndEmptySlots() throws Exception {
        assertEquals(true, RecipeFactory.isEmptySlot(null));
        assertEquals(true, RecipeFactory.isEmptySlot(""));
        assertEquals(true, RecipeFactory.isEmptySlot("  "));
        assertEquals(true, RecipeFactory.isEmptySlot("{}"));
        assertEquals(true, RecipeFactory.isEmptySlot("air"));
        assertEquals(true, RecipeFactory.isEmptySlot("minecraft:air"));
        assertEquals(false, RecipeFactory.isEmptySlot("MC:stone"));

        assertEquals("minecraft:stone", RecipeFactory.resolveJsonItemValue("MC:stone"));
        assertEquals("c:planks", RecipeFactory.resolveJsonTagValue("F:planks"));
        assertEquals("c:planks", RecipeFactory.resolveJsonTagValue("#F:planks"));
        assertEquals("minecraft:netherite_ingot", RecipeFactory.resolveAlias("MC:netherite_ingot"));

        Method parseIngredient = RecipeFactory.class.getDeclaredMethod("parseIngredient", String.class);
        parseIngredient.setAccessible(true);
        assertNull(parseIngredient.invoke(null, "{}"));
        Object jsonIng = parseIngredient.invoke(null, "{\"item\":\"MC:stone\"}");
        assertNotNull(jsonIng, "JSON object ingredient must resolve MC: alias");
        net.minecraft.world.item.crafting.Ingredient ingredient = (net.minecraft.world.item.crafting.Ingredient) jsonIng;
        assertEquals(true, ingredient.test(new net.minecraft.world.item.ItemStack(Items.STONE)));
    }
}
