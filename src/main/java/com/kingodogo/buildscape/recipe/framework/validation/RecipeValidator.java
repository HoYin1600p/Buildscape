package com.kingodogo.buildscape.recipe.framework.validation;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.recipe.framework.compiler.AliasResolver;
import com.kingodogo.buildscape.recipe.framework.compiler.ShapedRecipeSymbols;
import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Predicate;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.BuildscapeCommon;

@SuppressWarnings("PMD.CompareObjectsWithEquals")
public class RecipeValidator {

    private final Set<CommonId> registeredIds = new HashSet<>();
    private final Predicate<CommonId> itemExists;

    public RecipeValidator() {
        this(RecipeValidator::registryHasItem);
    }

    public RecipeValidator(Predicate<CommonId> itemExists) {
        this.itemExists = itemExists;
    }

    /** Validates cached IR without binding tags or constructing native recipes. */
    public boolean validateCompiled(RecipeIR.CompiledRecipe recipe) {
        String reason = invalidReason(recipe);
        if (reason == null) return true;
        if (reason.startsWith("result is a retired id:") || reason.startsWith("result resolves to air:")) {
            BuildscapeCommon.LOGGER.debug("BDRE: Dropped recipe {}: {}", recipe.id(), reason);
        } else {
            BuildscapeCommon.LOGGER.warn("BDRE: Dropped recipe {}: {}", recipe.id(), reason);
        }
        return false;
    }

    private String invalidReason(RecipeIR.CompiledRecipe recipe) {
        if (parseId(recipe.id()) == null) return "invalid recipe id";
        String type = normalizeType(recipe.type());
        if (type.equals("confetti_configure") || type.equals("clear_shulker_filters") || type.equals("saw_template_attach")) return null;
        if (type.equals("vanilla_json")) {
            try {
                return JsonParser.parseString(recipe.input()).isJsonObject() ? null : "vanilla recipe json is not an object";
            } catch (RuntimeException exception) {
                return "invalid vanilla recipe json";
            }
        }
        CommonId result = parseId(recipe.resultItem());
        if (result == null || !hasItem(result)) return "result resolves to air: " + recipe.resultItem();
        String soleInput = type.equals("stonecutting") ? recipe.input()
                : type.equals("shapeless") && recipe.ingredients().size() == 1 ? recipe.ingredients().get(0) : null;
        if (isRetiredResult(result) && !isAllowedRetiredConversion(result, soleInput, recipe.resultCount())) {
            return "result is a retired id: " + recipe.resultItem();
        }
        boolean shaped = type.equals("shaped") || type.equals("shaped_durability");
        if (shaped || type.equals("shapeless") || type.equals("shapeless_durability") || type.equals("haze_bush_dye")
                || type.equals("jar_contents_copy")) {
            if (shaped && (recipe.width() < 1 || recipe.width() > 3 || recipe.height() < 1
                    || recipe.height() > 3 || recipe.ingredients().size() != recipe.width() * recipe.height())) {
                return "invalid shaped dimensions";
            }
            boolean occupied = false;
            for (String ingredient : recipe.ingredients()) {
                if (shaped && ingredient.isEmpty()) continue;
                if (!validCompiledIngredient(ingredient)) return "invalid ingredient: " + ingredient;
                occupied = true;
            }
            return occupied ? null : "all recipe slots are empty";
        }
        if (!validCompiledIngredient(recipe.input())) return "invalid input: " + recipe.input();
        if (type.equals("smithing") && !validCompiledIngredient(recipe.addition())) return "invalid smithing addition";
        return null;
    }

    private static String normalizeType(String type) {
        return type == null ? "" : type.toLowerCase(Locale.ROOT).replaceFirst("^(buildscape|minecraft):", "");
    }

