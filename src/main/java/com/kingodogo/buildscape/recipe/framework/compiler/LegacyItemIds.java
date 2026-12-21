package com.kingodogo.buildscape.recipe.framework.compiler;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import com.kingodogo.buildscape.util.CommonId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Data-driven table of vanilla item IDs renamed in newer Minecraft versions.
 * Applied before validation on both the compiler and binary cache read paths
 * so recipes remain valid and cacheable without changing older versions.
 */
public final class LegacyItemIds {

    private static final Map<String, String> RENAMES = Map.of(
            "minecraft:chain", "minecraft:iron_chain"
    );

    private LegacyItemIds() {
    }

    public static String remapIfMissing(String id, Predicate<CommonId> itemExists) {
        if (id == null || id.isEmpty() || id.startsWith("#")) {
            return id;
        }
        String replacement = RENAMES.get(id);
        if (replacement == null) {
            return id;
        }
        CommonId oldId = CommonId.tryParse(id);
        CommonId newId = CommonId.tryParse(replacement);
        if (oldId != null && newId != null && !itemExists.test(oldId) && itemExists.test(newId)) {
            return replacement;
        }
        return id;
    }

    private static boolean mayContainLegacyId(String value) {
        for (String key : RENAMES.keySet()) {
            if (value.contains(key)) {
                return true;
            }
        }
        return false;
    }

    public static String remapIngredientString(String value, Predicate<CommonId> itemExists) {
        if (value == null || value.isBlank() || !mayContainLegacyId(value)) {
            return value;
        }
        if (value.startsWith("[") && value.endsWith("]")) {
            String inner = value.substring(1, value.length() - 1).trim();
            if (inner.isEmpty()) {
                return value;
            }
            if (inner.startsWith("\"") || inner.startsWith("{")) {
                try {
                    JsonElement parsed = JsonParser.parseString(value);
                    if (!parsed.isJsonArray()) {
                        return value;
                    }
                    JsonArray array = parsed.getAsJsonArray();
                    boolean changed = false;
                    for (int i = 0; i < array.size(); i++) {
                        JsonElement entry = array.get(i);
                        if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
                            String raw = entry.getAsString();
                            String remapped = remapIfMissing(raw, itemExists);
                            if (!remapped.equals(raw)) {
                                array.set(i, new JsonPrimitive(remapped));
                                changed = true;
                            }
                        } else if (entry.isJsonObject()) {
                            if (remapIngredientJsonObject(entry.getAsJsonObject(), itemExists)) {
                                changed = true;
                            }
                        }
                    }
                    return changed ? array.toString() : value;
                } catch (RuntimeException ignored) {
                    return value;
                }
            }
            String[] parts = inner.split(",");
            boolean changed = false;
            StringBuilder out = new StringBuilder("[");
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) {
                    out.append(',');
                }
                String trimmed = parts[i].trim();
                String remapped = remapIfMissing(trimmed, itemExists);
                if (!remapped.equals(trimmed)) {
                    changed = true;
                }
                out.append(remapped);
            }
            out.append(']');
            return changed ? out.toString() : value;
        }
        if (value.startsWith("{")) {
            try {
                JsonElement parsed = JsonParser.parseString(value);
                if (parsed.isJsonObject() && remapIngredientJsonObject(parsed.getAsJsonObject(), itemExists)) {
                    return parsed.toString();
                }
            } catch (RuntimeException ignored) {
                return value;
            }
            return value;
        }
        return remapIfMissing(value, itemExists);
    }

    private static boolean remapIngredientJsonObject(JsonObject object, Predicate<CommonId> itemExists) {
        if (!object.has("item")) {
            return false;
        }
        JsonElement itemEl = object.get("item");
        if (!itemEl.isJsonPrimitive() || !itemEl.getAsJsonPrimitive().isString()) {
            return false;
        }
        String raw = itemEl.getAsString();
        String remapped = remapIfMissing(raw, itemExists);
        if (!remapped.equals(raw)) {
            object.addProperty("item", remapped);
            return true;
        }
        return false;
    }

    public static RecipeIR.CompiledRecipe remapCompiled(RecipeIR.CompiledRecipe recipe, Predicate<CommonId> itemExists) {
        if (recipe == null) {
            return null;
        }
        String newInput = remapIngredientString(recipe.input(), itemExists);
        String newAddition = remapIngredientString(recipe.addition(), itemExists);
        String newResult = remapIfMissing(recipe.resultItem(), itemExists);
        List<String> origIngredients = recipe.ingredients();
        List<String> newIngredients = origIngredients;
        boolean ingChanged = false;
        if (origIngredients != null && !origIngredients.isEmpty()) {
            List<String> copy = new ArrayList<>(origIngredients.size());
            for (String ing : origIngredients) {
                String remapped = remapIngredientString(ing, itemExists);
                if (!remapped.equals(ing)) {
                    ingChanged = true;
                }
                copy.add(remapped);
            }
            if (ingChanged) {
                newIngredients = copy;
            }
        }
        if (!ingChanged
                && java.util.Objects.equals(newInput, recipe.input())
                && java.util.Objects.equals(newAddition, recipe.addition())
                && java.util.Objects.equals(newResult, recipe.resultItem())) {
            return recipe;
        }
        return new RecipeIR.CompiledRecipe(
                recipe.id(),
                recipe.type(),
                recipe.group(),
                recipe.width(),
                recipe.height(),
                newIngredients,
                newInput,
                newAddition,
                newResult,
                recipe.resultCount(),
                recipe.resultNbt(),
                recipe.experience(),
                recipe.cookingTime(),
                recipe.damageAmount()
        );
    }
}
