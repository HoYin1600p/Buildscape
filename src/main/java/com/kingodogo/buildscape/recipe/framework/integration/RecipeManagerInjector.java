package com.kingodogo.buildscape.recipe.framework.integration;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.platform.Services;
import com.google.common.collect.ImmutableMap;
import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import net.minecraft.world.item.crafting.RecipeManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class RecipeManagerInjector {

    private static volatile Set<String> disabledIds = Collections.emptySet();

    private RecipeManagerInjector() {
    }

    public static void setDisabledIds(Set<String> ids) {
        if (ids == null || ids.isEmpty()) {
            disabledIds = Collections.emptySet();
        } else {
            disabledIds = Collections.unmodifiableSet(new HashSet<>(ids));
        }
    }

    public static Set<String> getDisabledIds() {
        return disabledIds;
    }

    public static boolean isDisabled(String recipeId) {
        return recipeId != null && disabledIds.contains(recipeId);
    }

    public static Set<String> loadDisabledIds(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            setDisabledIds(Collections.emptySet());
            return Collections.emptySet();
        }
        try {
            JsonElement root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            Set<String> loaded = new HashSet<>();
            JsonArray arr = null;
            if (root.isJsonArray()) {
                arr = root.getAsJsonArray();
            } else if (root.isJsonObject() && root.getAsJsonObject().has("disabled")
                    && root.getAsJsonObject().get("disabled").isJsonArray()) {
                arr = root.getAsJsonObject().getAsJsonArray("disabled");
            }
            if (arr != null) {
                for (JsonElement elem : arr) {
                    if (elem.isJsonPrimitive()) {
                        String val = elem.getAsString().trim();
                        if (!val.isEmpty()) loaded.add(val);
                    }
                }
            }
            setDisabledIds(loaded);
            return loaded;
        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to read disabled_recipes.json from {}: {}", path, e.getMessage());
            setDisabledIds(Collections.emptySet());
            return Collections.emptySet();
        }
    }

    public record Indexes<T, K, R>(Map<T, Map<K, R>> byType, Map<K, R> byName) {
    }

    /** Copy vanilla indexes. Existing IDs win over pack recipes (datapack override); disabled IDs are skipped. */
    public static <T, K, R> Indexes<T, K, R> mergeIndexesGeneric(
            Map<T, ? extends Map<K, ? extends R>> existingByType,
            Map<K, ? extends R> existingByName,
            Collection<? extends R> newRecipes,
            Function<? super R, ? extends T> type,
            Function<? super R, ? extends K> id) {
        Map<T, Map<K, R>> byType = new LinkedHashMap<>();
        if (existingByType != null) {
            existingByType.forEach((recipeType, recipes) -> byType.put(recipeType, new LinkedHashMap<>(recipes)));
        }
        Map<K, R> byName = new LinkedHashMap<>();
        if (existingByName != null) byName.putAll(existingByName);
        if (newRecipes != null) {
            for (R recipe : newRecipes) {
                if (recipe == null) continue;
                K recipeId = id.apply(recipe);
                if (recipeId == null || byName.containsKey(recipeId) || isDisabled(String.valueOf(recipeId))) {
                    continue;
                }
                T recipeType = type.apply(recipe);
                byName.put(recipeId, recipe);
                byType.computeIfAbsent(recipeType, ignored -> new LinkedHashMap<>()).put(recipeId, recipe);
            }
        }
        Map<T, Map<K, R>> immutableByType = new LinkedHashMap<>();
        byType.forEach((recipeType, recipes) -> immutableByType.put(recipeType, ImmutableMap.copyOf(recipes)));
        return new Indexes<>(ImmutableMap.copyOf(immutableByType), ImmutableMap.copyOf(byName));
    }

    /** Native recipe IDs differ between clusters; adapters supply their ID accessor. Existing IDs win. */
    public static <K, R> Map<K, R> mergeById(Collection<? extends R> existingRecipes,
            Collection<? extends R> newRecipes, Function<? super R, ? extends K> id) {
        Map<K, R> merged = new LinkedHashMap<>();
        if (existingRecipes != null) {
            for (R recipe : existingRecipes) {
                if (recipe != null) {
                    K key = id.apply(recipe);
                    if (key != null) merged.put(key, recipe);
                }
            }
        }
        if (newRecipes != null) {
            for (R recipe : newRecipes) {
                if (recipe == null) continue;
                K key = id.apply(recipe);
                if (key == null || merged.containsKey(key) || isDisabled(String.valueOf(key))) continue;
                merged.put(key, recipe);
            }
        }
        return merged;
    }

    public static void inject(RecipeManager recipeManager, List<RecipeIR.CompiledRecipe> newRecipes) {
        if (recipeManager == null || newRecipes == null || newRecipes.isEmpty()) {
            return;
        }
        Path configDir = Services.PLATFORM.getConfigDir();
        if (configDir != null) {
            loadDisabledIds(configDir.resolve("buildscape").resolve("disabled_recipes.json"));
        }
        List<RecipeIR.CompiledRecipe> filtered = disabledIds.isEmpty()
                ? newRecipes
                : newRecipes.stream().filter(r -> r != null && !isDisabled(r.id())).toList();
        if (filtered.isEmpty()) {
            return;
        }
        try {
            Services.PLATFORM.injectRecipes(recipeManager, filtered);
        } catch (RuntimeException | LinkageError exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error(
                    "BDRE Injector: Critical failure injecting recipes into RecipeManager", exception);
        }
    }
}