    private boolean validCompiledIngredient(String value) {
        if (value == null || value.isBlank()) return false;
        if (value.startsWith("[")) {
            if (!value.endsWith("]")) return false;
            String inner = value.substring(1, value.length() - 1).trim();
            if (inner.isEmpty()) return false;
            if (inner.startsWith("\"") || inner.startsWith("{")) {
                try {
                    JsonElement json = JsonParser.parseString(value);
                    for (JsonElement entry : json.getAsJsonArray()) {
                        String ingredient = entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()
                                ? entry.getAsString() : entry.toString();
                        if (validCompiledIngredient(ingredient)) return true;
                    }
                    return false;
                } catch (RuntimeException exception) {
                    return false;
                }
            }
            // Compact alternative lists are not JSON. At least one alternative
            // must exist; tags remain valid before the reload binds their contents.
            AliasResolver aliases = new AliasResolver();
            for (String alternative : inner.split(",")) {
                if (validCompiledIngredient(aliases.resolveString(alternative.trim()))) return true;
            }
            return false;
        }
        if (value.startsWith("{")) {
            try {
                com.kingodogo.buildscape.recipe.framework.util.RecipePackFormatter.validateJson(value);
                var object = JsonParser.parseString(value).getAsJsonObject();
                if (!(object.has("item") ^ object.has("tag"))) return false;
                String member = object.has("item") ? "item" : "tag";
                JsonElement id = object.get(member);
                if (!id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) return false;
                return validCompiledIngredient((member.equals("tag") ? "#" : "") + id.getAsString());
            } catch (RuntimeException exception) {
                return false;
            }
        }
        if (value.startsWith("\"")) return false;
        boolean tag = value.startsWith("#");
        CommonId id = parseId(tag ? value.substring(1) : value);
        return id != null && (tag || hasItem(id));
    }

    public static List<RecipeIR.CompiledRecipe> filterCompiled(List<RecipeIR.CompiledRecipe> recipes) {
        RecipeValidator validator = new RecipeValidator();
        List<RecipeIR.CompiledRecipe> accepted = new ArrayList<>();
        for (RecipeIR.CompiledRecipe recipe : recipes) {
            if (recipe == null) continue;
            recipe = com.kingodogo.buildscape.recipe.framework.compiler.LegacyItemIds
                    .remapCompiled(recipe, validator::hasItem);
            if (validator.validateCompiled(recipe) && !validator.checkDuplicate(recipe.id())) {
                accepted.add(recipe);
            }
        }
        return accepted;
    }

    public boolean validate(RecipeIR.RecipeSpec spec, AliasResolver aliasResolver) {
        if (spec == null) {
            return false;
        }

        if (spec.result() == null || spec.result().item() == null || spec.result().item().isEmpty()) {
            return false;
        }

        String resultItemStr = com.kingodogo.buildscape.recipe.framework.compiler.LegacyItemIds
                .remapIfMissing(aliasResolver.resolveString(spec.result().item()), this::hasItem);
        CommonId resultLoc = parseId(resultItemStr);
        if (resultLoc == null || !hasItem(resultLoc)) {
            return false;
        }
        String type = normalizeType(spec.type());
        if (isRetiredResult(resultLoc)) {
            String soleInput = "stonecutting".equals(type) ? spec.input()
                    : "shapeless".equals(type) && spec.ingredients() != null
                    && spec.ingredients().size() == 1 ? spec.ingredients().get(0) : null;
            if (soleInput == null || !isAllowedRetiredConversion(resultLoc,
                    aliasResolver.resolveString(soleInput), spec.result().count())) {
                return false;
            }
        }

        if ("shapeless".equals(type) || "shapeless_durability".equals(type)
                || "haze_bush_dye".equals(type) || "jar_contents_copy".equals(type)) {
            if (spec.ingredients() == null || spec.ingredients().isEmpty()) {
                return false;
            }
            for (String ing : spec.ingredients()) {
                if (!validateIngredientSpec(ing, aliasResolver)) {
                    return false;
                }
            }
        } else if ("shaped".equals(type) || "shaped_durability".equals(type)) {
            if (spec.pattern() == null || spec.pattern().isEmpty() || spec.keys() == null || spec.keys().isEmpty()) {
                return false;
            }
            try {
                ShapedRecipeSymbols.validate(spec);
            } catch (IllegalArgumentException exception) {
                BuildscapeCommon.LOGGER.warn("BDRE: Rejected shaped recipe: {}", exception.getMessage());
                return false;
            }
            for (String ing : spec.keys().values()) {
                if (!validateIngredientSpec(ing, aliasResolver)) {
                    return false;
                }
            }
        } else if (spec.input() != null) {
            if (!validateIngredientSpec(spec.input(), aliasResolver)) {
                return false;
            }
        }

        if ("smithing".equals(type) && (spec.ingredients() == null || spec.ingredients().isEmpty()
                || !validateIngredientSpec(spec.ingredients().get(0), aliasResolver))) {
            return false;
        }

        return true;
    }

    public boolean checkDuplicate(Object recipeId) {
        CommonId commonId = recipeId instanceof CommonId id ? id : parseId(String.valueOf(recipeId));
        if (commonId == null) return true;
        if (registeredIds.contains(commonId)) {
            BuildscapeCommon.LOGGER.warn("BDRE: Duplicate recipe ID {} (keeping the first recipe)", commonId);
            return true;
        }
        registeredIds.add(commonId);
        return false;
    }

