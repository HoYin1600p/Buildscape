package com.kingodogo.buildscape.block.entity;

import com.kingodogo.buildscape.block.GlassJarCountHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public final class CompoundTagData implements IBlockEntityData {
    private static final int MAX_NESTED_ITEM_DEPTH = 8;

    private final CompoundTag tag;
    private final HolderLookup.Provider registries;

    public CompoundTagData(CompoundTag tag, HolderLookup.Provider registries) { this.tag = tag; this.registries = registries; }

    @Override public void putString(String key, String value) { if (value != null) tag.putString(key, value); }
    @Override public void putInt(String key, int value) { tag.putInt(key, value); }
    @Override public void putLong(String key, long value) { tag.putLong(key, value); }
    @Override public void putFloat(String key, float value) { tag.putFloat(key, value); }
    @Override public void putDouble(String key, double value) { tag.putDouble(key, value); }
    @Override public void putIntArray(String key, int[] value) { tag.putIntArray(key, value); }
    @Override public void putBoolean(String key, boolean value) { tag.putBoolean(key, value); }
    @Override public void putUUID(String key, UUID value) { if (value != null) tag.putUUID(key, value); }
    @Override public void putStringList(String key, List<String> values) {
        ListTag list = new ListTag();
        if (values != null) for (String value : values) if (value != null) list.add(StringTag.valueOf(value));
        tag.put(key, list);
    }
    private CompoundTag saveStackCapped(ItemStack stack) {
        int count = stack.getCount();
        ItemStack toSave = count > Item.ABSOLUTE_MAX_STACK_SIZE
                ? stack.copyWithCount(Item.ABSOLUTE_MAX_STACK_SIZE) : stack;
        if (count > Item.ABSOLUTE_MAX_STACK_SIZE) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                    "Capped stack {} count from {} to {} when saving block entity data",
                    stack.getItem(), count, Item.ABSOLUTE_MAX_STACK_SIZE);
        }
        return (CompoundTag) toSave.save(registries);
    }
    @Override public void putItem(String key, ItemStack item) {
        if (item != null && !item.isEmpty()) {
            CompoundTag itemTag = saveStackCapped(item);
            itemTag.putInt("RealCount", Math.min(item.getCount(), Item.ABSOLUTE_MAX_STACK_SIZE));
            tag.put(key, itemTag);
        }
    }
    @Override public void putItemList(String key, List<ItemStack> items) {
        ListTag list = new ListTag();
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack != null && !stack.isEmpty()) {
                CompoundTag item = saveStackCapped(stack);
                item.putByte("Slot", (byte) slot);
                list.add(item);
            }
        }
        tag.put(key, list);
    }
    @Override public void putBlockState(String key, BlockState state) { if (state != null) tag.put(key, NbtUtils.writeBlockState(state)); }
    @Override public void putSubData(String key, IBlockEntityData data) {
        if (!(data instanceof CompoundTagData child)) throw new IllegalArgumentException("Expected 1.21 CompoundTagData child");
        tag.put(key, child.tag);
    }
    @Override public IBlockEntityData createChild() { return new CompoundTagData(new CompoundTag(), registries); }

    @Override public String getStringOr(String key, String fallback) { return tag.contains(key, Tag.TAG_STRING) ? tag.getString(key) : fallback; }
    @Override public int getIntOr(String key, int fallback) { return tag.contains(key, Tag.TAG_INT) ? tag.getInt(key) : fallback; }
    @Override public long getLongOr(String key, long fallback) { return tag.contains(key, Tag.TAG_LONG) ? tag.getLong(key) : fallback; }
    @Override public float getFloatOr(String key, float fallback) { return tag.contains(key, Tag.TAG_FLOAT) ? tag.getFloat(key) : fallback; }
    @Override public Optional<Double> getDouble(String key) { return tag.contains(key, Tag.TAG_DOUBLE) ? Optional.of(tag.getDouble(key)) : Optional.empty(); }
    @Override public Optional<int[]> getIntArray(String key) { return tag.contains(key, Tag.TAG_INT_ARRAY) ? Optional.of(tag.getIntArray(key)) : Optional.empty(); }
    @Override public Optional<Integer> getInt(String key) { return tag.contains(key, Tag.TAG_INT) ? Optional.of(tag.getInt(key)) : Optional.empty(); }
    @Override public Optional<Boolean> getBoolean(String key) { return tag.contains(key, Tag.TAG_BYTE) ? Optional.of(tag.getBoolean(key)) : Optional.empty(); }
    @Override public boolean getBooleanOr(String key, boolean fallback) { return tag.contains(key, Tag.TAG_BYTE) ? tag.getBoolean(key) : fallback; }
    @Override public UUID getUUIDOrNull(String key) { return tag.hasUUID(key) ? tag.getUUID(key) : null; }
    @Override public List<String> getStringListOrEmpty(String key) {
        List<String> values = new ArrayList<>();
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) values.add(list.getString(i));
        return values;
    }
    /**
     * Reads a stack saved by this mod. Stacks saved before 1.20.5 are {id, Count, tag}; block entity data is outside
     * vanilla's data fixer schema, so run them through the ITEM_STACK fixer first (data version 3465 = 1.18.2 when
     * the save does not record one) instead of letting the 1.20.5+ codec drop their count and tag.
     */
    private static final java.util.Set<String> WARNED_LOAD_CAPS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void warnLoadCapOnce(ItemStack stack, int count) {
        if (WARNED_LOAD_CAPS.size() < 64 && WARNED_LOAD_CAPS.add(stack.getItem() + ":" + count)) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                    "Capped legacy stack {} count from {} to {} when loading block entity data",
                    stack.getItem(), count, Item.ABSOLUTE_MAX_STACK_SIZE);
        }
    }

    public static ItemStack parseStoredItem(CompoundTag itemTag, HolderLookup.Provider registries) {
        return parseStoredItem(itemTag, registries, false);
    }

    private static ItemStack parseStoredItem(CompoundTag itemTag, HolderLookup.Provider registries,
            boolean callerRestoresRealCount) {
        if (!isLegacyStack(itemTag)) {
            return ItemStack.parseOptional(registries, upgradeNumericCustomModelData(itemTag).orElse(itemTag));
        }
        int count = GlassJarCountHelper.resolveUnboundedRealCount(legacyCount(itemTag), itemTag.getInt("RealCount"),
                null, (int) itemTag.getByte("Count"));
        if (count <= 0) return ItemStack.EMPTY;
        boolean willRestoreRealCount = callerRestoresRealCount
                && itemTag.contains("RealCount", Tag.TAG_INT)
                && itemTag.getInt("RealCount") == count;
        return upgradeLegacyItemStackTag(itemTag).map(upgraded -> {
            // The codec rejects larger counts outright; getItemOrEmpty restores RealCount.
            upgraded.putInt("count", Math.min(count, Item.ABSOLUTE_MAX_STACK_SIZE));
            ItemStack stack = ItemStack.parseOptional(registries, upgraded);
            if (!stack.isEmpty() && count > Item.ABSOLUTE_MAX_STACK_SIZE && !willRestoreRealCount) {
                warnLoadCapOnce(stack, count);
            }
            return stack;
        }).orElse(ItemStack.EMPTY);
    }

    private static boolean isLegacyStack(CompoundTag stack) {
        return stack.contains("Count", Tag.TAG_ANY_NUMERIC) && !stack.contains("count");
    }

    /** Byte counts are unsigned, so (byte) -128 means 128. */
    private static int legacyCount(CompoundTag stack) {
        net.minecraft.nbt.Tag count = stack.get("Count");
        if (count instanceof ByteTag byteCount) return byteCount.getAsByte() & 0xFF;
        return count instanceof NumericTag numericCount ? numericCount.getAsInt() : 0;
    }

    private static Optional<CompoundTag> upgradeLegacyItemStackTag(CompoundTag raw) {
        CompoundTag legacy = raw.copy();
        // The fixer's byte Count cannot hold every value, so the real one is written after the upgrade.
        legacy.putByte("Count", (byte) 1);
        Optional<CompoundTag> fixed = fixItemStackTag(legacy, 3465);
        fixed.ifPresent(upgraded -> upgraded.putInt("count", legacyCount(raw)));
        return fixed;
    }

    /**
     * 1.20.5-1.21.1 saved custom_model_data as an int; from data version 3955 vanilla expands it to floats, in nested
     * item components too. Empty when nothing needs upgrading.
     */
    private static Optional<CompoundTag> upgradeNumericCustomModelData(CompoundTag stack) {
        return hasNumericCustomModelData(stack, 0) ? fixItemStackTag(stack.copy(), 3955) : Optional.empty();
    }

    private static boolean hasNumericCustomModelData(CompoundTag stack, int depth) {
        CompoundTag components = stack.getCompound("components");
        if (components.contains("minecraft:custom_model_data", Tag.TAG_ANY_NUMERIC)) return true;
        if (depth >= MAX_NESTED_ITEM_DEPTH) return false;
        ListTag container = components.getList("minecraft:container", Tag.TAG_COMPOUND);
        for (int i = 0; i < container.size(); i++) {
            if (hasNumericCustomModelData(container.getCompound(i).getCompound("item"), depth + 1)) return true;
        }
        for (String key : new String[] {"minecraft:bundle_contents", "minecraft:charged_projectiles"}) {
            ListTag held = components.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < held.size(); i++) {
                if (hasNumericCustomModelData(held.getCompound(i), depth + 1)) return true;
            }
        }
        return false;
    }

    private static Optional<CompoundTag> fixItemStackTag(CompoundTag stack, int fromVersion) {
        var fixed = net.minecraft.util.datafix.DataFixers.getDataFixer().update(
                net.minecraft.util.datafix.fixes.References.ITEM_STACK,
                new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, stack),
                fromVersion, net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        return fixed.getValue() instanceof CompoundTag fixedTag ? Optional.of(fixedTag) : Optional.empty();
    }
    /** Mod traders are outside vanilla's entity fixer schema, so upgrade their pre-1.20.5 offer stacks here. */
    public static void upgradeLegacyOffers(CompoundTag entityTag) {
        if (!entityTag.contains("Offers", Tag.TAG_COMPOUND)) return;
        ListTag recipes = entityTag.getCompound("Offers").getList("Recipes", Tag.TAG_COMPOUND);
        for (int i = 0; i < recipes.size(); i++) {
            CompoundTag recipe = recipes.getCompound(i);
            for (String key : new String[] {"buy", "buyB", "sell"}) {
                if (!recipe.contains(key, Tag.TAG_COMPOUND)) continue;
                CompoundTag stack = recipe.getCompound(key);
                if (!isLegacyStack(stack)) {
                    upgradeNumericCustomModelData(stack).ifPresent(upgraded -> recipe.put(key, upgraded));
                    continue;
                }
                if (legacyCount(stack) <= 0 || "minecraft:air".equals(stack.getString("id"))) {
                    if (key.equals("buyB")) recipe.remove(key);
                    continue;
                }
                Optional<CompoundTag> upgraded = upgradeLegacyItemStackTag(stack);
                if (upgraded.isPresent()) recipe.put(key, upgraded.get());
                else if (key.equals("buyB")) recipe.remove(key);
            }
        }
    }
    @Override public ItemStack getItemOrEmpty(String key) {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) return ItemStack.EMPTY;
        CompoundTag itemTag = tag.getCompound(key);
        ItemStack stack = parseStoredItem(itemTag, registries, true);
        if (!stack.isEmpty() && itemTag.contains("RealCount", Tag.TAG_INT)) {
            // RealCount only extends the saved count; a count edited afterwards (data merge) makes it stale.
            stack.setCount(GlassJarCountHelper.resolveUnboundedRealCount(stack.getCount(), itemTag.getInt("RealCount"),
                    itemTag.contains("count") ? itemTag.getInt("count") : null,
                    itemTag.contains("Count", Tag.TAG_ANY_NUMERIC) ? (int) itemTag.getByte("Count") : null));
        }
        return stack;
    }
    @Override public List<ItemStack> getItemListOrEmpty(String key, int size) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < size; i++) items.add(ItemStack.EMPTY);
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag item = list.getCompound(i);
            int slot = item.getByte("Slot") & 255;
            if (slot < size) items.set(slot, parseStoredItem(item, registries, false));
        }
        return items;
    }
    @Override public BlockState getBlockStateOrAir(String key) { return tag.contains(key, Tag.TAG_COMPOUND) ? NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound(key)) : Blocks.AIR.defaultBlockState(); }
    @Override public Optional<IBlockEntityData> getSubData(String key) { return tag.contains(key, Tag.TAG_COMPOUND) ? Optional.of(new CompoundTagData(tag.getCompound(key), registries)) : Optional.empty(); }
    @Override public boolean contains(String key) { return tag.contains(key); }
}
