package com.kingodogo.buildscape.recipe.framework.compiler;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import com.kingodogo.buildscape.recipe.framework.parser.StreamingRecipeParser;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.function.Predicate;
import com.kingodogo.buildscape.recipe.framework.util.ShapedPatternTrimmer;
import com.kingodogo.buildscape.recipe.framework.validation.RecipeValidator;
import com.kingodogo.buildscape.util.CommonId;

import java.util.*;

public class BuildScapeRecipeCompiler {

    private static final int MAX_CONDITION_DEPTH = 8;

    private final Predicate<String> modLoaded;

    public BuildScapeRecipeCompiler() {
        this(modid -> Services.PLATFORM.isModLoaded(modid), Services.isVersionCluster("minecraft1182"));
    }

    BuildScapeRecipeCompiler(Predicate<String> modLoaded) {
        this(modLoaded, false);
    }

    private BuildScapeRecipeCompiler(Predicate<String> modLoaded, boolean referencePack) {
        this.modLoaded = Objects.requireNonNull(modLoaded);
        this.aliasResolver = new AliasResolver(referencePack ? "forge" : "c");
        this.familyExpander = new FamilyExpander(templateEngine, referencePack);
    }

    private final AliasResolver aliasResolver;
    private final TemplateEngine templateEngine = new TemplateEngine();
    private final FamilyExpander familyExpander;
    private final RecipeValidator validator = new RecipeValidator();
    private final RecipeIdAllocator recipeIds = new RecipeIdAllocator();
    private final StonecuttingCycleValidator cycles = new StonecuttingCycleValidator();

    public static record CompileResult(
            List<RecipeIR.CompiledRecipe> recipes,
            int totalProcessed,
            int totalGeneratedFromFamilies
    ) {}

    public CompileResult compileCategory(RecipeIR.CategoryPack pack) {
        return compileCategory(pack, true);
    }

    public CompileResult compileCategory(RecipeIR.CategoryPack pack, boolean validateCycles) {
        List<RecipeIR.CompiledRecipe> compiledRecipes = new ArrayList<>();

        if (pack == null) {
            return new CompileResult(compiledRecipes, 0, 0);
        }

        if (validateCycles) {
            cycles.addCategory(pack);
            cycles.validate();
        }

        aliasResolver.registerAliases(pack.aliases());
        templateEngine.registerTemplates(pack.templates());

        int familyCount = 0;
        if (pack.families() != null) {
            for (RecipeIR.FamilySpec family : pack.families()) {
                try {
                    List<RecipeIR.RecipeSpec> familyRecipes = familyExpander.expandFamily(family);
                    familyCount += familyRecipes.size();
                    for (RecipeIR.RecipeSpec spec : familyRecipes) {
                        RecipeIR.CompiledRecipe recipe = compileSingleRecipe(pack.category(), spec);
                        if (recipe != null) {
                            compiledRecipes.add(recipe);
                        }
                    }
                } catch (Exception e) {
                    BuildscapeCommon.LOGGER.warn("BDRE Compiler: Exception expanding family base [{}]", family.base(), e);
                }
            }
        }

        int directCount = 0;
        if (pack.recipes() != null) {
            for (RecipeIR.RecipeSpec spec : pack.recipes()) {
                directCount++;
                try {
                    RecipeIR.CompiledRecipe recipe = compileSingleRecipe(pack.category(), spec);
                    if (recipe != null) {
                        compiledRecipes.add(recipe);
                    }
                } catch (Exception e) {
                    BuildscapeCommon.LOGGER.warn("BDRE Compiler: Exception compiling single recipe [{}]", spec.id(), e);
                }
            }
        }

        BuildscapeCommon.LOGGER.debug(
                "BDRE Compiled Category [{}] - Total: {} (Direct: {}, Family Generated: {})",
                pack.category(), compiledRecipes.size(), directCount, familyCount
        );

        return new CompileResult(compiledRecipes, directCount + familyCount, familyCount);
    }