    private boolean validateIngredientSpec(String rawSpec, AliasResolver aliasResolver) {
        if (rawSpec == null || rawSpec.isEmpty()) {
            return false;
        }

        if (rawSpec.startsWith("{") || (rawSpec.startsWith("[") && rawSpec.length() > 1
                && (rawSpec.charAt(1) == '{' || rawSpec.charAt(1) == '"'))) {
            return validCompiledIngredient(com.kingodogo.buildscape.recipe.framework.compiler.LegacyItemIds
                    .remapIngredientString(rawSpec, this::hasItem));
        }

        if (rawSpec.startsWith("[") && rawSpec.endsWith("]")) {
            String alternatives = rawSpec.substring(1, rawSpec.length() - 1);
            for (String alternative : alternatives.split(",")) {
                if (validateIngredientSpec(alternative.trim(), aliasResolver)) {
                    return true;
                }
            }
            return false;
        }

        String resolved = com.kingodogo.buildscape.recipe.framework.compiler.LegacyItemIds
                .remapIfMissing(aliasResolver.resolveString(rawSpec), this::hasItem);
        if (resolved.startsWith("#")) {
            String tagId = resolved.substring(1);
            return parseId(tagId) != null;
        }
        CommonId loc = parseId(resolved);
        return loc != null && hasItem(loc);
    }

    private static final java.util.Map<String, Boolean> RETIRED_RESULTS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * getItem falls back to the replacement alias, so a retired buildscape result would resolve to the vanilla item
     * and duplicate its recipe. Ingredients may still use the fallback; results may not.
     */
    private static boolean isRetiredResult(CommonId id) {
        if (!"buildscape".equals(id.getNamespace())) return false;
        try {
            String cluster = Services.BLOCK_FACTORY.versionCluster();
            return RETIRED_RESULTS.computeIfAbsent(id.toString(),
                    key -> com.kingodogo.buildscape.registry.ContentRemovalPolicy.removes(cluster, key));
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Kept blocks must not be stranded when what they turn back into is retired: a vertical slab or stairs converts
     * 1-to-1 into its flat form, and a storage block unpacks into its item. Neither can duplicate anything.
     */
    private boolean isAllowedRetiredConversion(CommonId result, String input, int count) {
        CommonId source = parseId(soleItemId(input));
        if (source == null || !"buildscape".equals(source.getNamespace())) return false;
        String from = source.getPath();
        String to = result.getPath();
        boolean slab = from.endsWith("_vertical_slab") && to.endsWith("_slab") && !to.endsWith("_vertical_slab");
        boolean stairs = from.endsWith("_vertical_stairs") && to.endsWith("_stairs")
                && !to.endsWith("_vertical_stairs");
        boolean unpacking = count > 1 && from.equals(to + "_block");
        return ((count == 1 && (slab || stairs)) || unpacking) && hasItem(source) && !isRetiredResult(source);
    }

    /** Cached inputs are JSON ({@code {"item":...}}, possibly in a one-entry array); tags yield null. */
    private static String soleItemId(String input) {
        if (input == null || !(input.startsWith("{") || input.startsWith("["))) return input;
        try {
            JsonElement json = JsonParser.parseString(input);
            if (json.isJsonArray() && json.getAsJsonArray().size() == 1) json = json.getAsJsonArray().get(0);
            if (json.isJsonObject()) json = json.getAsJsonObject().get("item");
            return json != null && json.isJsonPrimitive() ? json.getAsString() : null;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    public boolean hasItem(CommonId loc) {
        return itemExists.test(loc);
    }

    private static boolean registryHasItem(CommonId loc) {
        try {
            Item item = Services.PLATFORM.getItem(loc);
            return item != null && item != Items.AIR;
        } catch (Throwable ignored) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Unable to resolve recipe result item", ignored);
            return false;
        }
    }

    public void clear() {
        registeredIds.clear();
    }

    private static CommonId parseId(String value) {
        if (value == null || value.isBlank()) return null;
        String[] parts = value.split(":", 2);
        String namespace = parts.length == 2 ? parts[0] : "minecraft";
        String path = parts.length == 2 ? parts[1] : parts[0];
        if (!namespace.matches("[a-z0-9_.-]+") || !path.matches("[a-z0-9/._-]+")) return null;
        return new CommonId(namespace, path);
    }
}
