package com.kingodogo.buildscape.adapter;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.kingodogo.buildscape.item.BuildersPouchItem;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.RegistrySupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public final class RecipeFactory {
    private static final RegistrySupplier<RecipeSerializer<HazeBushDyeRecipe>> HAZE_BUSH_DYE =
            Services.REGISTRY.registerRecipeSerializer("haze_bush_dye", HazeBushDyeSerializer::new);
    private static final RegistrySupplier<RecipeSerializer<JarContentsCopyRecipe>> JAR_CONTENTS_COPY =
            Services.REGISTRY.registerRecipeSerializer("jar_contents_copy", JarContentsCopySerializer::new);
    private static final RegistrySupplier<RecipeSerializer<ShapedDurabilityRecipe>> SHAPED_DURABILITY =
            Services.REGISTRY.registerRecipeSerializer("shaped_durability", ShapedDurabilitySerializer::new);
    private static final RegistrySupplier<RecipeSerializer<ShapelessDurabilityRecipe>> SHAPELESS_DURABILITY =
            Services.REGISTRY.registerRecipeSerializer("shapeless_durability", ShapelessDurabilitySerializer::new);
    private static final RegistrySupplier<RecipeSerializer<SawTemplateAttachRecipe>> SAW_TEMPLATE_ATTACH =
            Services.REGISTRY.registerRecipeSerializer("saw_template_attach",
                    () -> new CustomRecipe.Serializer<>(SawTemplateAttachRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<ClearShulkerFiltersRecipe>> CLEAR_SHULKER_FILTERS =
            Services.REGISTRY.registerRecipeSerializer("clear_shulker_filters",
                    () -> new CustomRecipe.Serializer<>(ClearShulkerFiltersRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<ConfettiConfigureRecipe>> CONFETTI_CONFIGURE =
            Services.REGISTRY.registerRecipeSerializer("confetti_configure",
                    () -> new CustomRecipe.Serializer<>(ConfettiConfigureRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<InfinitePhoenixFireworkStarRecipe>> INFINITE_PHOENIX =
            Services.REGISTRY.registerRecipeSerializer("infinite_phoenix_firework_star",
                    () -> new CustomRecipe.Serializer<>(InfinitePhoenixFireworkStarRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<CustomFireworkStarRecipe>> CUSTOM_FIREWORK_STAR =
            Services.REGISTRY.registerRecipeSerializer("custom_firework_star",
                    () -> new CustomRecipe.Serializer<>(CustomFireworkStarRecipe::new));

    private RecipeFactory() {}
    public static void register() {}

    public static final class ShapedDurabilityRecipe extends ShapedRecipe {
        private final ShapedRecipePattern recipePattern;
        private final ItemStack recipeResult;
        private final int damageAmount;
        private ShapedDurabilityRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern,
                                       ItemStack result, int damageAmount) {
            super(group, category, pattern, result);
            this.recipePattern = pattern;
            this.recipeResult = result;
            this.damageAmount = damageAmount;
        }
        @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int i = 0; i < input.size(); i++) remaining.set(i,
                    com.kingodogo.buildscape.recipe.DurabilityRecipeLogic.getRemainingItem(input.getItem(i), damageAmount));
            return remaining;
        }
        @Override public RecipeSerializer<ShapedRecipe> getSerializer() { return (RecipeSerializer) SHAPED_DURABILITY.get(); }
    }

    private static final class ShapedDurabilitySerializer implements RecipeSerializer<ShapedDurabilityRecipe> {
        private static final MapCodec<ShapedDurabilityRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group()),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(ShapedDurabilityRecipe::category),
                ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.recipePattern),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                com.mojang.serialization.Codec.INT.optionalFieldOf("damageAmount", 1).forGetter(recipe -> recipe.damageAmount)
        ).apply(instance, ShapedDurabilityRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, ShapedDurabilityRecipe> STREAM_CODEC = StreamCodec.of(
                (buffer, recipe) -> {
                    buffer.writeUtf(recipe.group());
                    CraftingBookCategory.STREAM_CODEC.encode(buffer, recipe.category());
                    ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.recipePattern);
                    ItemStack.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                    buffer.writeVarInt(recipe.damageAmount);
                },
                buffer -> new ShapedDurabilityRecipe(buffer.readUtf(), CraftingBookCategory.STREAM_CODEC.decode(buffer),
                        ShapedRecipePattern.STREAM_CODEC.decode(buffer), ItemStack.STREAM_CODEC.decode(buffer), buffer.readVarInt()));
        @Override public MapCodec<ShapedDurabilityRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, ShapedDurabilityRecipe> streamCodec() { return STREAM_CODEC; }
    }

    public static final class HazeBushDyeRecipe extends ShapelessRecipe {
        private final ItemStack recipeResult;
        private final java.util.List<Ingredient> recipeIngredients;

        private HazeBushDyeRecipe(String group, CraftingBookCategory category, ItemStack result,
                                          java.util.List<Ingredient> ingredients) {
            super(group, category, result, ingredients);
            this.recipeResult = result;
            this.recipeIngredients = java.util.List.copyOf(ingredients);
        }

        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack result = super.assemble(input, registries);
            for (int i = 0; i < input.size(); i++) {
                ItemStack bush = input.getItem(i);
                if (recipeIngredients.get(0).test(bush)) {
                    var state = bush.get(DataComponents.BLOCK_STATE);
                    if (state != null) result.set(DataComponents.BLOCK_STATE, state);
                    var custom = bush.get(DataComponents.CUSTOM_DATA);
                    if (custom != null) {
                        CompoundTag data = custom.copyTag();
                        CompoundTag preserved = new CompoundTag();
                        if (data.contains("BlockStateTag")) preserved.put("BlockStateTag", data.get("BlockStateTag").copy());
                        if (data.contains("HasHaze")) preserved.put("HasHaze", data.get("HasHaze").copy());
                        if (!preserved.isEmpty()) result.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(preserved));
                    }
                    return result;
                }
            }
            return result;
        }

        @Override public RecipeSerializer<ShapelessRecipe> getSerializer() { return (RecipeSerializer) HAZE_BUSH_DYE.get(); }
    }

    private static final class HazeBushDyeSerializer implements RecipeSerializer<HazeBushDyeRecipe> {
        private static final MapCodec<HazeBushDyeRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group()),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(HazeBushDyeRecipe::category),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.recipeIngredients)
        ).apply(instance, HazeBushDyeRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, HazeBushDyeRecipe> STREAM_CODEC = StreamCodec.of(
                (buffer, recipe) -> {
                    buffer.writeUtf(recipe.group());
                    CraftingBookCategory.STREAM_CODEC.encode(buffer, recipe.category());
                    ItemStack.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                    buffer.writeVarInt(recipe.recipeIngredients.size());
                    for (Ingredient ingredient : recipe.recipeIngredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
                },
                buffer -> {
                    String group = buffer.readUtf();
                    CraftingBookCategory category = CraftingBookCategory.STREAM_CODEC.decode(buffer);
                    ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                    int count = buffer.readVarInt();
                    java.util.List<Ingredient> ingredients = new java.util.ArrayList<>(count);
                    for (int i = 0; i < count; i++) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                    return new HazeBushDyeRecipe(group, category, result, ingredients);
                });

        @Override public MapCodec<HazeBushDyeRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, HazeBushDyeRecipe> streamCodec() { return STREAM_CODEC; }

        private static NonNullList<Ingredient> toNonNullList(java.util.List<Ingredient> values) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            ingredients.addAll(values);
            return ingredients;
        }
    }

    /** Shapeless recipe that carries the first ingredient's item data (a jar's stored contents) onto the result. */
    public static final class JarContentsCopyRecipe extends ShapelessRecipe {
        private final ItemStack recipeResult;
        private final java.util.List<Ingredient> recipeIngredients;

        private JarContentsCopyRecipe(String group, CraftingBookCategory category, ItemStack result,
                                          java.util.List<Ingredient> ingredients) {
            super(group, category, result, ingredients);
            this.recipeResult = result;
            this.recipeIngredients = java.util.List.copyOf(ingredients);
        }

        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack result = super.assemble(input, registries);
            if (recipeIngredients.isEmpty()) return result;
            for (int i = 0; i < input.size(); i++) {
                ItemStack jar = input.getItem(i);
                if (recipeIngredients.get(0).test(jar)) {
                    result.applyComponents(jar.getComponentsPatch());
                    return result;
                }
            }
            return result;
        }

        @Override public RecipeSerializer<ShapelessRecipe> getSerializer() { return (RecipeSerializer) JAR_CONTENTS_COPY.get(); }
    }

    private static final class JarContentsCopySerializer implements RecipeSerializer<JarContentsCopyRecipe> {
        private static final MapCodec<JarContentsCopyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group()),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(JarContentsCopyRecipe::category),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.recipeIngredients)
        ).apply(instance, JarContentsCopyRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, JarContentsCopyRecipe> STREAM_CODEC = StreamCodec.of(
                (buffer, recipe) -> {
                    buffer.writeUtf(recipe.group());
                    CraftingBookCategory.STREAM_CODEC.encode(buffer, recipe.category());
                    ItemStack.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                    buffer.writeVarInt(recipe.recipeIngredients.size());
                    for (Ingredient ingredient : recipe.recipeIngredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
                },
                buffer -> {
                    String group = buffer.readUtf();
                    CraftingBookCategory category = CraftingBookCategory.STREAM_CODEC.decode(buffer);
                    ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                    int count = buffer.readVarInt();
                    java.util.List<Ingredient> ingredients = new java.util.ArrayList<>(count);
                    for (int i = 0; i < count; i++) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                    return new JarContentsCopyRecipe(group, category, result, ingredients);
                });

        @Override public MapCodec<JarContentsCopyRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, JarContentsCopyRecipe> streamCodec() { return STREAM_CODEC; }

        private static NonNullList<Ingredient> toNonNullList(java.util.List<Ingredient> values) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            ingredients.addAll(values);
            return ingredients;
        }
    }

    public static final class ShapelessDurabilityRecipe extends ShapelessRecipe {
        private final ItemStack recipeResult;
        private final java.util.List<Ingredient> recipeIngredients;
        private final int damageAmount;

        private ShapelessDurabilityRecipe(String group, CraftingBookCategory category, ItemStack result,
                                          java.util.List<Ingredient> ingredients, int damageAmount) {
            super(group, category, result, ingredients);
            this.recipeResult = result;
            this.recipeIngredients = java.util.List.copyOf(ingredients);
            this.damageAmount = damageAmount;
        }

        @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int i = 0; i < input.size(); i++) {
                remaining.set(i, com.kingodogo.buildscape.recipe.DurabilityRecipeLogic.getRemainingItem(
                        input.getItem(i), damageAmount));
            }
            return remaining;
        }

        @Override public RecipeSerializer<ShapelessRecipe> getSerializer() { return (RecipeSerializer) SHAPELESS_DURABILITY.get(); }
    }

    private static final class ShapelessDurabilitySerializer implements RecipeSerializer<ShapelessDurabilityRecipe> {
        private static final MapCodec<ShapelessDurabilityRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group()),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(ShapelessDurabilityRecipe::category),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.recipeIngredients),
                com.mojang.serialization.Codec.INT.optionalFieldOf("damageAmount", 1).forGetter(recipe -> recipe.damageAmount)
        ).apply(instance, ShapelessDurabilityRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, ShapelessDurabilityRecipe> STREAM_CODEC = StreamCodec.of(
                (buffer, recipe) -> {
                    buffer.writeUtf(recipe.group());
                    CraftingBookCategory.STREAM_CODEC.encode(buffer, recipe.category());
                    ItemStack.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                    buffer.writeVarInt(recipe.recipeIngredients.size());
                    for (Ingredient ingredient : recipe.recipeIngredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
                    buffer.writeVarInt(recipe.damageAmount);
                },
                buffer -> {
                    String group = buffer.readUtf();
                    CraftingBookCategory category = CraftingBookCategory.STREAM_CODEC.decode(buffer);
                    ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                    int count = buffer.readVarInt();
                    java.util.List<Ingredient> ingredients = new java.util.ArrayList<>(count);
                    for (int i = 0; i < count; i++) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                    return new ShapelessDurabilityRecipe(group, category, result, ingredients, buffer.readVarInt());
                });

        @Override public MapCodec<ShapelessDurabilityRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, ShapelessDurabilityRecipe> streamCodec() { return STREAM_CODEC; }

        private static NonNullList<Ingredient> toNonNullList(java.util.List<Ingredient> values) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            ingredients.addAll(values);
            return ingredients;
        }
    }

    public static final class SawTemplateAttachRecipe extends CustomRecipe {
        public SawTemplateAttachRecipe(CraftingBookCategory category) { super(category); }
        @Override public boolean matches(CraftingInput input, Level level) {
            return findPair(input) != null;
        }
        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack[] pair = findPair(input);
            if (pair == null) return ItemStack.EMPTY;
            ItemStack out = pair[0].copy();
            out.setCount(1);
            if (pair[1].isEmpty()) {
                com.kingodogo.buildscape.item.SawItem.setAttachedTemplate(out, null);
            } else {
                com.kingodogo.buildscape.item.SawShapeTemplateItem tmplItem = (com.kingodogo.buildscape.item.SawShapeTemplateItem) pair[1].getItem();
                if (tmplItem.getStarShape() != null) {
                    com.kingodogo.buildscape.item.SawItem.setAttachedStarTemplate(out, tmplItem.getStarShape());
                } else {
                    com.kingodogo.buildscape.item.SawItem.setAttachedTemplate(out, tmplItem.getShape());
                }
            }
            return out;
        }
        @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return SAW_TEMPLATE_ATTACH.get(); }
        @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int i = 0; i < input.size(); i++) {
                ItemStack s = input.getItem(i);
                if (s.getItem() instanceof com.kingodogo.buildscape.item.SawItem
                        && com.kingodogo.buildscape.item.SawItem.getAttachedTemplateItemId(s) != null) {
                    remaining.set(i, com.kingodogo.buildscape.item.SawItem.createAttachedTemplateStack(s));
                    break;
                }
            }
            return remaining;
        }
        private static ItemStack[] findPair(CraftingInput input) {
            ItemStack saw = ItemStack.EMPTY, tmpl = ItemStack.EMPTY;
            for (int i = 0; i < input.size(); i++) {
                ItemStack s = input.getItem(i);
                if (s.isEmpty()) continue;
                if (s.getItem() instanceof com.kingodogo.buildscape.item.SawItem && saw.isEmpty()) saw = s;
                else if (s.getItem() instanceof com.kingodogo.buildscape.item.SawShapeTemplateItem && tmpl.isEmpty()) tmpl = s;
                else return null;
            }
            if (saw.isEmpty()) return null;
            if (!tmpl.isEmpty()) {
                if (com.kingodogo.buildscape.item.SawItem.isSameTemplate(saw, (com.kingodogo.buildscape.item.SawShapeTemplateItem) tmpl.getItem())) {
                    return null;
                }
                return new ItemStack[]{saw, tmpl};
            }
            return com.kingodogo.buildscape.item.SawItem.getAttachedTemplateItemId(saw) != null
                    ? new ItemStack[]{saw, ItemStack.EMPTY}
                    : null;
        }
    }

    public static final class ClearShulkerFiltersRecipe extends CustomRecipe {
        private static final String FILTERS_TAG = "GhostFilters";

        public ClearShulkerFiltersRecipe(CraftingBookCategory category) { super(category); }

        @Override public boolean matches(CraftingInput input, Level level) {
            ItemStack filtered = ItemStack.EMPTY;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                if (!filtered.isEmpty() || !isSupported(stack)) return false;
                filtered = stack;
            }
            return !filtered.isEmpty() && hasFilters(filtered);
        }

        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (!stack.isEmpty() && isSupported(stack) && hasFilters(stack)) {
                    ItemStack result = stack.copyWithCount(1);
                    clearFilters(result);
                    return result;
                }
            }
            return ItemStack.EMPTY;
        }
        @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return CLEAR_SHULKER_FILTERS.get(); }

        private static boolean isSupported(ItemStack stack) {
            return stack.getItem() instanceof BuildersPouchItem
                    || stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock;
        }

        private static CompoundTag shulkerTag(ItemStack stack) {
            CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
            return data == null ? null : data.copyTag();
        }

        private static boolean hasFilters(ItemStack stack) {
            if (stack.getItem() instanceof BuildersPouchItem) return BuildersPouchItem.hasFilters(stack);
            CompoundTag tag = shulkerTag(stack);
            if (tag == null) return false;
            if (tag.contains(FILTERS_TAG, Tag.TAG_LIST)) {
                ListTag filters = tag.getList(FILTERS_TAG, Tag.TAG_STRING);
                for (int i = 0; i < filters.size(); i++) if (!filters.getString(i).isEmpty()) return true;
            }
            if (!tag.contains("Items", Tag.TAG_LIST)) return false;
            ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
            for (int i = 0; i < items.size(); i++) {
                CompoundTag item = items.getCompound(i);
                if (item.contains("tag", Tag.TAG_COMPOUND) && item.getCompound("tag").getBoolean("ghost")) return true;
            }
            return false;
        }

        private static void clearFilters(ItemStack stack) {
            if (stack.getItem() instanceof BuildersPouchItem) { BuildersPouchItem.clearFilters(stack); return; }
            CompoundTag tag = shulkerTag(stack);
            if (tag == null) return;
            tag.remove(FILTERS_TAG);
            if (tag.contains("Items", Tag.TAG_LIST)) {
                ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
                for (int i = items.size() - 1; i >= 0; i--) {
                    CompoundTag item = items.getCompound(i);
                    if (item.contains("tag", Tag.TAG_COMPOUND) && item.getCompound("tag").getBoolean("ghost")) items.remove(i);
                }
                tag.put("Items", items);
            }
            if (tag.isEmpty() || (tag.size() == 1 && tag.contains("id"))) stack.remove(DataComponents.BLOCK_ENTITY_DATA);
            else stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag));
        }
    }

    public static final class ConfettiConfigureRecipe extends CustomRecipe {
        public ConfettiConfigureRecipe(CraftingBookCategory category) { super(category); }

        private static java.util.List<ItemStack> collectInputs(CraftingInput input) {
            java.util.List<ItemStack> list = new java.util.ArrayList<>(input.size());
            for (int i = 0; i < input.size(); i++) {
                ItemStack s = input.getItem(i);
                if (!s.isEmpty()) list.add(s);
            }
            return list;
        }
        @Override public boolean matches(CraftingInput input, Level level) {
            if (com.kingodogo.buildscape.item.CustomizableConfettiItem.matchesCustomizeRecipe(collectInputs(input))) return true;
            int confetti = 0, gunpowder = 0;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.is(com.kingodogo.buildscape.item.ModItems.CONFETTI_ITEM.get().asItem())) confetti++;
                else if (stack.is(net.minecraft.world.item.Items.GUNPOWDER)) gunpowder++;
                else return false;
            }
            return confetti == 1 && gunpowder >= 1;
        }

        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            java.util.List<ItemStack> customInputs = collectInputs(input);
            if (com.kingodogo.buildscape.item.CustomizableConfettiItem.matchesCustomizeRecipe(customInputs)) {
                return com.kingodogo.buildscape.item.CustomizableConfettiItem.assembleCustomizeRecipe(customInputs);
            }
            ItemStack confetti = ItemStack.EMPTY;
            int gunpowder = 0;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.is(com.kingodogo.buildscape.item.ModItems.CONFETTI_ITEM.get().asItem())) confetti = stack;
                else if (stack.is(net.minecraft.world.item.Items.GUNPOWDER)) gunpowder++;
            }
            if (confetti.isEmpty()) return ItemStack.EMPTY;
            CompoundTag data = Services.PLATFORM.getCustomData(confetti, false);
            int current = data != null && data.contains("BurstLevel") ? data.getInt("BurstLevel") : 1;
            ItemStack result = confetti.copyWithCount(1);
            int next = Math.min(5, current + gunpowder);
            Services.PLATFORM.updateCustomData(result, tag -> tag.putInt("BurstLevel", next));
            return result;
        }
        @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return CONFETTI_CONFIGURE.get(); }
    }

    public static final class InfinitePhoenixFireworkStarRecipe extends CustomRecipe {
        public InfinitePhoenixFireworkStarRecipe(CraftingBookCategory category) { super(category); }

        @Override public boolean matches(CraftingInput input, Level level) {
            int gunpowder = 0, paper = 0, star = 0;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.is(net.minecraft.world.item.Items.GUNPOWDER)) gunpowder++;
                else if (stack.is(net.minecraft.world.item.Items.PAPER)) paper++;
                else if (stack.is(com.kingodogo.buildscape.item.ModItems.INFINITE_PHOENIX_FIREWORK_STAR.get().asItem())) star++;
                else return false;
            }
            return gunpowder >= 1 && gunpowder <= 3 && paper == 1 && star == 1;
        }

        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            int flight = 0;
            ItemStack star = ItemStack.EMPTY;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.is(net.minecraft.world.item.Items.GUNPOWDER)) flight++;
                else if (stack.is(com.kingodogo.buildscape.item.ModItems.INFINITE_PHOENIX_FIREWORK_STAR.get().asItem())) star = stack;
            }
            int[] colors = Services.PLATFORM.getFireworkStarColors(star);
            if (colors.length == 0) colors = new int[]{0xFFFFFF, 0xFFF200, 0xFFB000, 0xFF6500, 0xE52B00};
            ItemStack result = new ItemStack(net.minecraft.world.item.Items.FIREWORK_ROCKET, 3);
            Services.PLATFORM.configureFireworkRocket(result, flight,
                    com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry.PHOENIX_ID, colors, true, true);
            return result;
        }

        @Override public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            net.minecraft.core.NonNullList<ItemStack> remaining = net.minecraft.core.NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.is(com.kingodogo.buildscape.item.ModItems.INFINITE_PHOENIX_FIREWORK_STAR.get().asItem())) remaining.set(i, stack.copyWithCount(1));
            }
            return remaining;
        }
        @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return INFINITE_PHOENIX.get(); }
    }

    public static final class CustomFireworkStarRecipe extends CustomRecipe {
        public CustomFireworkStarRecipe(CraftingBookCategory category) { super(category); }

        @Override public boolean matches(CraftingInput input, Level level) {
            return com.kingodogo.buildscape.recipe.CustomFireworkRecipeLogic.matches(input.size(), input::getItem);
        }

        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            return com.kingodogo.buildscape.recipe.CustomFireworkRecipeLogic.assemble(input.size(), input::getItem);
        }
        @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return CUSTOM_FIREWORK_STAR.get(); }
    }

    private static final ThreadLocal<net.minecraft.core.HolderLookup.RegistryLookup<net.minecraft.world.item.Item>> ACTIVE_ITEM_LOOKUP =
            new ThreadLocal<>();

    private static java.util.Optional<net.minecraft.core.HolderSet<net.minecraft.world.item.Item>> resolveItemTagOptional(
            net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tagKey) {
        var lookup = ACTIVE_ITEM_LOOKUP.get();
        if (lookup != null) {
            var found = lookup.get(tagKey);
            if (found.isPresent()) return java.util.Optional.of(found.get());
        }
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(tagKey)
                .map(h -> (net.minecraft.core.HolderSet<net.minecraft.world.item.Item>) h);
    }

    private static net.minecraft.core.HolderSet<net.minecraft.world.item.Item> resolveItemTag(
            net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tagKey) {
        return resolveItemTagOptional(tagKey).orElse(null);
    }

    private static ResourceLocation extractSingleTagId(com.google.gson.JsonElement json) {
        if (json.isJsonArray()) {
            var arr = json.getAsJsonArray();
            return arr.size() == 1 ? extractSingleTagId(arr.get(0)) : null;
        }
        if (json.isJsonObject()) {
            var obj = json.getAsJsonObject();
            if (obj.has("tag") && obj.get("tag").isJsonPrimitive()) {
                return ResourceLocation.tryParse(obj.get("tag").getAsString());
            }
            return null;
        }
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            String val = json.getAsString();
            if (val.startsWith("#")) return ResourceLocation.tryParse(val.substring(1));
        }
        return null;
    }

    private static final class DeferredCompositeHolderSet extends net.minecraft.core.HolderSet.ListBacked<net.minecraft.world.item.Item> {
        private final java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> direct;
        private final java.util.List<net.minecraft.core.HolderSet<net.minecraft.world.item.Item>> tagSets;

        DeferredCompositeHolderSet(
                java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> direct,
                java.util.List<net.minecraft.core.HolderSet<net.minecraft.world.item.Item>> tagSets) {
            this.direct = direct;
            this.tagSets = tagSets;
        }

        @Override
        protected java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> contents() {
            java.util.LinkedHashSet<net.minecraft.core.Holder<net.minecraft.world.item.Item>> merged = new java.util.LinkedHashSet<>(direct);
            for (var tagSet : tagSets) {
                try {
                    for (var holder : tagSet) {
                        merged.add(holder);
                    }
                } catch (IllegalStateException e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Deferred tag set not bound yet while resolving mixed ingredient", e);
                }
            }
            return java.util.List.copyOf(merged);
        }

        @Override
        public com.mojang.datafixers.util.Either<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>, java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>>> unwrap() {
            return com.mojang.datafixers.util.Either.right(contents());
        }

        @Override
        public java.util.Optional<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>> unwrapKey() {
            return java.util.Optional.empty();
        }

        @Override
        public boolean isBound() {
            for (var tagSet : tagSets) {
                if (!tagSet.isBound()) return false;
            }
            return true;
        }

        @Override
        public boolean contains(net.minecraft.core.Holder<net.minecraft.world.item.Item> holder) {
            if (direct.contains(holder)) return true;
            for (var tagSet : tagSets) {
                try {
                    if (tagSet.contains(holder)) return true;
                } catch (IllegalStateException e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Deferred tag set not bound yet during mixed ingredient match", e);
                }
            }
            return false;
        }

        @Override
        public boolean canSerializeIn(net.minecraft.core.HolderOwner<net.minecraft.world.item.Item> owner) {
            return true;
        }
    }

    private static void collectIngredientHolders(com.google.gson.JsonElement json,
            java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> holders,
            java.util.List<net.minecraft.core.HolderSet<net.minecraft.world.item.Item>> tagSets) {
        if (json.isJsonArray()) {
            for (com.google.gson.JsonElement entry : json.getAsJsonArray()) collectIngredientHolders(entry, holders, tagSets);
            return;
        }
        String value;
        if (json.isJsonObject()) {
            var object = json.getAsJsonObject();
            if (object.has("item")) value = object.get("item").getAsString();
            else if (object.has("tag")) value = "#" + object.get("tag").getAsString();
            else return;
        } else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            value = json.getAsString();
        } else {
            return;
        }
        boolean tag = value.startsWith("#");
        ResourceLocation id = ResourceLocation.tryParse(tag ? value.substring(1) : value);
        if (id == null) return;
        if (tag) {
            var resolvedTag = resolveItemTagOptional(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id));
            resolvedTag.ifPresent(tagSets::add);
        } else {
            var item = Services.PLATFORM.getItem(com.kingodogo.buildscape.util.CommonId.parse(id.toString()));
            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                holders.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.wrapAsHolder(item));
            }
        }
    }

    private static Ingredient parseIngredient(String s) {
        if (s == null || s.isEmpty() || "{}".equals(s)) return null;
        try {
            if (s.startsWith("{") || s.startsWith("[")) {
                com.google.gson.JsonElement parsed = com.google.gson.JsonParser.parseString(s);
                ResourceLocation singleTagId = extractSingleTagId(parsed);
                if (singleTagId != null) {
                    var resolved = resolveItemTag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, singleTagId));
                    return resolved != null ? Ingredient.of(resolved) : null;
                }
                java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> holders = new java.util.ArrayList<>();
                java.util.List<net.minecraft.core.HolderSet<net.minecraft.world.item.Item>> tagSets = new java.util.ArrayList<>();
                collectIngredientHolders(parsed, holders, tagSets);
                if (tagSets.isEmpty()) {
                    return holders.isEmpty() ? null : Ingredient.of(net.minecraft.core.HolderSet.direct(holders));
                }
                if (holders.isEmpty() && tagSets.size() == 1) return Ingredient.of(tagSets.get(0));
                return Ingredient.of(new DeferredCompositeHolderSet(holders, tagSets));
            } else if (s.startsWith("#")) {
                ResourceLocation tagId = ResourceLocation.tryParse(s.substring(1));
                if (tagId != null) {
                    var resolved = resolveItemTag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, tagId));
                    return resolved != null ? Ingredient.of(resolved) : null;
                }
            } else if (s.contains(":")) {
                net.minecraft.world.item.Item item = Services.PLATFORM.getItem(com.kingodogo.buildscape.util.CommonId.parse(s));
                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                    return Ingredient.of(item);
                }
            }
        } catch (Throwable exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to parse recipe ingredient {}", s, exception);
        }
        return null;
    }

    private static ItemStack parseResult(String itemStr, int count, String nbt) {
        ResourceLocation itemId = itemStr == null ? null : ResourceLocation.tryParse(itemStr);
        if (itemId == null) return ItemStack.EMPTY;
        net.minecraft.world.item.Item item = Services.PLATFORM.getItem(
                new com.kingodogo.buildscape.util.CommonId(itemId.getNamespace(), itemId.getPath()));
        if (item == null) item = net.minecraft.world.item.Items.AIR;
        ItemStack stack = new ItemStack(item, count > 0 ? count : 1);
        if (nbt != null && !nbt.isBlank()) {
            try {
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(net.minecraft.nbt.TagParser.parseTag(nbt)));
            } catch (Throwable ignored) {}
        }
        return stack;
    }

    private static boolean hasNoFixedResult(String type) {
        return type.equals("confetti_configure") || type.equals("saw_template_attach") || type.equals("clear_shulker_filters");
    }

    public static net.minecraft.world.item.crafting.RecipeHolder<?> createRecipe(com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe cr) {
        if (cr == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(cr.id());
        if (id == null) return null;
        String group = cr.group();
        ItemStack result = parseResult(cr.resultItem(), cr.resultCount(), cr.resultNbt());
        String type = cr.type().toLowerCase(java.util.Locale.ROOT);
        if (type.startsWith("buildscape:")) type = type.substring("buildscape:".length());
        if (type.equals("vanilla_json")) return vanillaRecipe(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), cr.input());
        if (result.isEmpty() && !hasNoFixedResult(type)) return null;

        switch (type) {
            case "confetti_configure" -> {
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new ConfettiConfigureRecipe(CraftingBookCategory.MISC));
            }
            case "saw_template_attach" -> {
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new SawTemplateAttachRecipe(CraftingBookCategory.MISC));
            }
            case "clear_shulker_filters" -> {
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new ClearShulkerFiltersRecipe(CraftingBookCategory.MISC));
            }
            case "shaped" -> {
                java.util.List<java.util.Optional<Ingredient>> ings = new java.util.ArrayList<>(cr.ingredients().size());
                boolean hasAny = false;
                for (int i = 0; i < cr.ingredients().size(); i++) {
                    String raw = cr.ingredients().get(i);
                    if (raw == null || raw.isBlank() || "{}".equals(raw) || raw.equalsIgnoreCase("air") || raw.equalsIgnoreCase("minecraft:air")) {
                        ings.add(java.util.Optional.empty());
                    } else {
                        Ingredient ing = parseIngredient(raw);
                        if (ing == null) return null;
                        ings.add(java.util.Optional.of(ing));
                        hasAny = true;
                    }
                }
                if (!hasAny) return null;
                ShapedRecipePattern pattern = new ShapedRecipePattern(cr.width(), cr.height(), ings, java.util.Optional.empty());
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new ShapedRecipe(group, CraftingBookCategory.MISC, pattern, result));
            }
            case "haze_bush_dye" -> {
                NonNullList<Ingredient> ings = NonNullList.create();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new HazeBushDyeRecipe(group, CraftingBookCategory.MISC, result, ings));
            }
            case "jar_contents_copy" -> {
                NonNullList<Ingredient> ings = NonNullList.create();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new JarContentsCopyRecipe(group, CraftingBookCategory.MISC, result, ings));
            }
            case "shapeless" -> {
                NonNullList<Ingredient> ings = NonNullList.create();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new ShapelessRecipe(group, CraftingBookCategory.MISC, result, ings));
            }
            case "shaped_durability" -> {
                java.util.List<java.util.Optional<Ingredient>> ings = new java.util.ArrayList<>(cr.ingredients().size());
                boolean hasAny = false;
                for (int i = 0; i < cr.ingredients().size(); i++) {
                    String raw = cr.ingredients().get(i);
                    if (raw == null || raw.isBlank() || "{}".equals(raw) || raw.equalsIgnoreCase("air") || raw.equalsIgnoreCase("minecraft:air")) {
                        ings.add(java.util.Optional.empty());
                    } else {
                        Ingredient ing = parseIngredient(raw);
                        if (ing == null) return null;
                        ings.add(java.util.Optional.of(ing));
                        hasAny = true;
                    }
                }
                if (!hasAny) return null;
                ShapedRecipePattern pattern = new ShapedRecipePattern(cr.width(), cr.height(), ings, java.util.Optional.empty());
                int dmg = cr.damageAmount() > 0 ? cr.damageAmount() : 1;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new ShapedDurabilityRecipe(group, CraftingBookCategory.MISC, pattern, result, dmg));
            }
            case "shapeless_durability" -> {
                NonNullList<Ingredient> ings = NonNullList.create();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                int dmg = cr.damageAmount() > 0 ? cr.damageAmount() : 1;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new ShapelessDurabilityRecipe(group, CraftingBookCategory.MISC, result, ings, dmg));
            }
            case "stonecutting" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new net.minecraft.world.item.crafting.StonecutterRecipe(group, input, result));
            }
            case "smelting" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new net.minecraft.world.item.crafting.SmeltingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "blasting" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new net.minecraft.world.item.crafting.BlastingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "smoking" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new net.minecraft.world.item.crafting.SmokingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "campfire", "campfire_cooking" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new net.minecraft.world.item.crafting.CampfireCookingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "smithing" -> {
                java.util.Optional<Ingredient> template = (cr.addition() != null && cr.addition().contains("minecraft:netherite_ingot"))
                        ? java.util.Optional.ofNullable(parseIngredient("minecraft:netherite_upgrade_smithing_template"))
                        : java.util.Optional.empty();
                Ingredient base = parseIngredient(cr.input());
                Ingredient addition = parseIngredient(cr.addition());
                if (base == null || addition == null) return null;
                if (template.isEmpty() && cr.addition().contains("minecraft:netherite_ingot")) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id), new net.minecraft.world.item.crafting.SmithingTransformRecipe(template, java.util.Optional.ofNullable(base), java.util.Optional.ofNullable(addition), result));
            }
            default -> {
                return null;
            }
        }
    }

    private static final ThreadLocal<net.minecraft.core.HolderLookup.Provider> VANILLA_LOOKUP = new ThreadLocal<>();
    private static volatile java.lang.reflect.Field vanillaLookupField;

    /** The recipe manager's registry provider, needed so mod recipe codecs can read registries and tags. */
    private static void bindVanillaLookup(net.minecraft.world.item.crafting.RecipeManager manager) {
        VANILLA_LOOKUP.remove();
        if (manager == null) return;
        try {
            java.lang.reflect.Field field = vanillaLookupField;
            if (field == null) {
                for (java.lang.reflect.Field f : net.minecraft.world.item.crafting.RecipeManager.class.getDeclaredFields()) {
                    if (net.minecraft.core.HolderLookup.Provider.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        field = f;
                        vanillaLookupField = f;
                        break;
                    }
                }
            }
            if (field != null && field.get(manager) instanceof net.minecraft.core.HolderLookup.Provider provider) {
                provider.lookup(net.minecraft.core.registries.Registries.ITEM).ifPresent(ACTIVE_ITEM_LOOKUP::set);
                VANILLA_LOOKUP.set(provider);
            }
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Failed to discover vanilla recipe lookup provider on {}", manager.getClass().getName(), t);
        }
    }

    /** Recipe types BDRE does not compile (for example botanypots:crop) go through the vanilla recipe codec. */
    private static net.minecraft.world.item.crafting.RecipeHolder<?> vanillaRecipe(net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> id, String json) {
        try {
            var provider = VANILLA_LOOKUP.get();
            com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops = provider != null
                    ? net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, provider)
                    : com.mojang.serialization.JsonOps.INSTANCE;
            var parsed = net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, com.google.gson.JsonParser.parseString(json));
            if (parsed.result().isEmpty()) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Could not load vanilla recipe {}: {}", id, parsed.error().map(e -> e.message()).orElse("unknown"));
                return null;
            }
            return new net.minecraft.world.item.crafting.RecipeHolder<>(id, parsed.result().get());
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Could not load vanilla recipe {}", id, t);
            return null;
        }
    }

    public static void injectRecipes(net.minecraft.world.item.crafting.RecipeManager recipeManager,
                                     java.util.List<com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe> recipes) {
        if (recipeManager == null || recipes == null || recipes.isEmpty()) return;
        var accessor = (com.kingodogo.buildscape.mixin.RecipeManagerAccessor) recipeManager;
        java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> nativeRecipes = new java.util.ArrayList<>();
        int dropped = 0;
        try {
            bindVanillaLookup(recipeManager);
            for (com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe cr : recipes) {
                net.minecraft.world.item.crafting.RecipeHolder<?> holder = createRecipe(cr);
                if (holder != null) nativeRecipes.add(holder);
                else dropped++;
            }
        } finally {
            ACTIVE_ITEM_LOOKUP.remove();
            VANILLA_LOOKUP.remove();
        }
        if (dropped > 0) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Dropped {} of {} compiled recipes during 1.21.4 injection", dropped, recipes.size());
        }
        // 1.21.2+ RecipeMap indexes by type and by key together; rebuild it with BuildScape's recipes replacing same keys.
        var merged = com.kingodogo.buildscape.recipe.framework.integration.RecipeManagerInjector
                .mergeById(accessor.buildscape$getRecipes().values(), nativeRecipes, holder -> holder.id());
        accessor.buildscape$setRecipes(net.minecraft.world.item.crafting.RecipeMap.create(merged.values()));
        // Fabric injects again at server start, after the reload already finalized this manager: rebuild the
        // property sets, stonecutter list and recipe displays from the merged map with the same feature flags.
        if (recipeManager instanceof FinalizedRecipeManager finalized && finalized.buildscape$finalizedFlags() != null) {
            recipeManager.finalizeRecipeLoading(finalized.buildscape$finalizedFlags());
        }
    }

    /** Added to RecipeManager (RecipeManagerFinalizeMixin): the feature flags of its last finalizeRecipeLoading, or null. */
    public interface FinalizedRecipeManager {
        net.minecraft.world.flag.FeatureFlagSet buildscape$finalizedFlags();
    }
}