    public RecipeIR.CompiledRecipe compileSingleRecipe(String category, RecipeIR.RecipeSpec spec) {
        if (spec == null) return null;
        if (spec.rawJson() != null) {
            try {
                JsonObject json = JsonParser.parseString(spec.rawJson()).getAsJsonObject();
                if (!conditionsMet(json.get("conditions"), modLoaded)
                        || !conditionsMet(json.get("neoforge:conditions"), modLoaded)
                        || !conditionsMet(json.get("fabric:load_conditions"), modLoaded)) return null;
                if ("forge:conditional".equals(spec.type()) || "neoforge:conditional".equals(spec.type())) {
                    if (!json.has("recipes") || !json.get("recipes").isJsonArray()) return null;
                    for (JsonElement element : json.getAsJsonArray("recipes")) {
                        JsonObject entry = element.getAsJsonObject();
                        if (conditionsMet(entry.get("conditions"), modLoaded)
                                && conditionsMet(entry.get("neoforge:conditions"), modLoaded)
                                && conditionsMet(entry.get("fabric:load_conditions"), modLoaded)) {
                            if (!entry.has("recipe") || !entry.get("recipe").isJsonObject()) return null;
                            JsonObject recipe = entry.getAsJsonObject("recipe").deepCopy();
                            if (isVanillaRecipeType(recipe)) return compileVanillaPassthrough(category, spec, recipe);
                            if (!recipe.has("id") && spec.id() != null) recipe.addProperty("id", spec.id());
                            String categoryJson = "{\"recipes\":[" + recipe + "]}";
                            var parsed = StreamingRecipeParser.parseCategory(category, new java.io.StringReader(categoryJson));
                            return compileSingleRecipe(category, parsed.recipes().get(0));
                        }
                    }
                    return null;
                }
            } catch (java.io.IOException | RuntimeException exception) {
                BuildscapeCommon.LOGGER.warn("BDRE Compiler: Invalid recipe conditions for [{}]", spec.id(), exception);
                return null;
            }
        }
        if ("confetti_configure".equalsIgnoreCase(spec.type()) || "buildscape:confetti_configure".equalsIgnoreCase(spec.type())) {
            return new RecipeIR.CompiledRecipe(
                    BuildscapeCommon.MOD_ID + ":autogen/special/confetti_configure",
                    "confetti_configure", "", 0, 0, List.of(), "", "", "minecraft:air", 1, "", 0f, 0, 0
            );
        }
        if ("clear_shulker_filters".equalsIgnoreCase(spec.type()) || "buildscape:clear_shulker_filters".equalsIgnoreCase(spec.type())) {
            return new RecipeIR.CompiledRecipe(
                    BuildscapeCommon.MOD_ID + ":autogen/special/clear_shulker_filters",
                    "clear_shulker_filters", "", 0, 0, List.of(), "", "", "minecraft:air", 1, "", 0f, 0, 0
            );
        }
        if ("saw_template_attach".equalsIgnoreCase(spec.type()) || "buildscape:saw_template_attach".equalsIgnoreCase(spec.type())) {
            return new RecipeIR.CompiledRecipe(
                    BuildscapeCommon.MOD_ID + ":autogen/special/saw_template_attach",
                    "saw_template_attach", "", 0, 0, List.of(), "", "", "minecraft:air", 1, "", 0f, 0, 0
            );
        }

        if (!validator.validate(spec, aliasResolver)) {
            return null;
        }

        String allocatedId = recipeIds.allocate(category, spec, aliasResolver);
        CommonId recipeId = CommonId.tryParse(allocatedId);
        if (recipeId == null) {
            BuildscapeCommon.LOGGER.warn("BDRE Compiler: Invalid recipe resource location path: {}", allocatedId);
            return null;
        }

        if (validator.checkDuplicate(recipeId)) {
            return null;
        }

        String resultItem = LegacyItemIds.remapIfMissing(
                aliasResolver.resolveString(spec.result() != null ? spec.result().item() : "minecraft:air"),
                validator::hasItem);
        int resultCount = spec.result() != null ? spec.result().count() : 1;
        String resultNbt = (spec.result() != null && spec.result().nbt() != null) ? spec.result().nbt() : "";
        String group = spec.group() != null ? spec.group() : "";
        String recipeType = spec.type() != null ? spec.type().toLowerCase(Locale.ROOT) : category.toLowerCase(Locale.ROOT);
        if (recipeType.startsWith("buildscape:")) recipeType = recipeType.substring("buildscape:".length());

        switch (recipeType) {
            case "shaped" -> {
                return compileShaped(recipeId.toString(), group, spec, resultItem, resultCount, resultNbt, false);
            }
            case "shapeless", "haze_bush_dye", "jar_contents_copy" -> {
                return compileShapeless(recipeId.toString(), group, spec, resultItem, resultCount, resultNbt, false);
            }
            case "shaped_durability" -> {
                return compileShaped(recipeId.toString(), group, spec, resultItem, resultCount, resultNbt, true);
            }
            case "shapeless_durability" -> {
                return compileShapeless(recipeId.toString(), group, spec, resultItem, resultCount, resultNbt, true);
            }
            case "stonecutting" -> {
                String input = resolveIngredientSpec(spec.input());
                return new RecipeIR.CompiledRecipe(recipeId.toString(), "stonecutting", group, 0, 0, List.of(), input, "", resultItem, resultCount, resultNbt, 0f, 0, 0);
            }
            case "smelting" -> {
                String input = resolveIngredientSpec(spec.input());
                return new RecipeIR.CompiledRecipe(recipeId.toString(), "smelting", group, 0, 0, List.of(), input, "", resultItem, resultCount, resultNbt, spec.experience(), spec.cookingTime(), 0);
            }
            case "blasting" -> {
                String input = resolveIngredientSpec(spec.input());
                return new RecipeIR.CompiledRecipe(recipeId.toString(), "blasting", group, 0, 0, List.of(), input, "", resultItem, resultCount, resultNbt, spec.experience(), spec.cookingTime(), 0);
            }
            case "smoking" -> {
                String input = resolveIngredientSpec(spec.input());
                return new RecipeIR.CompiledRecipe(recipeId.toString(), "smoking", group, 0, 0, List.of(), input, "", resultItem, resultCount, resultNbt, spec.experience(), spec.cookingTime(), 0);
            }
            case "campfire", "campfire_cooking" -> {
                String input = resolveIngredientSpec(spec.input());
                return new RecipeIR.CompiledRecipe(recipeId.toString(), "campfire", group, 0, 0, List.of(), input, "", resultItem, resultCount, resultNbt, spec.experience(), spec.cookingTime(), 0);
            }
            case "smithing" -> {
                String input = resolveIngredientSpec(spec.input());
                String addition = (spec.ingredients() != null && !spec.ingredients().isEmpty())
                        ? resolveIngredientSpec(spec.ingredients().get(0)) : "";
                return new RecipeIR.CompiledRecipe(recipeId.toString(), "smithing", group, 0, 0, List.of(), input, addition, resultItem, resultCount, resultNbt, 0f, 0, 0);
            }
            default -> {
                BuildscapeCommon.LOGGER.warn("BDRE Compiler: Unknown recipe type '{}' for id {}", recipeType, recipeId);
                return null;
            }
        }
    }

