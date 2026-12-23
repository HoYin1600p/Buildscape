package com.kingodogo.buildscape.adapter;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.kingodogo.buildscape.item.BuildersPouchItem;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.RegistrySupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;

@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
public final class RecipeFactory {
    private static final RegistrySupplier<RecipeSerializer<HazeBushDyeRecipe>> HAZE_BUSH_DYE =
            Services.REGISTRY.registerRecipeSerializer("haze_bush_dye",
                    () -> new RecipeSerializer<>(HazeBushDyeRecipe.MAP_CODEC, HazeBushDyeRecipe.STREAM_CODEC));
    private static final RegistrySupplier<RecipeSerializer<JarContentsCopyRecipe>> JAR_CONTENTS_COPY =
            Services.REGISTRY.registerRecipeSerializer("jar_contents_copy",
                    () -> new RecipeSerializer<>(JarContentsCopyRecipe.MAP_CODEC, JarContentsCopyRecipe.STREAM_CODEC));
    private static final RegistrySupplier<RecipeSerializer<ShapedDurabilityRecipe>> SHAPED_DURABILITY =
            Services.REGISTRY.registerRecipeSerializer("shaped_durability",
                    () -> new RecipeSerializer<>(ShapedDurabilityRecipe.MAP_CODEC, ShapedDurabilityRecipe.STREAM_CODEC));
    private static final RegistrySupplier<RecipeSerializer<ShapelessDurabilityRecipe>> SHAPELESS_DURABILITY =
            Services.REGISTRY.registerRecipeSerializer("shapeless_durability",
                    () -> new RecipeSerializer<>(ShapelessDurabilityRecipe.MAP_CODEC, ShapelessDurabilityRecipe.STREAM_CODEC));
    private static final ClearShulkerFiltersRecipe CLEAR_SHULKER_FILTERS_RECIPE = new ClearShulkerFiltersRecipe();
    private static final SawTemplateAttachRecipe SAW_TEMPLATE_ATTACH_RECIPE = new SawTemplateAttachRecipe();
    private static final RegistrySupplier<RecipeSerializer<SawTemplateAttachRecipe>> SAW_TEMPLATE_ATTACH =
            Services.REGISTRY.registerRecipeSerializer("saw_template_attach",
                    () -> new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(SAW_TEMPLATE_ATTACH_RECIPE),
                            net.minecraft.network.codec.StreamCodec.unit(SAW_TEMPLATE_ATTACH_RECIPE)));
    private static final RegistrySupplier<RecipeSerializer<ClearShulkerFiltersRecipe>> CLEAR_SHULKER_FILTERS =
            Services.REGISTRY.registerRecipeSerializer("clear_shulker_filters",
                    () -> new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(CLEAR_SHULKER_FILTERS_RECIPE),
                            net.minecraft.network.codec.StreamCodec.unit(CLEAR_SHULKER_FILTERS_RECIPE)));
    private static final ConfettiConfigureRecipe CONFETTI_CONFIGURE_RECIPE = new ConfettiConfigureRecipe();
    private static final RegistrySupplier<RecipeSerializer<ConfettiConfigureRecipe>> CONFETTI_CONFIGURE =
            Services.REGISTRY.registerRecipeSerializer("confetti_configure",
                    () -> new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(CONFETTI_CONFIGURE_RECIPE),
                            net.minecraft.network.codec.StreamCodec.unit(CONFETTI_CONFIGURE_RECIPE)));
    private static final InfinitePhoenixFireworkStarRecipe INFINITE_PHOENIX_RECIPE = new InfinitePhoenixFireworkStarRecipe();
    private static final RegistrySupplier<RecipeSerializer<InfinitePhoenixFireworkStarRecipe>> INFINITE_PHOENIX =
            Services.REGISTRY.registerRecipeSerializer("infinite_phoenix_firework_star",
                    () -> new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(INFINITE_PHOENIX_RECIPE),
                            net.minecraft.network.codec.StreamCodec.unit(INFINITE_PHOENIX_RECIPE)));
    private static final CustomFireworkStarRecipe CUSTOM_FIREWORK_STAR_RECIPE = new CustomFireworkStarRecipe();
    private static final RegistrySupplier<RecipeSerializer<CustomFireworkStarRecipe>> CUSTOM_FIREWORK_STAR =
            Services.REGISTRY.registerRecipeSerializer("custom_firework_star",
                    () -> new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(CUSTOM_FIREWORK_STAR_RECIPE),
                            net.minecraft.network.codec.StreamCodec.unit(CUSTOM_FIREWORK_STAR_RECIPE)));

    private RecipeFactory() {}
    public static void register() {}

    public static final class ShapedDurabilityRecipe extends ShapedRecipe {
        private final ShapedRecipePattern recipePattern;
        private final ItemStackTemplate recipeResult;
        private final int damageAmount;
        private static final MapCodec<ShapedDurabilityRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
                CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
                ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.recipePattern),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                com.mojang.serialization.Codec.INT.optionalFieldOf("damageAmount", 1).forGetter(recipe -> recipe.damageAmount)
        ).apply(instance, ShapedDurabilityRecipe::new));
        private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ShapedDurabilityRecipe> STREAM_CODEC =
                net.minecraft.network.codec.StreamCodec.of(
                        (buffer, recipe) -> {
                            Recipe.CommonInfo.STREAM_CODEC.encode(buffer, recipe.commonInfo);
                            CraftingRecipe.CraftingBookInfo.STREAM_CODEC.encode(buffer, recipe.bookInfo);
                            ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.recipePattern);
                            ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                            buffer.writeVarInt(recipe.damageAmount);
                        },
                        buffer -> new ShapedDurabilityRecipe(Recipe.CommonInfo.STREAM_CODEC.decode(buffer),
                                CraftingRecipe.CraftingBookInfo.STREAM_CODEC.decode(buffer),
                                ShapedRecipePattern.STREAM_CODEC.decode(buffer), ItemStackTemplate.STREAM_CODEC.decode(buffer),
                                buffer.readVarInt()));
        private ShapedDurabilityRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book,
                                       ShapedRecipePattern pattern, ItemStackTemplate result, int damageAmount) {
            super(common, book, pattern, result);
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
        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override public RecipeSerializer<ShapedRecipe> getSerializer() { return (RecipeSerializer) SHAPED_DURABILITY.get(); }
    }

    public static final class HazeBushDyeRecipe extends ShapelessRecipe {
        private final ItemStackTemplate recipeResult;
        private final java.util.List<Ingredient> recipeIngredients;

        private static final MapCodec<HazeBushDyeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
                CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.recipeIngredients)
        ).apply(instance, HazeBushDyeRecipe::new));

        private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, HazeBushDyeRecipe> STREAM_CODEC =
                net.minecraft.network.codec.StreamCodec.of(
                        (buffer, recipe) -> {
                            Recipe.CommonInfo.STREAM_CODEC.encode(buffer, recipe.commonInfo);
                            CraftingRecipe.CraftingBookInfo.STREAM_CODEC.encode(buffer, recipe.bookInfo);
                            ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                            buffer.writeVarInt(recipe.recipeIngredients.size());
                            for (Ingredient ingredient : recipe.recipeIngredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
                        },
                        buffer -> {
                            Recipe.CommonInfo common = Recipe.CommonInfo.STREAM_CODEC.decode(buffer);
                            CraftingRecipe.CraftingBookInfo book = CraftingRecipe.CraftingBookInfo.STREAM_CODEC.decode(buffer);
                            ItemStackTemplate result = ItemStackTemplate.STREAM_CODEC.decode(buffer);
                            int count = buffer.readVarInt();
                            java.util.List<Ingredient> ingredients = new java.util.ArrayList<>(count);
                            for (int i = 0; i < count; i++) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                            return new HazeBushDyeRecipe(common, book, result, ingredients);
                        });

        private HazeBushDyeRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book,
                                          ItemStackTemplate result, java.util.List<Ingredient> ingredients) {
            super(common, book, result, ingredients);
            this.recipeResult = result;
            this.recipeIngredients = java.util.List.copyOf(ingredients);
        }

        @Override public ItemStack assemble(CraftingInput input) {
            ItemStack result = super.assemble(input);
            if (recipeIngredients.isEmpty()) return result;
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

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override public RecipeSerializer<ShapelessRecipe> getSerializer() {
            return (RecipeSerializer) HAZE_BUSH_DYE.get();
        }
    }

    /** Shapeless recipe that carries the first ingredient's item data (a jar's stored contents) onto the result. */
    public static final class JarContentsCopyRecipe extends ShapelessRecipe {
        private final ItemStackTemplate recipeResult;
        private final java.util.List<Ingredient> recipeIngredients;

        private static final MapCodec<JarContentsCopyRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
                CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.recipeIngredients)
        ).apply(instance, JarContentsCopyRecipe::new));

        private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, JarContentsCopyRecipe> STREAM_CODEC =
                net.minecraft.network.codec.StreamCodec.of(
                        (buffer, recipe) -> {
                            Recipe.CommonInfo.STREAM_CODEC.encode(buffer, recipe.commonInfo);
                            CraftingRecipe.CraftingBookInfo.STREAM_CODEC.encode(buffer, recipe.bookInfo);
                            ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                            buffer.writeVarInt(recipe.recipeIngredients.size());
                            for (Ingredient ingredient : recipe.recipeIngredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
                        },
                        buffer -> {
                            Recipe.CommonInfo common = Recipe.CommonInfo.STREAM_CODEC.decode(buffer);
                            CraftingRecipe.CraftingBookInfo book = CraftingRecipe.CraftingBookInfo.STREAM_CODEC.decode(buffer);
                            ItemStackTemplate result = ItemStackTemplate.STREAM_CODEC.decode(buffer);
                            int count = buffer.readVarInt();
                            java.util.List<Ingredient> ingredients = new java.util.ArrayList<>(count);
                            for (int i = 0; i < count; i++) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                            return new JarContentsCopyRecipe(common, book, result, ingredients);
                        });

        private JarContentsCopyRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book,
                                          ItemStackTemplate result, java.util.List<Ingredient> ingredients) {
            super(common, book, result, ingredients);
            this.recipeResult = result;
            this.recipeIngredients = java.util.List.copyOf(ingredients);
        }

        @Override public ItemStack assemble(CraftingInput input) {
            ItemStack result = super.assemble(input);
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

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override public RecipeSerializer<ShapelessRecipe> getSerializer() {
            return (RecipeSerializer) JAR_CONTENTS_COPY.get();
        }
    }

    public static final class ShapelessDurabilityRecipe extends ShapelessRecipe {
        private final ItemStackTemplate recipeResult;
        private final java.util.List<Ingredient> recipeIngredients;
        private final int damageAmount;

        private static final MapCodec<ShapelessDurabilityRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
                CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.recipeIngredients),
                com.mojang.serialization.Codec.INT.optionalFieldOf("damageAmount", 1).forGetter(recipe -> recipe.damageAmount)
        ).apply(instance, ShapelessDurabilityRecipe::new));

        private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ShapelessDurabilityRecipe> STREAM_CODEC =
                net.minecraft.network.codec.StreamCodec.of(
                        (buffer, recipe) -> {
                            Recipe.CommonInfo.STREAM_CODEC.encode(buffer, recipe.commonInfo);
                            CraftingRecipe.CraftingBookInfo.STREAM_CODEC.encode(buffer, recipe.bookInfo);
                            ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.recipeResult);
                            buffer.writeVarInt(recipe.recipeIngredients.size());
                            for (Ingredient ingredient : recipe.recipeIngredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
                            buffer.writeVarInt(recipe.damageAmount);
                        },
                        buffer -> {
                            Recipe.CommonInfo common = Recipe.CommonInfo.STREAM_CODEC.decode(buffer);
                            CraftingRecipe.CraftingBookInfo book = CraftingRecipe.CraftingBookInfo.STREAM_CODEC.decode(buffer);
                            ItemStackTemplate result = ItemStackTemplate.STREAM_CODEC.decode(buffer);
                            int count = buffer.readVarInt();
                            java.util.List<Ingredient> ingredients = new java.util.ArrayList<>(count);
                            for (int i = 0; i < count; i++) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                            return new ShapelessDurabilityRecipe(common, book, result, ingredients, buffer.readVarInt());
                        });

        private ShapelessDurabilityRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book,
                                          ItemStackTemplate result, java.util.List<Ingredient> ingredients,
                                          int damageAmount) {
            super(common, book, result, ingredients);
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

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override public RecipeSerializer<ShapelessRecipe> getSerializer() {
            return (RecipeSerializer) SHAPELESS_DURABILITY.get();
        }
    }

    public static final class SawTemplateAttachRecipe extends CustomRecipe {
        public SawTemplateAttachRecipe() { super(); }
        @Override public boolean matches(CraftingInput input, Level level) {
            return findPair(input) != null;
        }
        @Override public ItemStack assemble(CraftingInput input) {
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

        public ClearShulkerFiltersRecipe() { super(); }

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

        @Override public ItemStack assemble(CraftingInput input) {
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
            TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
            return data == null ? null : data.copyTagWithoutId();
        }

        private static boolean hasFilters(ItemStack stack) {
            if (stack.getItem() instanceof BuildersPouchItem) return BuildersPouchItem.hasFilters(stack);
            CompoundTag tag = shulkerTag(stack);
            if (tag == null) return false;
            if (tag.contains(FILTERS_TAG)) {
                ListTag filters = tag.getListOrEmpty(FILTERS_TAG);
                for (int i = 0; i < filters.size(); i++) if (!filters.getString(i).orElse("").isEmpty()) return true;
            }
            if (!tag.contains("Items")) return false;
            ListTag items = tag.getListOrEmpty("Items");
            for (int i = 0; i < items.size(); i++) {
                CompoundTag item = items.getCompound(i).orElse(null);
                CompoundTag itemTag = item == null ? null : item.getCompound("tag").orElse(null);
                if (itemTag != null && itemTag.getBooleanOr("ghost", false)) return true;
            }
            return false;
        }

        private static void clearFilters(ItemStack stack) {
            if (stack.getItem() instanceof BuildersPouchItem) { BuildersPouchItem.clearFilters(stack); return; }
            CompoundTag tag = shulkerTag(stack);
            if (tag == null) return;
            tag.remove(FILTERS_TAG);
            boolean hadItems = tag.contains("Items");
            ListTag items = tag.getListOrEmpty("Items");
            for (int i = items.size() - 1; i >= 0; i--) {
                CompoundTag item = items.getCompound(i).orElse(null);
                CompoundTag itemTag = item == null ? null : item.getCompound("tag").orElse(null);
                if (itemTag != null && itemTag.getBooleanOr("ghost", false)) items.remove(i);
            }
            if (hadItems && !items.isEmpty()) tag.put("Items", items);
            else tag.remove("Items");
            if (tag.isEmpty()) {
                stack.remove(DataComponents.BLOCK_ENTITY_DATA);
            } else {
                TypedEntityData<net.minecraft.world.level.block.entity.BlockEntityType<?>> existing = stack.get(DataComponents.BLOCK_ENTITY_DATA);
                if (existing != null) setBlockEntityData(stack, existing, tag);
            }
        }

        private static void setBlockEntityData(ItemStack stack, TypedEntityData<net.minecraft.world.level.block.entity.BlockEntityType<?>> existing, CompoundTag tag) {
            stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(existing.type(), tag));
        }
    }

    public static final class ConfettiConfigureRecipe extends CustomRecipe {
        public ConfettiConfigureRecipe() { super(); }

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

        @Override public ItemStack assemble(CraftingInput input) {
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
            int current = data != null && data.contains("BurstLevel") ? data.getIntOr("BurstLevel", 1) : 1;
            ItemStack result = confetti.copyWithCount(1);
            int next = Math.min(5, current + gunpowder);
            Services.PLATFORM.updateCustomData(result, tag -> tag.putInt("BurstLevel", next));
            return result;
        }

        @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return CONFETTI_CONFIGURE.get(); }
    }

    public static final class InfinitePhoenixFireworkStarRecipe extends CustomRecipe {
        public InfinitePhoenixFireworkStarRecipe() { super(); }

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

        @Override public ItemStack assemble(CraftingInput input) {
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
        public CustomFireworkStarRecipe() { super(); }

        @Override public boolean matches(CraftingInput input, Level level) {
            return com.kingodogo.buildscape.recipe.CustomFireworkRecipeLogic.matches(input.size(), input::getItem);
        }

        @Override public ItemStack assemble(CraftingInput input) {
            return com.kingodogo.buildscape.recipe.CustomFireworkRecipeLogic.assemble(input.size(), input::getItem);
        }

        @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return CUSTOM_FIREWORK_STAR.get(); }
    }

    private static final com.kingodogo.buildscape.recipe.framework.compiler.AliasResolver ALIASES =
            new com.kingodogo.buildscape.recipe.framework.compiler.AliasResolver();
    private static final ThreadLocal<net.minecraft.core.HolderLookup.Provider> EXTERNAL_LOOKUP =
            new ThreadLocal<>();
    private static final ThreadLocal<net.minecraft.core.HolderLookup.RegistryLookup<net.minecraft.world.item.Item>> ACTIVE_ITEM_LOOKUP =
            new ThreadLocal<>();
    private static volatile java.lang.reflect.Field recipeManagerRegistriesField;

    /** Run recipe binding/injection with an explicit registry lookup (26.3+ RecipeManager no longer retains one). */
    public static void withLookup(net.minecraft.core.HolderLookup.Provider lookup, Runnable action) {
        if (lookup == null) {
            action.run();
            return;
        }
        var previous = EXTERNAL_LOOKUP.get();
        EXTERNAL_LOOKUP.set(lookup);
        try {
            action.run();
        } finally {
            if (previous == null) EXTERNAL_LOOKUP.remove();
            else EXTERNAL_LOOKUP.set(previous);
        }
    }

    /** Inject Buildscape recipes using the server's active registry lookup, rebuild derived tables, and optionally resync players. */
    public static void applyServerRecipes(net.minecraft.server.MinecraftServer server,
                                          net.minecraft.world.item.crafting.RecipeManager manager,
                                          boolean syncPlayers) {
        if (server == null || manager == null) return;
        withLookup(server.reloadableRegistries().lookup(), () ->
                com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.bindResourceManager(
                        server.getResourceManager(), manager));
        manager.finalizeRecipeLoading(server.getWorldData().enabledFeatures());
        if (syncPlayers) {
            var playerList = server.getPlayerList();
            if (playerList != null && !playerList.getPlayers().isEmpty()) {
                var packet = new net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket(
                        manager.getSynchronizedItemProperties(),
                        manager.getSynchronizedStonecutterRecipes());
                for (var player : playerList.getPlayers()) {
                    player.connection.send(packet);
                    player.getRecipeBook().sendInitialRecipeBook(player);
                }
            }
        }
    }

    private static java.util.Optional<net.minecraft.core.HolderSet<net.minecraft.world.item.Item>> resolveItemTagOptional(
            net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tagKey) {
        var lookup = ACTIVE_ITEM_LOOKUP.get();
        if (lookup != null) {
            var found = lookup.get(tagKey);
            if (found.isPresent()) return java.util.Optional.of(found.get());
        }
        return BuiltInRegistries.ITEM.get(tagKey).map(h -> (net.minecraft.core.HolderSet<net.minecraft.world.item.Item>) h);
    }

    private static boolean areTagsBound() {
        return resolveItemTagOptional(net.minecraft.tags.TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("planks"))).isPresent();
    }

    static boolean isEmptySlot(String s) {
        if (s == null) return true;
        String trimmed = s.trim();
        return trimmed.isEmpty() || "{}".equals(trimmed)
                || trimmed.equalsIgnoreCase("air") || trimmed.equalsIgnoreCase("minecraft:air");
    }

    static String resolveAlias(String raw) {
        return raw == null ? "" : ALIASES.resolveString(raw.trim());
    }

    static String resolveJsonTagValue(String rawTag) {
        if (rawTag == null) return null;
        String trimmed = rawTag.trim();
        String resolved = ALIASES.resolveString(trimmed.startsWith("#") ? trimmed : "#" + trimmed);
        return resolved.startsWith("#") ? resolved.substring(1) : resolved;
    }

    static String resolveJsonItemValue(String rawItem) {
        return rawItem == null ? null : ALIASES.resolveString(rawItem.trim());
    }

    private static void bindItemLookup(net.minecraft.world.item.crafting.RecipeManager recipeManager) {
        var external = EXTERNAL_LOOKUP.get();
        if (external != null) {
            external.lookup(Registries.ITEM).ifPresent(ACTIVE_ITEM_LOOKUP::set);
            VANILLA_LOOKUP.set(external);
            if (ACTIVE_ITEM_LOOKUP.get() != null) return;
        }
        if (recipeManager == null) return;
        try {
            java.lang.reflect.Field field = recipeManagerRegistriesField;
            if (field == null) {
                for (java.lang.reflect.Field f : net.minecraft.world.item.crafting.RecipeManager.class.getDeclaredFields()) {
                    if (net.minecraft.core.HolderLookup.Provider.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        field = f;
                        recipeManagerRegistriesField = f;
                        break;
                    }
                }
            }
            if (field != null && field.get(recipeManager) instanceof net.minecraft.core.HolderLookup.Provider provider) {
                provider.lookup(Registries.ITEM).ifPresent(ACTIVE_ITEM_LOOKUP::set);
                VANILLA_LOOKUP.set(provider);
            }
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Failed to discover vanilla recipe lookup provider on {}", recipeManager.getClass().getName(), t);
        }
    }

    private static Ingredient parseIngredient(String s) {
        if (s == null || s.isEmpty() || "{}".equals(s)) return null;
        try {
            if (s.startsWith("[") && s.length() > 1 && s.charAt(1) != '"' && s.charAt(1) != '{' && s.charAt(1) != ']') {
                // Compiler alternative list such as [BS:a,BS:b,#F:tag]: not JSON, so resolve each entry here.
                String[] parts = s.substring(1, s.length() - 1).split(",");
                if (parts.length == 1) {
                    String resolved = ALIASES.resolveString(parts[0].trim());
                    if (resolved.startsWith("#")) {
                        Identifier tagId = Identifier.tryParse(resolved.substring(1));
                        if (tagId != null) {
                            var tag = resolveItemTagOptional(net.minecraft.tags.TagKey.create(Registries.ITEM, tagId));
                            return tag.map(Ingredient::of).orElse(null);
                        }
                    }
                }
                java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> holders = new ArrayList<>();
                for (String part : parts) {
                    String resolved = ALIASES.resolveString(part.trim());
                    boolean tag = resolved.startsWith("#");
                    Identifier partId = Identifier.tryParse(tag ? resolved.substring(1) : resolved);
                    if (partId == null) continue;
                    if (tag) {
                        var resolvedTag = resolveItemTagOptional(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, partId));
                        if (resolvedTag.isPresent()) {
                            for (net.minecraft.core.Holder<net.minecraft.world.item.Item> holder : resolvedTag.get()) {
                                holders.add(holder);
                            }
                        }
                    } else {
                        net.minecraft.world.item.Item item = com.kingodogo.buildscape.platform.Services.PLATFORM.getItem(
                                new com.kingodogo.buildscape.util.CommonId(partId.getNamespace(), partId.getPath()));
                        if (item != null && item != net.minecraft.world.item.Items.AIR) holders.add(BuiltInRegistries.ITEM.wrapAsHolder(item));
                    }
                }
                return holders.isEmpty() ? null : Ingredient.of(net.minecraft.core.HolderSet.direct(holders));
            }
            if (s.startsWith("{") || s.startsWith("[")) {
                com.google.gson.JsonElement parsed = com.google.gson.JsonParser.parseString(s);
                Identifier singleTagId = extractSingleTagId(parsed);
                if (singleTagId != null) {
                    var tag = resolveItemTagOptional(net.minecraft.tags.TagKey.create(Registries.ITEM, singleTagId));
                    return tag.map(Ingredient::of).orElse(null);
                }
                java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> holders = new ArrayList<>();
                collectIngredientHolders(parsed, holders);
                return holders.isEmpty() ? null : Ingredient.of(net.minecraft.core.HolderSet.direct(holders));
            } else if (s.startsWith("#")) {
                String resolved = ALIASES.resolveString(s);
                Identifier tagId = Identifier.tryParse(resolved.startsWith("#") ? resolved.substring(1) : resolved);
                if (tagId != null) {
                    var tag = resolveItemTagOptional(net.minecraft.tags.TagKey.create(Registries.ITEM, tagId));
                    return tag.map(Ingredient::of).orElse(null);
                }
            } else if (s.contains(":")) {
                String resolved = ALIASES.resolveString(s);
                Identifier parsedId = Identifier.tryParse(resolved);
                net.minecraft.world.item.Item item = parsedId == null ? null
                        : com.kingodogo.buildscape.platform.Services.PLATFORM.getItem(
                                new com.kingodogo.buildscape.util.CommonId(parsedId.getNamespace(), parsedId.getPath()));
                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                    return Ingredient.of(item);
                }
            }
        } catch (Throwable exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to parse recipe ingredient {}", s, exception);
        }
        return null;
    }

    private static Identifier extractSingleTagId(com.google.gson.JsonElement json) {
        if (json.isJsonArray()) {
            var arr = json.getAsJsonArray();
            return arr.size() == 1 ? extractSingleTagId(arr.get(0)) : null;
        }
        if (json.isJsonObject()) {
            var obj = json.getAsJsonObject();
            if (obj.has("tag") && obj.get("tag").isJsonPrimitive()) {
                String resolved = resolveJsonTagValue(obj.get("tag").getAsString());
                return resolved == null ? null : Identifier.tryParse(resolved);
            }
            return null;
        }
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            String val = json.getAsString().trim();
            if (val.startsWith("#")) {
                String resolved = resolveJsonTagValue(val);
                return resolved == null ? null : Identifier.tryParse(resolved);
            }
        }
        return null;
    }

    private static void collectIngredientHolders(com.google.gson.JsonElement json,
            java.util.List<net.minecraft.core.Holder<net.minecraft.world.item.Item>> holders) {
        if (json.isJsonArray()) {
            for (com.google.gson.JsonElement entry : json.getAsJsonArray()) collectIngredientHolders(entry, holders);
            return;
        }
        String value;
        if (json.isJsonObject()) {
            var object = json.getAsJsonObject();
            if (object.has("item")) value = resolveJsonItemValue(object.get("item").getAsString());
            else if (object.has("tag")) value = "#" + resolveJsonTagValue(object.get("tag").getAsString());
            else return;
        } else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            value = resolveAlias(json.getAsString());
        } else return;
        if (value == null || value.isEmpty()) return;
        boolean tag = value.startsWith("#");
        Identifier id = Identifier.tryParse(tag ? value.substring(1) : value);
        if (id == null) return;
        if (tag) {
            var resolvedTag = resolveItemTagOptional(net.minecraft.tags.TagKey.create(Registries.ITEM, id));
            if (resolvedTag.isPresent()) {
                for (var holder : resolvedTag.get()) holders.add(holder);
            }
        } else {
            var item = com.kingodogo.buildscape.platform.Services.PLATFORM.getItem(
                    new com.kingodogo.buildscape.util.CommonId(id.getNamespace(), id.getPath()));
            if (item != null && item != net.minecraft.world.item.Items.AIR) holders.add(BuiltInRegistries.ITEM.wrapAsHolder(item));
        }
    }

    private static ItemStackTemplate parseResult(String recipeId, String itemStr, int count, String nbt) {
        String resolved = itemStr != null && !itemStr.isBlank() ? ALIASES.resolveString(itemStr) : "minecraft:air";
        Identifier parsedId = Identifier.tryParse(resolved);
        net.minecraft.world.item.Item item = parsedId == null ? null
                : com.kingodogo.buildscape.platform.Services.PLATFORM.getItem(
                        new com.kingodogo.buildscape.util.CommonId(parsedId.getNamespace(), parsedId.getPath()));
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Skipping recipe {} with unknown or empty result item '{}'", recipeId, itemStr);
            return null;
        }
        // Built without an ItemStack: item components are not bound yet while recipes are injected during reload.
        net.minecraft.core.component.DataComponentPatch.Builder patch = net.minecraft.core.component.DataComponentPatch.builder();
        if (nbt != null && !nbt.isBlank()) {
            try {
                patch.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(net.minecraft.nbt.TagParser.parseCompoundFully(nbt)));
            } catch (Throwable exception) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to parse recipe result data for {}", itemStr, exception);
            }
        }
        return new ItemStackTemplate(BuiltInRegistries.ITEM.wrapAsHolder(item), count > 0 ? count : 1, patch.build());
    }

    public static RecipeHolder<?> createRecipe(com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe cr) {
        if (cr == null) return null;
        Identifier id = Identifier.tryParse(cr.id());
        if (id == null) return null;
        ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, id);
        String group = cr.group();
        String type =cr.type().toLowerCase(java.util.Locale.ROOT);
        if (type.startsWith("buildscape:")) type = type.substring("buildscape:".length());
        // Special recipes have no result item, so they must not go through the result check below.
        if (type.equals("confetti_configure")) return new RecipeHolder<>(key, CONFETTI_CONFIGURE_RECIPE);
        if (type.equals("clear_shulker_filters")) return new RecipeHolder<>(key, CLEAR_SHULKER_FILTERS_RECIPE);
        if (type.equals("saw_template_attach")) return new RecipeHolder<>(key, SAW_TEMPLATE_ATTACH_RECIPE);
        if (type.equals("vanilla_json")) return vanillaRecipe(key, cr.input());
        ItemStackTemplate result = parseResult(cr.id(), cr.resultItem(), cr.resultCount(), cr.resultNbt());
        if (result == null) return null;

        Recipe.CommonInfo common = new Recipe.CommonInfo(true);
        CraftingRecipe.CraftingBookInfo book = new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, group);

        switch (type) {
            case "confetti_configure" -> {
                return new RecipeHolder<>(key, CONFETTI_CONFIGURE_RECIPE);
            }
            case "saw_template_attach" -> {
                return new RecipeHolder<>(key, SAW_TEMPLATE_ATTACH_RECIPE);
            }
            case "clear_shulker_filters" -> {
                return new RecipeHolder<>(key, CLEAR_SHULKER_FILTERS_RECIPE);
            }
            case "shaped" -> {
                List<Optional<Ingredient>> ings = new ArrayList<>(cr.ingredients().size());
                boolean hasAny = false;
                for (int i = 0; i < cr.ingredients().size(); i++) {
                    String raw = cr.ingredients().get(i);
                    if (isEmptySlot(raw)) {
                        ings.add(Optional.empty());
                    } else {
                        Ingredient ing = parseIngredient(raw);
                        if (ing == null) return null;
                        ings.add(Optional.of(ing));
                        hasAny = true;
                    }
                }
                if (!hasAny) return null;
                ShapedRecipePattern pattern = new ShapedRecipePattern(cr.width(), cr.height(), ings, Optional.empty());
                return new RecipeHolder<>(key, new ShapedRecipe(common, book, pattern, result));
            }
            case "haze_bush_dye" -> {
                List<Ingredient> ings = new ArrayList<>();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                return new RecipeHolder<>(key, new HazeBushDyeRecipe(common, book, result, ings));
            }
            case "jar_contents_copy" -> {
                List<Ingredient> ings = new ArrayList<>();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                return new RecipeHolder<>(key, new JarContentsCopyRecipe(common, book, result, ings));
            }
            case "shapeless" -> {
                List<Ingredient> ings = new ArrayList<>();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                return new RecipeHolder<>(key, new ShapelessRecipe(common, book, result, ings));
            }
            case "shaped_durability" -> {
                List<Optional<Ingredient>> ings = new ArrayList<>(cr.ingredients().size());
                boolean hasAny = false;
                for (int i = 0; i < cr.ingredients().size(); i++) {
                    String raw = cr.ingredients().get(i);
                    if (isEmptySlot(raw)) {
                        ings.add(Optional.empty());
                    } else {
                        Ingredient ing = parseIngredient(raw);
                        if (ing == null) return null;
                        ings.add(Optional.of(ing));
                        hasAny = true;
                    }
                }
                if (!hasAny) return null;
                ShapedRecipePattern pattern = new ShapedRecipePattern(cr.width(), cr.height(), ings, Optional.empty());
                int dmg = cr.damageAmount() > 0 ? cr.damageAmount() : 1;
                return new RecipeHolder<>(key, new ShapedDurabilityRecipe(common, book, pattern, result, dmg));
            }
            case "shapeless_durability" -> {
                List<Ingredient> ings = new ArrayList<>();
                for (String s : cr.ingredients()) {
                    Ingredient ing = parseIngredient(s);
                    if (ing == null) return null;
                    ings.add(ing);
                }
                if (ings.isEmpty()) return null;
                int dmg = cr.damageAmount() > 0 ? cr.damageAmount() : 1;
                return new RecipeHolder<>(key, new ShapelessDurabilityRecipe(common, book, result, ings, dmg));
            }
            case "stonecutting" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                return new RecipeHolder<>(key, new net.minecraft.world.item.crafting.StonecutterRecipe(common, input, result));
            }
            case "smelting" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                AbstractCookingRecipe.CookingBookInfo cookBook = new AbstractCookingRecipe.CookingBookInfo(CookingBookCategory.MISC, group);
                return new RecipeHolder<>(key, new net.minecraft.world.item.crafting.SmeltingRecipe(common, cookBook, input, result, cr.experience(), cr.cookingTime()));
            }
            case "blasting" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                AbstractCookingRecipe.CookingBookInfo cookBook = new AbstractCookingRecipe.CookingBookInfo(CookingBookCategory.MISC, group);
                return new RecipeHolder<>(key, new net.minecraft.world.item.crafting.BlastingRecipe(common, cookBook, input, result, cr.experience(), cr.cookingTime()));
            }
            case "smoking" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                AbstractCookingRecipe.CookingBookInfo cookBook = new AbstractCookingRecipe.CookingBookInfo(CookingBookCategory.MISC, group);
                return new RecipeHolder<>(key, new net.minecraft.world.item.crafting.SmokingRecipe(common, cookBook, input, result, cr.experience(), cr.cookingTime()));
            }
            case "campfire", "campfire_cooking" -> {
                Ingredient input = parseIngredient(cr.input());
                if (input == null) return null;
                AbstractCookingRecipe.CookingBookInfo cookBook = new AbstractCookingRecipe.CookingBookInfo(CookingBookCategory.MISC, group);
                return new RecipeHolder<>(key, new net.minecraft.world.item.crafting.CampfireCookingRecipe(common, cookBook, input, result, cr.experience(), cr.cookingTime()));
            }
            case "smithing" -> {
                boolean hasAddition = !isEmptySlot(cr.addition());
                String resolvedAddition = hasAddition ? resolveAlias(cr.addition()) : "";
                boolean needsTemplate = hasAddition && resolvedAddition.contains("minecraft:netherite_ingot");
                Ingredient templateIng = needsTemplate ? parseIngredient("minecraft:netherite_upgrade_smithing_template") : null;
                if (needsTemplate && templateIng == null) return null;
                Optional<Ingredient> template = Optional.ofNullable(templateIng);
                Ingredient base = parseIngredient(cr.input());
                if (base == null) return null;
                Ingredient addition = hasAddition ? parseIngredient(resolvedAddition) : null;
                if (hasAddition && addition == null) return null;
                return new RecipeHolder<>(key, new net.minecraft.world.item.crafting.SmithingTransformRecipe(common, template, base, Optional.ofNullable(addition), result));
            }
            default -> {
                return null;
            }
        }
    }

    private static final ThreadLocal<net.minecraft.core.HolderLookup.Provider> VANILLA_LOOKUP = new ThreadLocal<>();

    /** Recipe types BDRE does not compile (for example botanypots:crop) go through the vanilla recipe codec. */
    private static net.minecraft.world.item.crafting.RecipeHolder<?> vanillaRecipe(net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> id, String json) {
        try {
            var provider = VANILLA_LOOKUP.get();
            com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops = provider != null
                    ? net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, provider)
                    : com.mojang.serialization.JsonOps.INSTANCE;
            var parsed = net.minecraft.world.item.crafting.Recipe.DIRECT_CODEC.parse(ops, com.google.gson.JsonParser.parseString(json));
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

    private static final Identifier FROST_STEW_JSON_ID =
            Identifier.fromNamespaceAndPath("buildscape", "suspicious_stew_frost");
    private static final String FROST_STEW_PACK_ID =
            "buildscape:buildscape_autogen/crafting/suspicious_stew_frost";

    public static void injectRecipes(net.minecraft.world.item.crafting.RecipeManager recipeManager,
                                     java.util.List<com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe> recipes) {
        if (recipeManager == null || recipes == null || recipes.isEmpty()) return;
        java.util.Collection<RecipeHolder<?>> existingRecipes = recipeManager.getRecipes();
        boolean hasDataPackFrostStew = existingRecipes.stream()
                .anyMatch(holder -> holder != null && FROST_STEW_JSON_ID.equals(holder.id().identifier()));
        java.util.List<RecipeHolder<?>> nativeRecipes = new ArrayList<>();
        bindItemLookup(recipeManager);
        try {
            if (!areTagsBound()) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Skipping Buildscape recipe injection because item tags are not bound yet");
                return;
            }
            for (com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe cr : recipes) {
                if (hasDataPackFrostStew && cr != null && FROST_STEW_PACK_ID.equals(cr.id())) {
                    continue;
                }
                RecipeHolder<?> holder = createRecipe(cr);
                if (holder != null) nativeRecipes.add(holder);
            }
        } finally {
            ACTIVE_ITEM_LOOKUP.remove();
            VANILLA_LOOKUP.remove();
        }
        var merged = com.kingodogo.buildscape.recipe.framework.integration.RecipeManagerInjector
                .mergeById(existingRecipes, nativeRecipes, holder -> holder.id());
        try {
            net.minecraft.world.item.crafting.RecipeMap map = createRecipeMap(merged.values());
            java.lang.reflect.Field field = net.minecraft.world.item.crafting.RecipeManager.class.getDeclaredField("recipes");
            field.setAccessible(true);
            field.set(recipeManager, map);
            java.lang.reflect.Field learnableField = net.minecraft.world.item.crafting.RecipeManager.class.getDeclaredField("learnableRecipes");
            learnableField.setAccessible(true);
            java.util.List<RecipeHolder<?>> learnable = merged.values().stream()
                    .filter(holder -> !holder.value().isSpecial())
                    .toList();
            learnableField.set(recipeManager, learnable);
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.info(
                    "Injected {} Buildscape recipes (total {} in RecipeManager, {} learnable)",
                    nativeRecipes.size(), merged.size(), learnable.size());
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Failed to inject recipes into RecipeManager on 26.3", t);
        }
    }

    private static final class BoundRecipeReference extends net.minecraft.core.Holder.Reference<Recipe<?>> {
        BoundRecipeReference(ResourceKey<Recipe<?>> key, Recipe<?> value) {
            super(Type.STAND_ALONE, null, key, value);
        }
    }

    private static net.minecraft.world.item.crafting.RecipeMap createRecipeMap(
            java.util.Collection<RecipeHolder<?>> recipes) {
        java.util.Map<ResourceKey<Recipe<?>>, net.minecraft.core.Holder.Reference<Recipe<?>>> refs =
                new LinkedHashMap<>();
        for (RecipeHolder<?> holder : recipes) {
            refs.put(holder.id(), new BoundRecipeReference(holder.id(), holder.value()));
        }
        // Call RecipeMap.create(HolderLookup) so Fabric API's RecipeMapMixin initializes
        // bySyncedSerializer and loader hooks run consistently across Fabric/Forge/NeoForge.
        net.minecraft.core.HolderLookup<Recipe<?>> lookup = new net.minecraft.core.HolderLookup<>() {
            @Override
            public java.util.stream.Stream<net.minecraft.core.Holder.Reference<Recipe<?>>> listElements() {
                return refs.values().stream();
            }

            @Override
            public java.util.stream.Stream<net.minecraft.core.HolderSet.Named<Recipe<?>>> listTags() {
                return java.util.stream.Stream.empty();
            }

            @Override
            public java.util.Optional<net.minecraft.core.Holder.Reference<Recipe<?>>> get(
                    ResourceKey<Recipe<?>> key) {
                return java.util.Optional.ofNullable(refs.get(key));
            }

            @Override
            public java.util.Optional<net.minecraft.core.HolderSet.Named<Recipe<?>>> get(
                    net.minecraft.tags.TagKey<Recipe<?>> tag) {
                return java.util.Optional.empty();
            }
        };
        return net.minecraft.world.item.crafting.RecipeMap.create(lookup);
    }
}
