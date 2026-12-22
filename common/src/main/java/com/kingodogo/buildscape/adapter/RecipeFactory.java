package com.kingodogo.buildscape.adapter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.kingodogo.buildscape.item.BuildersPouchItem;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.RegistrySupplier;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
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
                    () -> new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(SawTemplateAttachRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<ClearShulkerFiltersRecipe>> CLEAR_SHULKER_FILTERS =
            Services.REGISTRY.registerRecipeSerializer("clear_shulker_filters",
                    () -> new SimpleCraftingRecipeSerializer<>(ClearShulkerFiltersRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<ConfettiConfigureRecipe>> CONFETTI_CONFIGURE =
            Services.REGISTRY.registerRecipeSerializer("confetti_configure",
                    () -> new SimpleCraftingRecipeSerializer<>(ConfettiConfigureRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<InfinitePhoenixFireworkStarRecipe>> INFINITE_PHOENIX =
            Services.REGISTRY.registerRecipeSerializer("infinite_phoenix_firework_star",
                    () -> new SimpleCraftingRecipeSerializer<>(InfinitePhoenixFireworkStarRecipe::new));
    private static final RegistrySupplier<RecipeSerializer<CustomFireworkStarRecipe>> CUSTOM_FIREWORK_STAR =
            Services.REGISTRY.registerRecipeSerializer("custom_firework_star",
                    () -> new SimpleCraftingRecipeSerializer<>(CustomFireworkStarRecipe::new));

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
        @Override public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < input.getContainerSize(); i++) remaining.set(i,
                    com.kingodogo.buildscape.recipe.DurabilityRecipeLogic.getRemainingItem(input.getItem(i), damageAmount));
            return remaining;
        }
        @Override public RecipeSerializer<?> getSerializer() { return SHAPED_DURABILITY.get(); }
    }

    private static final class ShapedDurabilitySerializer implements RecipeSerializer<ShapedDurabilityRecipe> {
        private static final Codec<ShapedDurabilityRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(ShapedDurabilityRecipe::getGroup),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(ShapedDurabilityRecipe::category),
                ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.recipePattern),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.recipeResult),
                com.mojang.serialization.Codec.INT.optionalFieldOf("damageAmount", 1).forGetter(recipe -> recipe.damageAmount)
        ).apply(instance, ShapedDurabilityRecipe::new));
        @Override public Codec<ShapedDurabilityRecipe> codec() { return CODEC; }
        @Override public ShapedDurabilityRecipe fromNetwork(FriendlyByteBuf buffer) {
            return new ShapedDurabilityRecipe(buffer.readUtf(), buffer.readEnum(CraftingBookCategory.class),
                    ShapedRecipePattern.fromNetwork(buffer), buffer.readItem(), buffer.readVarInt());
        }
        @Override public void toNetwork(FriendlyByteBuf buffer, ShapedDurabilityRecipe recipe) {
            buffer.writeUtf(recipe.getGroup());
            buffer.writeEnum(recipe.category());
            recipe.recipePattern.toNetwork(buffer);
            buffer.writeItem(recipe.recipeResult);
            buffer.writeVarInt(recipe.damageAmount);
        }
    }

    public static final class HazeBushDyeRecipe extends ShapelessRecipe {

        private HazeBushDyeRecipe(String group, CraftingBookCategory category, ItemStack result,
                                          NonNullList<Ingredient> ingredients) {
            super(group, category, result, ingredients);
        }

        @Override public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            ItemStack result = super.assemble(input, registries);
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack bush = input.getItem(i);
                if (getIngredients().get(0).test(bush)) {
                    CompoundTag data = bush.getTag();
                    if (data != null) {
                        if (data.contains("BlockStateTag", Tag.TAG_COMPOUND)) result.addTagElement("BlockStateTag", data.getCompound("BlockStateTag").copy());
                        if (data.contains("HasHaze")) result.addTagElement("HasHaze", data.get("HasHaze").copy());
                    }
                    return result;
                }
            }
            return result;
        }

        @Override public RecipeSerializer<?> getSerializer() { return HAZE_BUSH_DYE.get(); }
    }

    private static final class HazeBushDyeSerializer implements RecipeSerializer<HazeBushDyeRecipe> {
        private static final Codec<HazeBushDyeRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(HazeBushDyeRecipe::getGroup),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(HazeBushDyeRecipe::category),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.getResultItem(RegistryAccess.EMPTY)),
                Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").forGetter(recipe -> java.util.List.copyOf(recipe.getIngredients()))
        ).apply(instance, (group, category, result, ingredients) ->
                new HazeBushDyeRecipe(group, category, result, toNonNullList(ingredients))));

        @Override public Codec<HazeBushDyeRecipe> codec() { return CODEC; }
        @Override public HazeBushDyeRecipe fromNetwork(FriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
            int count = buffer.readVarInt();
            NonNullList<Ingredient> ingredients = NonNullList.withSize(count, Ingredient.EMPTY);
            for (int i = 0; i < count; i++) ingredients.set(i, Ingredient.fromNetwork(buffer));
            ItemStack result = buffer.readItem();
            return new HazeBushDyeRecipe(group, category, result, ingredients);
        }
        @Override public void toNetwork(FriendlyByteBuf buffer, HazeBushDyeRecipe recipe) {
            buffer.writeUtf(recipe.getGroup());
            buffer.writeEnum(recipe.category());
            buffer.writeVarInt(recipe.getIngredients().size());
            for (Ingredient ingredient : recipe.getIngredients()) ingredient.toNetwork(buffer);
            buffer.writeItem(recipe.getResultItem(RegistryAccess.EMPTY));
        }

        private static NonNullList<Ingredient> toNonNullList(java.util.List<Ingredient> values) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            ingredients.addAll(values);
            return ingredients;
        }
    }

    /** Shapeless recipe that carries the first ingredient's item data (a jar's stored contents) onto the result. */
    public static final class JarContentsCopyRecipe extends ShapelessRecipe {

        private JarContentsCopyRecipe(String group, CraftingBookCategory category, ItemStack result,
                                          NonNullList<Ingredient> ingredients) {
            super(group, category, result, ingredients);
        }

        @Override public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            ItemStack result = super.assemble(input, registries);
            if (getIngredients().isEmpty()) return result;
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack jar = input.getItem(i);
                if (getIngredients().get(0).test(jar)) {
                    CompoundTag data = jar.getTag();
                    if (data != null) result.getOrCreateTag().merge(data.copy());
                    return result;
                }
            }
            return result;
        }

        @Override public RecipeSerializer<?> getSerializer() { return JAR_CONTENTS_COPY.get(); }
    }

    private static final class JarContentsCopySerializer implements RecipeSerializer<JarContentsCopyRecipe> {
        private static final Codec<JarContentsCopyRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(JarContentsCopyRecipe::getGroup),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(JarContentsCopyRecipe::category),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.getResultItem(RegistryAccess.EMPTY)),
                Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").forGetter(recipe -> java.util.List.copyOf(recipe.getIngredients()))
        ).apply(instance, (group, category, result, ingredients) ->
                new JarContentsCopyRecipe(group, category, result, toNonNullList(ingredients))));

        @Override public Codec<JarContentsCopyRecipe> codec() { return CODEC; }
        @Override public JarContentsCopyRecipe fromNetwork(FriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
            int count = buffer.readVarInt();
            NonNullList<Ingredient> ingredients = NonNullList.withSize(count, Ingredient.EMPTY);
            for (int i = 0; i < count; i++) ingredients.set(i, Ingredient.fromNetwork(buffer));
            ItemStack result = buffer.readItem();
            return new JarContentsCopyRecipe(group, category, result, ingredients);
        }
        @Override public void toNetwork(FriendlyByteBuf buffer, JarContentsCopyRecipe recipe) {
            buffer.writeUtf(recipe.getGroup());
            buffer.writeEnum(recipe.category());
            buffer.writeVarInt(recipe.getIngredients().size());
            for (Ingredient ingredient : recipe.getIngredients()) ingredient.toNetwork(buffer);
            buffer.writeItem(recipe.getResultItem(RegistryAccess.EMPTY));
        }

        private static NonNullList<Ingredient> toNonNullList(java.util.List<Ingredient> values) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            ingredients.addAll(values);
            return ingredients;
        }
    }

    public static final class ShapelessDurabilityRecipe extends ShapelessRecipe {
        private final int damageAmount;

        private ShapelessDurabilityRecipe(String group, CraftingBookCategory category, ItemStack result,
                                          NonNullList<Ingredient> ingredients, int damageAmount) {
            super(group, category, result, ingredients);
            this.damageAmount = damageAmount;
        }

        @Override public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < input.getContainerSize(); i++) {
                remaining.set(i, com.kingodogo.buildscape.recipe.DurabilityRecipeLogic.getRemainingItem(
                        input.getItem(i), damageAmount));
            }
            return remaining;
        }

        @Override public RecipeSerializer<?> getSerializer() { return SHAPELESS_DURABILITY.get(); }
    }

    private static final class ShapelessDurabilitySerializer implements RecipeSerializer<ShapelessDurabilityRecipe> {
        private static final Codec<ShapelessDurabilityRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(ShapelessDurabilityRecipe::getGroup),
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(ShapelessDurabilityRecipe::category),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.getResultItem(RegistryAccess.EMPTY)),
                Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").forGetter(recipe -> java.util.List.copyOf(recipe.getIngredients())),
                com.mojang.serialization.Codec.INT.optionalFieldOf("damageAmount", 1).forGetter(recipe -> recipe.damageAmount)
        ).apply(instance, (group, category, result, ingredients, damageAmount) ->
                new ShapelessDurabilityRecipe(group, category, result, toNonNullList(ingredients), damageAmount)));

        @Override public Codec<ShapelessDurabilityRecipe> codec() { return CODEC; }
        @Override public ShapelessDurabilityRecipe fromNetwork(FriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
            int count = buffer.readVarInt();
            NonNullList<Ingredient> ingredients = NonNullList.withSize(count, Ingredient.EMPTY);
            for (int i = 0; i < count; i++) ingredients.set(i, Ingredient.fromNetwork(buffer));
            ItemStack result = buffer.readItem();
            return new ShapelessDurabilityRecipe(group, category, result, ingredients, buffer.readVarInt());
        }
        @Override public void toNetwork(FriendlyByteBuf buffer, ShapelessDurabilityRecipe recipe) {
            buffer.writeUtf(recipe.getGroup());
            buffer.writeEnum(recipe.category());
            buffer.writeVarInt(recipe.getIngredients().size());
            for (Ingredient ingredient : recipe.getIngredients()) ingredient.toNetwork(buffer);
            buffer.writeItem(recipe.getResultItem(RegistryAccess.EMPTY));
            buffer.writeVarInt(recipe.damageAmount);
        }

        private static NonNullList<Ingredient> toNonNullList(java.util.List<Ingredient> values) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            ingredients.addAll(values);
            return ingredients;
        }
    }

    public static final class SawTemplateAttachRecipe extends CustomRecipe {
        public SawTemplateAttachRecipe(CraftingBookCategory category) { super(category); }
        @Override public boolean matches(net.minecraft.world.inventory.CraftingContainer input, Level level) {
            return findPair(input) != null;
        }
        @Override public ItemStack assemble(net.minecraft.world.inventory.CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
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
        @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 1; }
        @Override public RecipeSerializer<?> getSerializer() { return SAW_TEMPLATE_ATTACH.get(); }
        @Override public NonNullList<ItemStack> getRemainingItems(net.minecraft.world.inventory.CraftingContainer input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack s = input.getItem(i);
                if (s.getItem() instanceof com.kingodogo.buildscape.item.SawItem
                        && com.kingodogo.buildscape.item.SawItem.getAttachedTemplateItemId(s) != null) {
                    remaining.set(i, com.kingodogo.buildscape.item.SawItem.createAttachedTemplateStack(s));
                    break;
                }
            }
            return remaining;
        }
        private static ItemStack[] findPair(net.minecraft.world.inventory.CraftingContainer input) {
            ItemStack saw = ItemStack.EMPTY, tmpl = ItemStack.EMPTY;
            for (int i = 0; i < input.getContainerSize(); i++) {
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

        @Override public boolean matches(CraftingContainer input, Level level) {
            ItemStack filtered = ItemStack.EMPTY;
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                if (!filtered.isEmpty() || !isSupported(stack)) return false;
                filtered = stack;
            }
            return !filtered.isEmpty() && hasFilters(filtered);
        }

        @Override public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack stack = input.getItem(i);
                if (!stack.isEmpty() && isSupported(stack) && hasFilters(stack)) {
                    ItemStack result = stack.copyWithCount(1);
                    clearFilters(result);
                    return result;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 1; }
        @Override public RecipeSerializer<?> getSerializer() { return CLEAR_SHULKER_FILTERS.get(); }

        private static boolean isSupported(ItemStack stack) {
            return stack.getItem() instanceof BuildersPouchItem
                    || stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock;
        }

        private static CompoundTag shulkerTag(ItemStack stack) {
            return BlockItem.getBlockEntityData(stack);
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
            BlockItem.setBlockEntityData(stack, net.minecraft.world.level.block.entity.BlockEntityType.SHULKER_BOX, tag);
        }
    }

    public static final class ConfettiConfigureRecipe extends CustomRecipe {
        public ConfettiConfigureRecipe(CraftingBookCategory category) { super(category); }

        private static java.util.List<ItemStack> collectInputs(net.minecraft.world.inventory.CraftingContainer input) {
            java.util.List<ItemStack> list = new java.util.ArrayList<>(input.getContainerSize());
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack s = input.getItem(i);
                if (!s.isEmpty()) list.add(s);
            }
            return list;
        }
        @Override public boolean matches(CraftingContainer input, Level level) {
            if (com.kingodogo.buildscape.item.CustomizableConfettiItem.matchesCustomizeRecipe(collectInputs(input))) return true;
            int confetti = 0, gunpowder = 0;
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.is(com.kingodogo.buildscape.item.ModItems.CONFETTI_ITEM.get().asItem())) confetti++;
                else if (stack.is(net.minecraft.world.item.Items.GUNPOWDER)) gunpowder++;
                else return false;
            }
            return confetti == 1 && gunpowder >= 1;
        }

        @Override public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            java.util.List<ItemStack> customInputs = collectInputs(input);
            if (com.kingodogo.buildscape.item.CustomizableConfettiItem.matchesCustomizeRecipe(customInputs)) {
                return com.kingodogo.buildscape.item.CustomizableConfettiItem.assembleCustomizeRecipe(customInputs);
            }
            ItemStack confetti = ItemStack.EMPTY;
            int gunpowder = 0;
            for (int i = 0; i < input.getContainerSize(); i++) {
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

        @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
        @Override public RecipeSerializer<?> getSerializer() { return CONFETTI_CONFIGURE.get(); }
    }

    public static final class InfinitePhoenixFireworkStarRecipe extends CustomRecipe {
        public InfinitePhoenixFireworkStarRecipe(CraftingBookCategory category) { super(category); }

        @Override public boolean matches(CraftingContainer input, Level level) {
            int gunpowder = 0, paper = 0, star = 0;
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.is(net.minecraft.world.item.Items.GUNPOWDER)) gunpowder++;
                else if (stack.is(net.minecraft.world.item.Items.PAPER)) paper++;
                else if (stack.is(com.kingodogo.buildscape.item.ModItems.INFINITE_PHOENIX_FIREWORK_STAR.get().asItem())) star++;
                else return false;
            }
            return gunpowder >= 1 && gunpowder <= 3 && paper == 1 && star == 1;
        }

        @Override public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            int flight = 0;
            ItemStack star = ItemStack.EMPTY;
            for (int i = 0; i < input.getContainerSize(); i++) {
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

        @Override public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
            net.minecraft.core.NonNullList<ItemStack> remaining = net.minecraft.core.NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < input.getContainerSize(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.is(com.kingodogo.buildscape.item.ModItems.INFINITE_PHOENIX_FIREWORK_STAR.get().asItem())) {
                    ItemStack single = stack.copy();
                    single.setCount(1);
                    remaining.set(i, single);
                }
            }
            return remaining;
        }

        @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 3; }
        @Override public RecipeSerializer<?> getSerializer() { return INFINITE_PHOENIX.get(); }
    }

    public static final class CustomFireworkStarRecipe extends CustomRecipe {
        public CustomFireworkStarRecipe(CraftingBookCategory category) { super(category); }

        @Override public boolean matches(CraftingContainer input, Level level) {
            return com.kingodogo.buildscape.recipe.CustomFireworkRecipeLogic.matches(input.getContainerSize(), input::getItem);
        }

        @Override public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            return com.kingodogo.buildscape.recipe.CustomFireworkRecipeLogic.assemble(input.getContainerSize(), input::getItem);
        }

        @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
        @Override public RecipeSerializer<?> getSerializer() { return CUSTOM_FIREWORK_STAR.get(); }
    }

    private static Ingredient parseIngredient(String s) {
        if (s == null || s.isEmpty() || "{}".equals(s)) return Ingredient.EMPTY;
        try {
            if (s.startsWith("{") || s.startsWith("[")) {
                com.google.gson.JsonElement json = resolveIngredientItems(com.google.gson.JsonParser.parseString(s));
                if (json == null) return Ingredient.EMPTY;
                return Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).result().orElse(Ingredient.EMPTY);
            } else if (s.startsWith("#")) {
                return Services.PLATFORM.createTagIngredient(com.kingodogo.buildscape.util.CommonId.parse(s.substring(1)));
            } else if (s.contains(":")) {
                net.minecraft.world.item.Item item = Services.PLATFORM.getItem(com.kingodogo.buildscape.util.CommonId.parse(s));
                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                    return Ingredient.of(item);
                }
            }
        } catch (Throwable ignored) {}
        return Ingredient.EMPTY;
    }

    /** Drops unresolved alternatives; null when nothing that satisfies the ingredient is left. */
    private static com.google.gson.JsonElement resolveIngredientItems(com.google.gson.JsonElement json) {
        if (json.isJsonArray()) return resolveIngredientArray(json.getAsJsonArray(), false);
        if (json.isJsonObject()) {
            com.google.gson.JsonObject object = json.getAsJsonObject();
            if (object.has("item") && object.get("item").isJsonPrimitive()
                    && object.get("item").getAsJsonPrimitive().isString()) {
                net.minecraft.world.item.Item item = Services.PLATFORM.getItem(
                        com.kingodogo.buildscape.util.CommonId.parse(object.get("item").getAsString()));
                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                    object.addProperty("item", Services.PLATFORM.getItemId(item).toString());
                } else {
                    return null;
                }
            }
            boolean intersection = isIntersection(object);
            for (String nestedKey : java.util.List.of("children", "values", "ingredient", "ingredients", "base", "subtracted", "first", "second")) {
                com.google.gson.JsonElement nested = object.get(nestedKey);
                if (nested == null || !(nested.isJsonArray() || nested.isJsonObject())) continue;
                com.google.gson.JsonElement resolved = intersection && nested.isJsonArray()
                        ? resolveIngredientArray(nested.getAsJsonArray(), true)
                        : resolveIngredientItems(nested);
                if (resolved == null) {
                    // Subtracting something that does not exist leaves the base as it is.
                    return nestedKey.equals("subtracted") ? object.get("base") : null;
                }
                object.add(nestedKey, resolved);
            }
        }
        return json;
    }

    private static com.google.gson.JsonArray resolveIngredientArray(com.google.gson.JsonArray array, boolean requireAll) {
        com.google.gson.JsonArray kept = new com.google.gson.JsonArray();
        for (com.google.gson.JsonElement child : array) {
            com.google.gson.JsonElement resolved = resolveIngredientItems(child);
            if (resolved == null) {
                if (requireAll) return null;
            } else if (!requireAll && resolved.isJsonArray()) {
                kept.addAll(resolved.getAsJsonArray());
            } else {
                kept.add(resolved);
            }
        }
        return kept.size() > 0 ? kept : null;
    }

    private static boolean isIntersection(com.google.gson.JsonObject object) {
        for (String typeKey : java.util.List.of("type", "fabric:type")) {
            com.google.gson.JsonElement type = object.get(typeKey);
            if (type != null && type.isJsonPrimitive()
                    && (type.getAsString().endsWith(":intersection") || type.getAsString().equals("fabric:all"))) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack parseResult(String itemStr, int count, String nbt) {
        ResourceLocation itemId = itemStr == null ? null : ResourceLocation.tryParse(itemStr);
        if (itemId == null) return null;
        net.minecraft.world.item.Item item = Services.PLATFORM.getItem(
                new com.kingodogo.buildscape.util.CommonId(itemId.getNamespace(), itemId.getPath()));
        if (item == null || item == net.minecraft.world.item.Items.AIR) return null;
        ItemStack stack = new ItemStack(item, count > 0 ? count : 1);
        if (nbt != null && !nbt.isBlank()) {
            try {
                stack.setTag(net.minecraft.nbt.TagParser.parseTag(nbt));
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Invalid recipe result NBT for {}", itemStr, exception);
                return null;
            }
        }
        return stack;
    }

    private static boolean isAirPlaceholder(String raw) {
        return raw == null || raw.isBlank() || "{}".equals(raw)
                || "air".equalsIgnoreCase(raw) || "minecraft:air".equalsIgnoreCase(raw);
    }

    private static Ingredient requiredIngredient(String raw) {
        Ingredient ingredient = parseIngredient(raw);
        return ingredient == null || ingredient.isEmpty() ? null : ingredient;
    }

    /** Keeps empty pattern slots; null when a filled slot is unresolved or every slot is empty. */
    private static NonNullList<Ingredient> shapedIngredients(java.util.List<String> raw) {
        NonNullList<Ingredient> ingredients = NonNullList.withSize(raw.size(), Ingredient.EMPTY);
        boolean hasAny = false;
        for (int i = 0; i < raw.size(); i++) {
            if (isAirPlaceholder(raw.get(i))) continue;
            Ingredient ingredient = requiredIngredient(raw.get(i));
            if (ingredient == null) return null;
            ingredients.set(i, ingredient);
            hasAny = true;
        }
        return hasAny ? ingredients : null;
    }

    private static NonNullList<Ingredient> shapelessIngredients(java.util.List<String> raw) {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (String value : raw) {
            if (isAirPlaceholder(value)) continue;
            Ingredient ingredient = requiredIngredient(value);
            if (ingredient == null) return null;
            ingredients.add(ingredient);
        }
        return ingredients.isEmpty() ? null : ingredients;
    }

    public static net.minecraft.world.item.crafting.RecipeHolder<?> createRecipe(com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe cr) {
        if (cr == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(cr.id());
        if (id == null) return null;
        String group = cr.group();
        String type = cr.type().toLowerCase(java.util.Locale.ROOT);
        if (type.startsWith("buildscape:")) type = type.substring("buildscape:".length());
        if (type.equals("vanilla_json")) return vanillaRecipe(id, cr.input());
        boolean fixedResult = !type.equals("confetti_configure") && !type.equals("saw_template_attach")
                && !type.equals("clear_shulker_filters");
        ItemStack result = fixedResult
                ? parseResult(cr.resultItem(), cr.resultCount(), cr.resultNbt()) : ItemStack.EMPTY;
        if (fixedResult && (result == null || result.isEmpty())) return null;

        switch (type) {
            case "confetti_configure" -> {
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new ConfettiConfigureRecipe(CraftingBookCategory.MISC));
            }
            case "saw_template_attach" -> {
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new SawTemplateAttachRecipe(CraftingBookCategory.MISC));
            }
            case "clear_shulker_filters" -> {
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new ClearShulkerFiltersRecipe(CraftingBookCategory.MISC));
            }
            case "shaped" -> {
                NonNullList<Ingredient> ings = shapedIngredients(cr.ingredients());
                if (ings == null) return null;
                ShapedRecipePattern pattern = new ShapedRecipePattern(cr.width(), cr.height(), ings, java.util.Optional.empty());
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new ShapedRecipe(group, CraftingBookCategory.MISC, pattern, result));
            }
            case "haze_bush_dye" -> {
                NonNullList<Ingredient> ings = shapelessIngredients(cr.ingredients());
                if (ings == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new HazeBushDyeRecipe(group, CraftingBookCategory.MISC, result, ings));
            }
            case "jar_contents_copy" -> {
                NonNullList<Ingredient> ings = shapelessIngredients(cr.ingredients());
                if (ings == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new JarContentsCopyRecipe(group, CraftingBookCategory.MISC, result, ings));
            }
            case "shapeless" -> {
                NonNullList<Ingredient> ings = shapelessIngredients(cr.ingredients());
                if (ings == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new ShapelessRecipe(group, CraftingBookCategory.MISC, result, ings));
            }
            case "shaped_durability" -> {
                NonNullList<Ingredient> ings = shapedIngredients(cr.ingredients());
                if (ings == null) return null;
                ShapedRecipePattern pattern = new ShapedRecipePattern(cr.width(), cr.height(), ings, java.util.Optional.empty());
                int dmg = cr.damageAmount() > 0 ? cr.damageAmount() : 1;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new ShapedDurabilityRecipe(group, CraftingBookCategory.MISC, pattern, result, dmg));
            }
            case "shapeless_durability" -> {
                NonNullList<Ingredient> ings = shapelessIngredients(cr.ingredients());
                if (ings == null) return null;
                int dmg = cr.damageAmount() > 0 ? cr.damageAmount() : 1;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new ShapelessDurabilityRecipe(group, CraftingBookCategory.MISC, result, ings, dmg));
            }
            case "stonecutting" -> {
                Ingredient input = requiredIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new net.minecraft.world.item.crafting.StonecutterRecipe(group, input, result));
            }
            case "smelting" -> {
                Ingredient input = requiredIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new net.minecraft.world.item.crafting.SmeltingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "blasting" -> {
                Ingredient input = requiredIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new net.minecraft.world.item.crafting.BlastingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "smoking" -> {
                Ingredient input = requiredIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new net.minecraft.world.item.crafting.SmokingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "campfire", "campfire_cooking" -> {
                Ingredient input = requiredIngredient(cr.input());
                if (input == null) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new net.minecraft.world.item.crafting.CampfireCookingRecipe(group, net.minecraft.world.item.crafting.CookingBookCategory.MISC, input, result, cr.experience(), cr.cookingTime()));
            }
            case "smithing" -> {
                Ingredient base = requiredIngredient(cr.input());
                Ingredient addition = requiredIngredient(cr.addition());
                if (base == null || addition == null) return null;
                boolean netherite = cr.addition().contains("minecraft:netherite_ingot");
                Ingredient template = netherite
                        ? parseIngredient("minecraft:netherite_upgrade_smithing_template") : Ingredient.EMPTY;
                if (netherite && template.isEmpty()) return null;
                return new net.minecraft.world.item.crafting.RecipeHolder<>(id, new net.minecraft.world.item.crafting.SmithingTransformRecipe(template, base, addition, result));
            }
            default -> {
                return null;
            }
        }
    }

    /** Recipe types BDRE does not compile (for example botanypots:crop) go through the vanilla recipe codec. */
    private static net.minecraft.world.item.crafting.RecipeHolder<?> vanillaRecipe(ResourceLocation id, String json) {
        try {
            var parsed = net.minecraft.world.item.crafting.Recipe.CODEC.parse(
                    com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString(json));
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
        for (com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe cr : recipes) {
            net.minecraft.world.item.crafting.RecipeHolder<?> holder = createRecipe(cr);
            if (holder != null) nativeRecipes.add(holder);
        }
        // 1.20.4 keeps the by-type index as a nested map in 'recipes' (no byType multimap until 1.20.5).
        var indexes = com.kingodogo.buildscape.recipe.framework.integration.RecipeManagerInjector
                .mergeIndexesGeneric(accessor.buildscape$getRecipes(), accessor.buildscape$getByName(), nativeRecipes,
                        holder -> holder.value().getType(), holder -> holder.id());
        accessor.buildscape$setRecipes(indexes.byType());
        accessor.buildscape$setByName(indexes.byName());
    }
}
