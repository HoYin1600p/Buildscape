package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.entity.IBlockEntityReadData;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public class ValueInputData implements IBlockEntityReadData {
    private final ValueInput input;

    public ValueInputData(ValueInput input) {
        this.input = input;
    }

    @Override public Optional<Double> getDouble(String key) { return input.read(key, com.mojang.serialization.Codec.DOUBLE); }
    @Override public Optional<int[]> getIntArray(String key) { return input.getIntArray(key); }
    @Override public Optional<Integer> getInt(String key) { return input.getInt(key); }
    @Override public Optional<Boolean> getBoolean(String key) { return input.read(key, com.mojang.serialization.Codec.BOOL); }

    @Override public ItemStack getSavedItemOrEmpty(String key) {
        return input.child(key).map(ValueInputData::readSavedItem).orElse(ItemStack.EMPTY);
    }

    @Override public List<ItemStack> getSavedItemListOrEmpty(String key, int size) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < size; i++) items.add(ItemStack.EMPTY);
        for (ValueInput child : input.childrenListOrEmpty(key)) {
            int slot = child.getByteOr("Slot", (byte) -1) & 255;
            if (slot < size) items.set(slot, readSavedItem(child));
        }
        return items;
    }

    private static final int PRE_COMPONENT_ITEM_VERSION = 3465;
    private static final int PRE_26_2_ITEM_VERSION = 4189;
    private static final int MAX_NESTED_STACK_DEPTH = 8;
    private static final java.util.Set<String> TEXT_COMPONENT_KEYS = java.util.Set.of(
            "text", "translate", "extra", "keybind", "score", "selector", "nbt",
            "color", "bold", "italic", "underlined", "strikethrough", "obfuscated",
            "font", "hoverEvent", "hover_event", "clickEvent", "click_event", "insertion");

    private static final com.mojang.serialization.MapCodec<net.minecraft.nbt.CompoundTag> RAW_TAG_CODEC =
            new com.mojang.serialization.MapCodec<>() {
                @Override
                public <T> java.util.stream.Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
                    return java.util.stream.Stream.empty();
                }
                @Override
                public <T> com.mojang.serialization.DataResult<net.minecraft.nbt.CompoundTag> decode(
                        com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> map) {
                    return net.minecraft.nbt.CompoundTag.CODEC.parse(ops, ops.createMap(map.entries()));
                }
                @Override
                public <T> com.mojang.serialization.RecordBuilder<T> encode(
                        net.minecraft.nbt.CompoundTag value, com.mojang.serialization.DynamicOps<T> ops,
                        com.mojang.serialization.RecordBuilder<T> prefix) {
                    return prefix;
                }
            };

    public static boolean isLegacyStack(ValueInput input) {
        return detectLegacyStackVersion(input) > 0;
    }

    private static int currentDataVersion() {
        return net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version();
    }

    private static int detectLegacyStackVersion(ValueInput input) {
        int dv = input.getIntOr("DataVersion", 0);
        if (dv > 0 && dv >= currentDataVersion()) {
            return 0;
        }
        if (input.getInt("Count").isPresent()) {
            return PRE_COMPONENT_ITEM_VERSION;
        }
        if ("minecraft:chain".equals(input.getStringOr("id", ""))) {
            return PRE_26_2_ITEM_VERSION;
        }
        var components = input.child("components");
        if (components.isPresent()) {
            net.minecraft.nbt.CompoundTag tag = components.get().read(RAW_TAG_CODEC).orElse(null);
            if (tag != null) {
                return detectLegacyComponentsVersion(tag, 0);
            }
        }
        return 0;
    }

    static int detectLegacyStackVersion(net.minecraft.nbt.CompoundTag raw) {
        return detectLegacyStackVersion(raw, 0);
    }

    private static int detectLegacyStackVersion(net.minecraft.nbt.CompoundTag raw, int depth) {
        if (raw == null || raw.isEmpty() || depth > MAX_NESTED_STACK_DEPTH) {
            return 0;
        }
        int dv = raw.getIntOr("DataVersion", 0);
        if (dv > 0 && dv >= currentDataVersion()) {
            return 0;
        }
        if (raw.contains("Count")) {
            return PRE_COMPONENT_ITEM_VERSION;
        }
        if ("minecraft:chain".equals(raw.getStringOr("id", ""))) {
            return PRE_26_2_ITEM_VERSION;
        }
        var components = raw.getCompound("components");
        if (components.isPresent()) {
            return detectLegacyComponentsVersion(components.get(), depth);
        }
        return 0;
    }

    private static int detectLegacyComponentsVersion(net.minecraft.nbt.CompoundTag c, int depth) {
        if (c == null || c.isEmpty() || depth > MAX_NESTED_STACK_DEPTH) {
            return 0;
        }
        if (c.getCompound("minecraft:enchantments").map(e -> e.contains("levels")).orElse(false)
                || c.getCompound("minecraft:stored_enchantments").map(e -> e.contains("levels")).orElse(false)
                || c.getCompound("minecraft:dyed_color").isPresent()
                || c.getCompound("minecraft:attribute_modifiers").isPresent()
                || (c.get("minecraft:custom_name") instanceof net.minecraft.nbt.StringTag s1 && looksLikeJsonTextComponent(s1.value()))
                || (c.get("minecraft:item_name") instanceof net.minecraft.nbt.StringTag s2 && looksLikeJsonTextComponent(s2.value()))
                || hasLegacyLore(c)
                || hasLegacyWrittenBookContent(c)) {
            return PRE_26_2_ITEM_VERSION;
        }
        if (depth < MAX_NESTED_STACK_DEPTH && (hasLegacyContainerItems(c, depth + 1)
                || hasLegacyStackList(c, "minecraft:bundle_contents", depth + 1)
                || hasLegacyStackList(c, "minecraft:charged_projectiles", depth + 1))) {
            return PRE_26_2_ITEM_VERSION;
        }
        return 0;
    }

    private static boolean hasLegacyLore(net.minecraft.nbt.CompoundTag c) {
        if (!(c.get("minecraft:lore") instanceof net.minecraft.nbt.ListTag lore)) {
            return false;
        }
        for (net.minecraft.nbt.Tag entry : lore) {
            if (entry instanceof net.minecraft.nbt.StringTag s && looksLikeJsonTextComponent(s.value())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasLegacyWrittenBookContent(net.minecraft.nbt.CompoundTag c) {
        var book = c.getCompound("minecraft:written_book_content");
        if (book.isEmpty()) {
            return false;
        }
        if (!(book.get().get("pages") instanceof net.minecraft.nbt.ListTag pages)) {
            return false;
        }
        for (net.minecraft.nbt.Tag page : pages) {
            if (page instanceof net.minecraft.nbt.StringTag s && looksLikeJsonTextComponent(s.value())) {
                return true;
            }
            if (page instanceof net.minecraft.nbt.CompoundTag p) {
                if ((p.get("raw") instanceof net.minecraft.nbt.StringTag r && looksLikeJsonTextComponent(r.value()))
                        || (p.get("filtered") instanceof net.minecraft.nbt.StringTag f && looksLikeJsonTextComponent(f.value()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasLegacyContainerItems(net.minecraft.nbt.CompoundTag c, int nextDepth) {
        if (!(c.get("minecraft:container") instanceof net.minecraft.nbt.ListTag entries)) {
            return false;
        }
        for (net.minecraft.nbt.Tag entry : entries) {
            if (entry instanceof net.minecraft.nbt.CompoundTag slotEntry) {
                var item = slotEntry.getCompound("item");
                if (item.isPresent() && detectLegacyStackVersion(item.get(), nextDepth) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasLegacyStackList(net.minecraft.nbt.CompoundTag c, String key, int nextDepth) {
        if (!(c.get(key) instanceof net.minecraft.nbt.ListTag entries)) {
            return false;
        }
        for (net.minecraft.nbt.Tag entry : entries) {
            if (entry instanceof net.minecraft.nbt.CompoundTag item
                    && detectLegacyStackVersion(item, nextDepth) > 0) {
                return true;
            }
        }
        return false;
    }

    static net.minecraft.nbt.CompoundTag upgradeStackTag(net.minecraft.nbt.CompoundTag raw, int currentVersion) {
        int fromVersion = detectLegacyStackVersion(raw);
        if (fromVersion <= 0 || fromVersion >= currentVersion) {
            return raw;
        }
        var fixed = net.minecraft.util.datafix.DataFixers.getDataFixer().update(
                net.minecraft.util.datafix.fixes.References.ITEM_STACK,
                new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, raw.copy()),
                fromVersion, currentVersion);
        return fixed.getValue() instanceof net.minecraft.nbt.CompoundTag upgraded ? upgraded : raw;
    }

    static boolean looksLikeJsonTextComponent(String value) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.length() < 4 || trimmed.charAt(0) != '{' || trimmed.charAt(trimmed.length() - 1) != '}') {
            return false;
        }
        try {
            var parsed = com.google.gson.JsonParser.parseString(trimmed);
            if (!parsed.isJsonObject()) {
                return false;
            }
            var obj = parsed.getAsJsonObject();
            if (obj.isEmpty()) {
                return false;
            }
            for (String key : TEXT_COMPONENT_KEYS) {
                if (obj.has(key)) {
                    return true;
                }
            }
            return false;
        } catch (com.google.gson.JsonSyntaxException e) {
            return false;
        }
    }

    public static ItemStack readSavedItem(ValueInput input) {
        int fromVersion = detectLegacyStackVersion(input);
        if (fromVersion <= 0) {
            return input.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
        }
        net.minecraft.nbt.CompoundTag raw;
        if (fromVersion == PRE_COMPONENT_ITEM_VERSION) {
            // Custom block entity IDs are not in vanilla's schema: update legacy stacks explicitly.
            raw = new net.minecraft.nbt.CompoundTag();
            raw.putString("id", input.getStringOr("id", "minecraft:air"));
            raw.putByte("Count", input.getByteOr("Count", (byte) 0));
            input.read("tag", net.minecraft.nbt.CompoundTag.CODEC).ifPresent(tag -> raw.put("tag", tag));
        } else {
            raw = input.read(RAW_TAG_CODEC).orElse(null);
            if (raw == null) {
                return input.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
            }
        }
        net.minecraft.nbt.CompoundTag upgraded = upgradeStackTag(raw, currentDataVersion());
        ItemStack result = ItemStack.CODEC.parse(input.lookup().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),
                upgraded).result().orElse(ItemStack.EMPTY);
        if (result.isEmpty()) {
            return input.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
        }
        return result;
    }

    @Override
    public String getStringOr(String key, String defaultValue) {
        return input.getStringOr(key, defaultValue);
    }

    @Override
    public int getIntOr(String key, int defaultValue) {
        return input.getIntOr(key, defaultValue);
    }

    @Override
    public long getLongOr(String key, long defaultValue) {
        return input.getLongOr(key, defaultValue);
    }

    @Override
    public float getFloatOr(String key, float defaultValue) {
        return input.getFloatOr(key, defaultValue);
    }

    @Override
    public boolean getBooleanOr(String key, boolean defaultValue) {
        return input.getBooleanOr(key, defaultValue);
    }

    @Override
    public UUID getUUIDOrNull(String key) {
        return input.read(key, UUIDUtil.CODEC).orElse(null);
    }

    @Override
    public List<String> getStringListOrEmpty(String key) {
        return input.list(key, com.mojang.serialization.Codec.STRING)
                .map(list -> {
                    List<String> result = new ArrayList<>();
                    list.forEach(result::add);
                    return result;
                }).orElseGet(ArrayList::new);
    }

    @Override
    public ItemStack getItemOrEmpty(String key) {
        return readItemChild(input, key);
    }

    /** Reads a stack stored under {@code key}, upgrading legacy pre-1.20.5 and pre-26.2 stacks through the item data fixer. */
    private static ItemStack readItemChild(ValueInput parent, String key) {
        var child = parent.child(key);
        if (child.isPresent() && isLegacyStack(child.get())) {
            return readSavedItem(child.get());
        }
        return parent.read(key, ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public List<ItemStack> getItemListOrEmpty(String key, int size) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < size; i++) items.add(ItemStack.EMPTY);
        input.childrenList(key).ifPresent(list -> list.forEach(child -> {
            int slot = child.getIntOr("Slot", -1);
            if (slot < 0 || slot >= size) return;
            // 26.x saves {Slot, Item:{...}}; 1.18-1.21.4 saved the stack flat as {Slot, id, count/Count, ...}.
            // Read the old flat entry through the legacy-aware path so upgraded shelves keep their items.
            ItemStack stack = child.child("Item").isPresent()
                    ? readItemChild(child, "Item")
                    : readSavedItem(child);
            items.set(slot, stack);
        }));
        return items;
    }

    @Override
    public BlockState getBlockStateOrAir(String key) {
        if (input.child(key).flatMap(child -> child.getString("Name")).isPresent()) {
            net.minecraft.nbt.CompoundTag state = input.read(key, net.minecraft.nbt.CompoundTag.CODEC)
                    .orElseGet(net.minecraft.nbt.CompoundTag::new).copy();
            state.putString("id", state.getStringOr("Name", "minecraft:air"));
            state.remove("Name");
            if (state.get("Properties") != null) {
                state.put("properties", state.get("Properties"));
            }
            state.remove("Properties");
            return BlockState.FULL_CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, state)
                    .result().orElse(Blocks.AIR.defaultBlockState());
        }
        return input.read(key, BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
    }

    @Override
    public Optional<IBlockEntityReadData> getSubData(String key) {
        return input.child(key).map(ValueInputData::new);
    }

    @Override
    public boolean contains(String key) {
        return input.child(key).isPresent()
                || input.getString(key).isPresent()
                || input.getInt(key).isPresent()
                || input.getLong(key).isPresent()
                || input.read(key, com.mojang.serialization.Codec.FLOAT).isPresent()
                || input.read(key, com.mojang.serialization.Codec.BOOL).isPresent()
                || input.read(key, UUIDUtil.CODEC).isPresent()
                || input.read(key, ItemStack.CODEC).isPresent()
                || input.read(key, BlockState.CODEC).isPresent()
                || input.list(key, com.mojang.serialization.Codec.STRING).isPresent();
    }
}