    /** Type of a recipe that BDRE hands to the loader's own RecipeManager path instead of compiling it. */
    public static final String VANILLA_JSON_TYPE = "vanilla_json";

    /** True for a namespaced recipe type that BDRE does not compile itself (for example botanypots:crop). */
    private static boolean isVanillaRecipeType(JsonObject recipe) {
        if (!recipe.has("type") || !recipe.get("type").isJsonPrimitive()) return false;
        String type = recipe.get("type").getAsString().toLowerCase(Locale.ROOT);
        return type.indexOf(':') > 0 && !type.startsWith("buildscape:");
    }

    /**
     * Keeps a conditional recipe of another mod's type as JSON (in {@code input}); the version adapter deserializes
     * it through the vanilla recipe serializers, as 4.1.3 did.
     */
    private RecipeIR.CompiledRecipe compileVanillaPassthrough(String category, RecipeIR.RecipeSpec spec, JsonObject recipe) {
        String json = recipe.toString();
        String path = spec.id() != null ? spec.id().replace(':', '_')
                : Integer.toUnsignedString(json.hashCode());
        String allocated = "buildscape:" + ("autogen/" + category + "/" + path).toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9/._-]", "_");
        CommonId recipeId = CommonId.tryParse(allocated);
        if (recipeId == null || validator.checkDuplicate(recipeId)) return null;
        return new RecipeIR.CompiledRecipe(recipeId.toString(), VANILLA_JSON_TYPE, "", 0, 0, List.of(), json, "",
                "minecraft:air", 1, "", 0f, 0, 0);
    }

    static boolean conditionsMet(JsonElement conditions, Predicate<String> modLoaded) {
        if (conditions == null) return true;
        if (!conditions.isJsonArray()) return false;
        for (JsonElement element : conditions.getAsJsonArray()) {
            if (!element.isJsonObject()
                    || !Boolean.TRUE.equals(conditionMet(element.getAsJsonObject(), modLoaded, 0))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns null for a condition that cannot be evaluated. Negating it stays null, so an unknown or malformed
     * condition can never enable a recipe.
     */
    private static Boolean conditionMet(JsonObject condition, Predicate<String> modLoaded, int depth) {
        if (depth >= MAX_CONDITION_DEPTH) return null;
        String type = stringValue(condition.has("type") ? condition.get("type") : condition.get("condition"));
        if (type == null) return null;
        return switch (type) {
            case "forge:mod_loaded", "neoforge:mod_loaded" -> isLoaded(condition.get("modid"), modLoaded);
            case "fabric:all_mods_loaded" -> condition.has("values")
                    ? modsLoaded(condition.get("values"), modLoaded, false)
                    : isLoaded(condition.get("modid"), modLoaded);
            case "fabric:any_mod_loaded" -> condition.has("values")
                    ? modsLoaded(condition.get("values"), modLoaded, true)
                    : isLoaded(condition.get("modid"), modLoaded);
            case "forge:true", "neoforge:true" -> Boolean.TRUE;
            case "forge:false", "neoforge:false" -> Boolean.FALSE;
            case "forge:not", "neoforge:not", "fabric:not" -> negate(condition, modLoaded, depth);
            case "forge:and", "neoforge:and", "fabric:and" ->
                    combine(condition.get("values"), modLoaded, depth, false);
            case "forge:or", "neoforge:or", "fabric:or" ->
                    combine(condition.get("values"), modLoaded, depth, true);
            default -> null;
        };
    }

    private static Boolean negate(JsonObject condition, Predicate<String> modLoaded, int depth) {
        JsonElement nested = condition.has("value") ? condition.get("value") : condition.get("condition");
        Boolean result = nested != null && nested.isJsonObject()
                ? conditionMet(nested.getAsJsonObject(), modLoaded, depth + 1)
                : combine(condition.get("values"), modLoaded, depth, false);
        return result == null ? null : !result;
    }

    /** AND ({@code any} false) or OR ({@code any} true) over a non-empty array of condition objects. */
    private static Boolean combine(JsonElement values, Predicate<String> modLoaded, int depth, boolean any) {
        if (values == null || !values.isJsonArray() || values.getAsJsonArray().size() == 0) return null;
        for (JsonElement value : values.getAsJsonArray()) {
            if (!value.isJsonObject()) return null;
        }
        boolean unknown = false;
        for (JsonElement value : values.getAsJsonArray()) {
            Boolean result = conditionMet(value.getAsJsonObject(), modLoaded, depth + 1);
            if (result == null) {
                unknown = true;
            } else if (result == any) {
                return any;
            }
        }
        return unknown ? null : !any;
    }

    private static Boolean modsLoaded(JsonElement values, Predicate<String> modLoaded, boolean any) {
        if (!values.isJsonArray()) return null;
        boolean unknown = false;
        for (JsonElement value : values.getAsJsonArray()) {
            Boolean result = isLoaded(value, modLoaded);
            if (result == null) {
                unknown = true;
            } else if (result == any) {
                return any;
            }
        }
        return unknown ? null : !any;
    }

    private static String stringValue(JsonElement element) {
        return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
    }

    private static Boolean isLoaded(JsonElement modid, Predicate<String> modLoaded) {
        String id = stringValue(modid);
        if (id == null || id.isBlank()) return null;
        try {
            return modLoaded.test(id);
        } catch (RuntimeException | LinkageError exception) {
            BuildscapeCommon.LOGGER.warn("BDRE Compiler: Unable to test recipe condition", exception);
            return null;
        }
    }

    private RecipeIR.CompiledRecipe compileShaped(String id, String group, RecipeIR.RecipeSpec spec, String resultItem, int resultCount, String resultNbt, boolean durability) {
        List<String> patternList = spec.pattern();
        if (patternList == null || patternList.isEmpty()) return null;
        int height = patternList.size();
        int width = 0;
        for (String line : patternList) {
            width = Math.max(width, line.length());
        }

        Map<Character, String> keyMap = new HashMap<>();
        if (spec.keys() != null) {
            for (Map.Entry<String, String> entry : spec.keys().entrySet()) {
                if (entry.getKey().length() > 0) {
                    char c = entry.getKey().charAt(0);
                    String ingStr = resolveIngredientSpec(entry.getValue());
                    keyMap.put(c, ingStr);
                }
            }
        }

        List<String> ingredients = new ArrayList<>(width * height);
        for (int i = 0; i < width * height; i++) {
            ingredients.add("");
        }

        for (int row = 0; row < height; row++) {
            String line = patternList.get(row);
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                if (c != ' ') {
                    String ing = keyMap.getOrDefault(c, "");
                    ingredients.set(row * width + col, ing);
                }
            }
        }

        ShapedPatternTrimmer.TrimmedStrings trimmed = ShapedPatternTrimmer.trimStrings(width, height, ingredients);
        return new RecipeIR.CompiledRecipe(
                id,
                durability ? "shaped_durability" : "shaped",
                group,
                trimmed.width(),
                trimmed.height(),
                trimmed.ingredients(),
                "",
                "",
                resultItem,
                resultCount,
                resultNbt,
                0f,
                0,
                durability ? 1 : 0
        );
    }

    private RecipeIR.CompiledRecipe compileShapeless(String id, String group, RecipeIR.RecipeSpec spec, String resultItem, int resultCount, String resultNbt, boolean durability) {
        List<String> ingredients = new ArrayList<>();
        if (spec.ingredients() != null) {
            for (String ingStr : spec.ingredients()) {
                String ing = resolveIngredientSpec(ingStr);
                if (!ing.isEmpty()) {
                    ingredients.add(ing);
                }
            }
        }
        String specType = spec.type() == null ? "" : spec.type().toLowerCase(java.util.Locale.ROOT).replaceFirst("^buildscape:", "");
        String shapelessType = specType.equals("haze_bush_dye") || specType.equals("jar_contents_copy") ? specType : "shapeless";
        return new RecipeIR.CompiledRecipe(
                id,
                durability ? "shapeless_durability" : shapelessType,
                group,
                0,
                0,
                ingredients,
                "",
                "",
                resultItem,
                resultCount,
                resultNbt,
                0f,
                0,
                durability ? 1 : 0
        );
    }

    private String resolveIngredientSpec(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String resolved;
        if (raw.startsWith("{")) {
            resolved = raw;
        } else if (raw.startsWith("[")) {
            String inner = raw.substring(1).stripLeading();
            resolved = (inner.startsWith("{") || inner.startsWith("\""))
                    ? raw
                    : RecipeCacheGenerator.resolveIngredientJson(raw, aliasResolver);
        } else {
            resolved = aliasResolver.resolveString(raw);
        }
        return LegacyItemIds.remapIngredientString(resolved, validator::hasItem);
    }
    public void clear() {
        validator.clear();
        recipeIds.clear();
        cycles.clear();
    }
}
