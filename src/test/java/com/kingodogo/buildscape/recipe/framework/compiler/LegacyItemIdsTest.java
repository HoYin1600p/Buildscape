package com.kingodogo.buildscape.recipe.framework.compiler;

import com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader;
import com.kingodogo.buildscape.recipe.framework.cache.BinaryRecipeCache;
import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import com.kingodogo.buildscape.recipe.framework.validation.RecipeValidator;
import com.kingodogo.buildscape.util.CommonId;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyItemIdsTest {

    private static final Predicate<CommonId> HAS_IRON_CHAIN_ONLY = id ->
            "minecraft".equals(id.getNamespace())
                    && ("iron_chain".equals(id.getPath())
                    || "stick".equals(id.getPath())
                    || "ancient_steel_chain".equals(id.getPath()));

    private static final Predicate<CommonId> HAS_LEGACY_CHAIN = id ->
            "minecraft".equals(id.getNamespace())
                    && ("chain".equals(id.getPath()) || "iron_chain".equals(id.getPath()));

    private static final Predicate<CommonId> HAS_NEITHER = id -> false;

    @Test
    void remapsChainOnlyWhenMissingAndIronChainExists() {
        assertEquals("minecraft:iron_chain", LegacyItemIds.remapIfMissing("minecraft:chain", HAS_IRON_CHAIN_ONLY));
        assertEquals("minecraft:chain", LegacyItemIds.remapIfMissing("minecraft:chain", HAS_LEGACY_CHAIN));
        assertEquals("minecraft:chain", LegacyItemIds.remapIfMissing("minecraft:chain", HAS_NEITHER));
        assertEquals("#minecraft:chain", LegacyItemIds.remapIfMissing("#minecraft:chain", HAS_IRON_CHAIN_ONLY));
    }

    @Test
    void remapsCompactJsonArrayAndJsonObjectIngredients() {
        assertEquals("[minecraft:iron_chain,minecraft:stick]",
                LegacyItemIds.remapIngredientString("[minecraft:chain,minecraft:stick]", HAS_IRON_CHAIN_ONLY));
        assertEquals("[\"minecraft:iron_chain\",{\"item\":\"minecraft:iron_chain\"}]",
                LegacyItemIds.remapIngredientString("[\"minecraft:chain\",{\"item\":\"minecraft:chain\"}]", HAS_IRON_CHAIN_ONLY));
        assertEquals("{\"item\":\"minecraft:iron_chain\"}",
                LegacyItemIds.remapIngredientString("{\"item\":\"minecraft:chain\"}", HAS_IRON_CHAIN_ONLY));
    }

    @Test
    void remapsCompiledRecipeFieldsAndPassesPreValidation() {
        RecipeIR.CompiledRecipe stonecutting = new RecipeIR.CompiledRecipe(
                "buildscape:ancient_steel_chain_from_chain",
                "stonecutting",
                "",
                0,
                0,
                List.of(),
                "minecraft:chain",
                "",
                "minecraft:ancient_steel_chain",
                1,
                "",
                0f,
                0,
                0
        );
        RecipeValidator validator = new RecipeValidator(HAS_IRON_CHAIN_ONLY);
        assertFalse(validator.validateCompiled(stonecutting));

        RecipeIR.CompiledRecipe remapped = LegacyItemIds.remapCompiled(stonecutting, validator::hasItem);
        assertEquals("minecraft:iron_chain", remapped.input());
        assertTrue(validator.validateCompiled(remapped));

        assertSame(stonecutting, LegacyItemIds.remapCompiled(stonecutting, HAS_LEGACY_CHAIN));
    }

    @Test
    void remapsShapedIngredientsAndAddition() {
        RecipeIR.CompiledRecipe recipe = new RecipeIR.CompiledRecipe(
                "buildscape:test_remap",
                "smithing",
                "",
                0,
                0,
                List.of("{\"item\":\"minecraft:chain\"}", "[minecraft:chain,minecraft:stick]"),
                "minecraft:chain",
                "minecraft:chain",
                "minecraft:chain",
                1,
                "",
                0f,
                0,
                0
        );
        RecipeIR.CompiledRecipe remapped = LegacyItemIds.remapCompiled(recipe, HAS_IRON_CHAIN_ONLY);
        assertEquals("minecraft:iron_chain", remapped.input());
        assertEquals("minecraft:iron_chain", remapped.addition());
        assertEquals("minecraft:iron_chain", remapped.resultItem());
        assertEquals("{\"item\":\"minecraft:iron_chain\"}", remapped.ingredients().get(0));
        assertEquals("[minecraft:iron_chain,minecraft:stick]", remapped.ingredients().get(1));
    }

    @Test
    void roundTripsLegacyChainThroughBinaryRecipeCache() throws IOException {
        RecipeIR.CompiledRecipe stonecutting = new RecipeIR.CompiledRecipe(
                "buildscape:ancient_steel_chain_from_chain",
                "stonecutting",
                "",
                0,
                0,
                List.of(),
                "minecraft:chain",
                "",
                "minecraft:ancient_steel_chain",
                1,
                "",
                0f,
                0,
                0
        );
        byte[] bytes = BinaryRecipeCache.serializeCache("test-hash", List.of(stonecutting));
        List<RecipeIR.CompiledRecipe> loaded = BinaryRecipeCache.loadCacheFromStream(
                new ByteArrayInputStream(bytes),
                "test-hash",
                new RecipeValidator(HAS_IRON_CHAIN_ONLY)
        );
        assertEquals(1, loaded.size());
        assertEquals("minecraft:iron_chain", loaded.get(0).input());
    }

    @Test
    void localCacheKeyIncludesVersionCluster() {
        String base = "abc123";
        String oldKey = BuildScapeRecipeLoader.localCacheKey(base, "minecraft1211");
        String newKey = BuildScapeRecipeLoader.localCacheKey(base, "minecraft263");
        assertNotEquals(oldKey, newKey);
        assertEquals(base, BuildScapeRecipeLoader.localCacheKey(base, ""));
        assertEquals(base, BuildScapeRecipeLoader.localCacheKey(base, null));
    }
}
