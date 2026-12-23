package com.kingodogo.buildscape.recipe.framework.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeManagerInjectorPolicyTest {
    private record DummyRecipe(String type, String id, String source) {}

    @AfterEach
    void cleanup() {
        RecipeManagerInjector.setDisabledIds(Set.of());
    }

    @Test
    void existingIdWinsOverPackInMergeIndexesGeneric() {
        DummyRecipe datapack = new DummyRecipe("crafting", "buildscape:test", "datapack");
        DummyRecipe pack = new DummyRecipe("crafting", "buildscape:test", "pack");
        DummyRecipe added = new DummyRecipe("crafting", "buildscape:added", "pack");

        var merged = RecipeManagerInjector.mergeIndexesGeneric(
                Map.of("crafting", Map.of(datapack.id(), datapack)),
                Map.of(datapack.id(), datapack),
                List.of(pack, added),
                DummyRecipe::type,
                DummyRecipe::id
        );

        assertEquals("datapack", merged.byName().get("buildscape:test").source());
        assertEquals("pack", merged.byName().get("buildscape:added").source());
    }

    @Test
    void existingIdWinsOverPackInMergeById() {
        DummyRecipe datapack = new DummyRecipe("crafting", "buildscape:test", "datapack");
        DummyRecipe pack = new DummyRecipe("crafting", "buildscape:test", "pack");
        DummyRecipe added = new DummyRecipe("crafting", "buildscape:added", "pack");

        Map<String, DummyRecipe> merged = RecipeManagerInjector.mergeById(
                List.of(datapack),
                List.of(pack, added),
                DummyRecipe::id
        );

        assertEquals("datapack", merged.get("buildscape:test").source());
        assertEquals("pack", merged.get("buildscape:added").source());
    }

    @Test
    void loadsAndSkipsDisabledRecipes(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("disabled_recipes.json");
        Files.writeString(file, "{\"disabled\":[\"buildscape:blocked\"]}", StandardCharsets.UTF_8);

        Set<String> loaded = RecipeManagerInjector.loadDisabledIds(file);
        assertTrue(loaded.contains("buildscape:blocked"));
        assertTrue(RecipeManagerInjector.isDisabled("buildscape:blocked"));
        assertFalse(RecipeManagerInjector.isDisabled("buildscape:allowed"));

        DummyRecipe blocked = new DummyRecipe("crafting", "buildscape:blocked", "pack");
        DummyRecipe allowed = new DummyRecipe("crafting", "buildscape:allowed", "pack");
        Map<String, DummyRecipe> merged = RecipeManagerInjector.mergeById(
                List.of(),
                List.of(blocked, allowed),
                DummyRecipe::id
        );

        assertFalse(merged.containsKey("buildscape:blocked"));
        assertTrue(merged.containsKey("buildscape:allowed"));
    }
}
