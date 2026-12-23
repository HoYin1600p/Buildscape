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
    private final int rootDataVersion;

    public ValueInputData(ValueInput input) {
        this(input, 0);
    }

    public ValueInputData(ValueInput input, int fallbackDataVersion) {
        this.input = input;
        int dv = input.getIntOr("DataVersion", 0);
        this.rootDataVersion = dv > 0 ? dv : fallbackDataVersion;
    }

    @Override public Optional<Double> getDouble(String key) { return input.read(key, com.mojang.serialization.Codec.DOUBLE); }
    @Override public Optional<int[]> getIntArray(String key) { return input.getIntArray(key); }
    @Override public Optional<Integer> getInt(String key) { return input.getInt(key); }
    @Override public Optional<Boolean> getBoolean(String key) { return input.read(key, com.mojang.serialization.Codec.BOOL); }

    @Override public ItemStack getSavedItemOrEmpty(String key) {
        return input.child(key).map(child -> readSavedItem(child, rootDataVersion)).orElse(ItemStack.EMPTY);
    }

    @Override public List<ItemStack> getSavedItemListOrEmpty(String key, int size) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < size; i++) items.add(ItemStack.EMPTY);
        for (ValueInput child : input.childrenListOrEmpty(key)) {
            int slot = child.getByteOr("Slot", (byte) -1) & 255;
            if (slot < size) items.set(slot, readSavedItem(child, rootDataVersion));
        }
        return items;
    }

    private static final int PRE_COMPONENT_ITEM_VERSION = 3465;
    private static final int FIRST_COMPONENT_ITEM_VERSION = 3837;
    private static final int PRE_ATTRIBUTE_PREFIX_AND_CMD_VERSION = 3955;
    public static final int PRE_26_2_ITEM_VERSION = 4189;
    private static final int PRE_POT_DECORATIONS_UNFLATTEN_VERSION = 4903;
    private static final int PRE_MAP_COLOR_REMOVAL_VERSION = 5007;
    private static final int MAX_NESTED_STACK_DEPTH = 8;
    private static final String[] LEGACY_ATTRIBUTE_PREFIXES = {"generic.", "horse.", "player.", "zombie."};
    private static final String[] NESTED_STACK_COMPONENT_KEYS = {
            "minecraft:container", "minecraft:bundle_contents", "minecraft:charged_projectiles"};
    private static final String[] TOOLTIP_DISPLAY_COMPOUND_KEYS = {
            "minecraft:trim", "minecraft:unbreakable", "minecraft:dyed_color",
            "minecraft:attribute_modifiers", "minecraft:enchantments",
            "minecraft:stored_enchantments", "minecraft:jukebox_playable",
            "minecraft:can_break", "minecraft:can_place_on"};
    private static final java.util.Set<String> TEXT_COMPONENT_KEYS = java.util.Set.of(
            "text", "translate", "fallback", "with", "extra", "keybind", "score", "selector", "nbt",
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
        return isLegacyStack(input, 0);
    }

    public static boolean isLegacyStack(ValueInput input, int parentDataVersion) {
        return detectLegacyStackVersion(input, parentDataVersion) > 0;
    }

    private static int currentDataVersion() {
        return net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version();
    }

    private static int resolveEffectiveDataVersion(int tagDv, int parentDataVersion) {
        return tagDv > 0 ? tagDv : parentDataVersion;
    }

    private static int detectLegacyStackVersion(ValueInput input, int parentDataVersion) {
        int tagDv = input.getIntOr("DataVersion", 0);
        int effectiveDv = resolveEffectiveDataVersion(tagDv, parentDataVersion);
        if (input.getInt("Count").isPresent()) {
            return (effectiveDv > 0 && effectiveDv < FIRST_COMPONENT_ITEM_VERSION)
                    ? effectiveDv : PRE_COMPONENT_ITEM_VERSION;
        }
        if ("minecraft:chain".equals(input.getStringOr("id", ""))
                && (effectiveDv <= 0 || effectiveDv < currentDataVersion())) {
            return effectiveDv > 0 ? effectiveDv : PRE_26_2_ITEM_VERSION;
        }
        var components = input.child("components");
        if (components.isPresent()) {
            net.minecraft.nbt.CompoundTag tag = components.get().read(RAW_TAG_CODEC).orElse(null);
            if (tag != null) {
                return detectLegacyComponentsVersion(tag, effectiveDv, 0, true, tagDv > 0);
            }
        }
        return 0;
    }

    static int detectLegacyStackVersion(net.minecraft.nbt.CompoundTag raw) {
        return detectLegacyStackVersion(raw, 0, 0);
    }

    static int detectLegacyStackVersion(net.minecraft.nbt.CompoundTag raw, int parentDataVersion) {
        return detectLegacyStackVersion(raw, parentDataVersion, 0);
    }

    private static int detectOwnLegacyStackVersion(net.minecraft.nbt.CompoundTag raw, int parentDataVersion) {
        if (raw == null || raw.isEmpty()) {
            return 0;
        }
        int tagDv = raw.getIntOr("DataVersion", 0);
        int effectiveDv = resolveEffectiveDataVersion(tagDv, parentDataVersion);
        if (raw.contains("Count")) {
            return (effectiveDv > 0 && effectiveDv < FIRST_COMPONENT_ITEM_VERSION)
                    ? effectiveDv : PRE_COMPONENT_ITEM_VERSION;
        }
        if ("minecraft:chain".equals(raw.getStringOr("id", ""))
                && (effectiveDv <= 0 || effectiveDv < currentDataVersion())) {
            return effectiveDv > 0 ? effectiveDv : PRE_26_2_ITEM_VERSION;
        }
        var components = raw.getCompound("components");
        if (components.isPresent()) {
            return detectLegacyComponentsVersion(components.get(), effectiveDv, 0, false, tagDv > 0);
        }
        return 0;
    }

    private static int detectLegacyStackVersion(net.minecraft.nbt.CompoundTag raw, int parentDataVersion, int depth) {
        if (raw == null || raw.isEmpty() || depth > MAX_NESTED_STACK_DEPTH) {
            return 0;
        }
        int tagDv = raw.getIntOr("DataVersion", 0);
        int effectiveDv = resolveEffectiveDataVersion(tagDv, parentDataVersion);
        if (raw.contains("Count")) {
            return (effectiveDv > 0 && effectiveDv < FIRST_COMPONENT_ITEM_VERSION)
                    ? effectiveDv : PRE_COMPONENT_ITEM_VERSION;
        }
        if ("minecraft:chain".equals(raw.getStringOr("id", ""))
                && (effectiveDv <= 0 || effectiveDv < currentDataVersion())) {
            return effectiveDv > 0 ? effectiveDv : PRE_26_2_ITEM_VERSION;
        }
        var components = raw.getCompound("components");
        if (components.isPresent()) {
            return detectLegacyComponentsVersion(components.get(), effectiveDv, depth, true, tagDv > 0);
        }
        return 0;
    }

    private static boolean hasModernComponentMarker(net.minecraft.nbt.CompoundTag stack) {
        var componentsOpt = stack.getCompound("components");
        if (componentsOpt.isEmpty()) {
            return false;
        }
        return hasModernComponentsMarker(componentsOpt.get());
    }

    private static boolean hasModernComponentsMarker(net.minecraft.nbt.CompoundTag components) {
        if (components.contains("minecraft:tooltip_display")
                || components.contains("minecraft:damage_resistant")
                || components.get("minecraft:custom_model_data") instanceof net.minecraft.nbt.CompoundTag
                || components.get("minecraft:custom_name") instanceof net.minecraft.nbt.CompoundTag
                || components.get("minecraft:item_name") instanceof net.minecraft.nbt.CompoundTag) {
            return true;
        }
        if (components.get("minecraft:lore") instanceof net.minecraft.nbt.ListTag lore
                && !lore.isEmpty() && lore.get(0) instanceof net.minecraft.nbt.CompoundTag) {
            return true;
        }
        return (components.get("minecraft:can_break") instanceof net.minecraft.nbt.CompoundTag cb
                && cb.get("predicates") instanceof net.minecraft.nbt.CompoundTag)
                || (components.get("minecraft:can_place_on") instanceof net.minecraft.nbt.CompoundTag cp
                && cp.get("predicates") instanceof net.minecraft.nbt.CompoundTag);
    }

    private static int detectLegacyComponentsVersion(net.minecraft.nbt.CompoundTag c, int effectiveDv,
            int depth, boolean checkNested, boolean hasExplicitDv) {
        if (c == null || c.isEmpty() || depth > MAX_NESTED_STACK_DEPTH) {
            return 0;
        }
        int current = currentDataVersion();
        int detected = 0;
        int preCmdAttrVersion = (effectiveDv > 0 && effectiveDv < PRE_ATTRIBUTE_PREFIX_AND_CMD_VERSION)
                ? effectiveDv : PRE_ATTRIBUTE_PREFIX_AND_CMD_VERSION;
        if (c.get("minecraft:custom_model_data") instanceof net.minecraft.nbt.NumericTag
                || c.contains("minecraft:fire_resistant")) {
            detected = minLegacyVersion(detected, preCmdAttrVersion);
        }
        int attrLegacyVersion = detectLegacyAttributeModifiersVersion(c.get("minecraft:attribute_modifiers"), effectiveDv);
        if (attrLegacyVersion > 0) {
            detected = minLegacyVersion(detected, attrLegacyVersion);
        }
        int structuralVersion = (effectiveDv > 0 && effectiveDv < current)
                ? Math.min(effectiveDv, PRE_26_2_ITEM_VERSION) : PRE_26_2_ITEM_VERSION;
        if (c.getCompound("minecraft:enchantments").map(e -> e.contains("levels")).orElse(false)
                || c.getCompound("minecraft:stored_enchantments").map(e -> e.contains("levels")).orElse(false)
                || c.getCompound("minecraft:dyed_color").isPresent()
                || c.getCompound("minecraft:attribute_modifiers").isPresent()
                || hasLegacyTooltipDisplayComponent(c)) {
            detected = minLegacyVersion(detected, structuralVersion);
        }
        if (c.get("minecraft:pot_decorations") instanceof net.minecraft.nbt.ListTag) {
            int prePotVersion = (effectiveDv > 0 && effectiveDv < PRE_POT_DECORATIONS_UNFLATTEN_VERSION)
                    ? effectiveDv : PRE_POT_DECORATIONS_UNFLATTEN_VERSION;
            detected = minLegacyVersion(detected, prePotVersion);
        }
        if (c.contains("minecraft:map_color")) {
            int preMapColorVersion = (effectiveDv > 0 && effectiveDv < PRE_MAP_COLOR_REMOVAL_VERSION)
                    ? effectiveDv : PRE_MAP_COLOR_REMOVAL_VERSION;
            detected = minLegacyVersion(detected, preMapColorVersion);
        }
        boolean allowTextShape = (effectiveDv <= 0 || (effectiveDv < current && effectiveDv <= PRE_26_2_ITEM_VERSION))
                && (hasExplicitDv || !hasModernComponentsMarker(c));
        boolean knownLegacyVersion = effectiveDv > 0 && allowTextShape;
        if (allowTextShape) {
            if ((c.get("minecraft:custom_name") instanceof net.minecraft.nbt.StringTag s1
                        && isLegacyJsonTextComponent(s1.value(), knownLegacyVersion))
                    || (c.get("minecraft:item_name") instanceof net.minecraft.nbt.StringTag s2
                        && isLegacyJsonTextComponent(s2.value(), knownLegacyVersion))
                    || hasLegacyLore(c, knownLegacyVersion)
                    || hasLegacyWrittenBookContent(c, knownLegacyVersion)) {
                detected = minLegacyVersion(detected, knownLegacyVersion ? effectiveDv : PRE_26_2_ITEM_VERSION);
            }
        }
        if (detected > 0) {
            return detected;
        }
        if (checkNested && depth < MAX_NESTED_STACK_DEPTH
                && (hasLegacyContainerItems(c, effectiveDv, depth + 1)
                || hasLegacyStackList(c, "minecraft:bundle_contents", effectiveDv, depth + 1)
                || hasLegacyStackList(c, "minecraft:charged_projectiles", effectiveDv, depth + 1))) {
            return PRE_26_2_ITEM_VERSION;
        }
        return 0;
    }

    private static boolean hasLegacyTooltipDisplayComponent(net.minecraft.nbt.CompoundTag c) {
        if (c.contains("minecraft:hide_tooltip") || c.contains("minecraft:hide_additional_tooltip")) {
            return true;
        }
        if (c.getCompound("minecraft:can_break").map(p -> p.get("predicates") instanceof net.minecraft.nbt.ListTag).orElse(false)
                || c.getCompound("minecraft:can_place_on").map(p -> p.get("predicates") instanceof net.minecraft.nbt.ListTag).orElse(false)
                || c.getCompound("minecraft:jukebox_playable").map(j -> j.contains("song")).orElse(false)) {
            return true;
        }
        for (String key : TOOLTIP_DISPLAY_COMPOUND_KEYS) {
            if (c.getCompound(key).map(tag -> tag.contains("show_in_tooltip")).orElse(false)) {
                return true;
            }
        }
        return false;
    }

    private static int minLegacyVersion(int current, int candidate) {
        if (candidate <= 0) {
            return current;
        }
        return current <= 0 ? candidate : Math.min(current, candidate);
    }

    private static int detectLegacyAttributeModifiersVersion(net.minecraft.nbt.Tag attrTag, int effectiveDv) {
        net.minecraft.nbt.ListTag modifiers = null;
        if (attrTag instanceof net.minecraft.nbt.CompoundTag compound
                && compound.get("modifiers") instanceof net.minecraft.nbt.ListTag list) {
            modifiers = list;
        } else if (attrTag instanceof net.minecraft.nbt.ListTag list) {
            modifiers = list;
        }
        if (modifiers == null) {
            return 0;
        }
        int detected = 0;
        int preUuidFixVersion = (effectiveDv > 0 && effectiveDv < FIRST_COMPONENT_ITEM_VERSION)
                ? effectiveDv : FIRST_COMPONENT_ITEM_VERSION;
        int prePrefixFixVersion = (effectiveDv > 0 && effectiveDv < PRE_ATTRIBUTE_PREFIX_AND_CMD_VERSION)
                ? effectiveDv : PRE_ATTRIBUTE_PREFIX_AND_CMD_VERSION;
        for (net.minecraft.nbt.Tag entry : modifiers) {
            if (!(entry instanceof net.minecraft.nbt.CompoundTag modifier)) {
                continue;
            }
            if (modifier.contains("uuid") || !modifier.contains("id")) {
                detected = minLegacyVersion(detected, preUuidFixVersion);
            }
            if (hasLegacyAttributePrefix(modifier.getStringOr("type", ""))) {
                detected = minLegacyVersion(detected, prePrefixFixVersion);
            }
        }
        return detected;
    }

    private static boolean hasLegacyAttributePrefix(String rawType) {
        String type = rawType.startsWith("minecraft:") ? rawType.substring("minecraft:".length()) : rawType;
        for (String prefix : LEGACY_ATTRIBUTE_PREFIXES) {
            if (type.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasLegacyLore(net.minecraft.nbt.CompoundTag c, boolean knownLegacyVersion) {
        if (!(c.get("minecraft:lore") instanceof net.minecraft.nbt.ListTag lore)) {
            return false;
        }
        for (net.minecraft.nbt.Tag entry : lore) {
            if (entry instanceof net.minecraft.nbt.StringTag s
                    && isLegacyJsonTextComponent(s.value(), knownLegacyVersion)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasLegacyWrittenBookContent(net.minecraft.nbt.CompoundTag c, boolean knownLegacyVersion) {
        var book = c.getCompound("minecraft:written_book_content");
        if (book.isEmpty()) {
            return false;
        }
        if (!(book.get().get("pages") instanceof net.minecraft.nbt.ListTag pages)) {
            return false;
        }
        for (net.minecraft.nbt.Tag page : pages) {
            if (page instanceof net.minecraft.nbt.StringTag s
                    && isLegacyJsonTextComponent(s.value(), knownLegacyVersion)) {
                return true;
            }
            if (page instanceof net.minecraft.nbt.CompoundTag p) {
                if ((p.get("raw") instanceof net.minecraft.nbt.StringTag r
                            && isLegacyJsonTextComponent(r.value(), knownLegacyVersion))
                        || (p.get("filtered") instanceof net.minecraft.nbt.StringTag f
                            && isLegacyJsonTextComponent(f.value(), knownLegacyVersion))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasLegacyContainerItems(net.minecraft.nbt.CompoundTag c, int parentDataVersion, int nextDepth) {
        if (!(c.get("minecraft:container") instanceof net.minecraft.nbt.ListTag entries)) {
            return false;
        }
        for (net.minecraft.nbt.Tag entry : entries) {
            if (entry instanceof net.minecraft.nbt.CompoundTag slotEntry) {
                var item = slotEntry.getCompound("item");
                if (item.isPresent() && detectLegacyStackVersion(item.get(), parentDataVersion, nextDepth) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasLegacyStackList(net.minecraft.nbt.CompoundTag c, String key,
            int parentDataVersion, int nextDepth) {
        if (!(c.get(key) instanceof net.minecraft.nbt.ListTag entries)) {
            return false;
        }
        for (net.minecraft.nbt.Tag entry : entries) {
            if (entry instanceof net.minecraft.nbt.CompoundTag item
                    && detectLegacyStackVersion(item, parentDataVersion, nextDepth) > 0) {
                return true;
            }
        }
        return false;
    }

    static net.minecraft.nbt.CompoundTag upgradeStackTag(net.minecraft.nbt.CompoundTag raw, int currentVersion) {
        return upgradeStackTag(raw, currentVersion, 0, 0, 0);
    }

    static net.minecraft.nbt.CompoundTag upgradeStackTag(net.minecraft.nbt.CompoundTag raw,
            int currentVersion, int parentDataVersion) {
        return upgradeStackTag(raw, currentVersion, parentDataVersion, 0, 0);
    }

    private static net.minecraft.nbt.CompoundTag upgradeStackTag(net.minecraft.nbt.CompoundTag raw,
            int currentVersion, int parentDataVersion, int parentUpgradeVersion, int depth) {
        if (raw == null || raw.isEmpty() || depth > MAX_NESTED_STACK_DEPTH) {
            return raw;
        }
        net.minecraft.nbt.CompoundTag working = raw.copy();
        int tagDv = working.getIntOr("DataVersion", 0);
        int effectiveDv = resolveEffectiveDataVersion(tagDv, parentDataVersion);
        int ownFromVersion = detectOwnLegacyStackVersion(working, effectiveDv);
        int floorVersion = (tagDv > 0 || hasModernComponentMarker(working)) ? 0 : parentUpgradeVersion;
        int fromVersion = minLegacyVersion(ownFromVersion, floorVersion);
        if (fromVersion > 0 && fromVersion < currentVersion) {
            java.util.Map<String, net.minecraft.nbt.ListTag> detachedNested = java.util.Map.of();
            if (!working.contains("Count") && depth < MAX_NESTED_STACK_DEPTH) {
                var componentsOpt = working.getCompound("components");
                if (componentsOpt.isPresent()) {
                    detachedNested = detachNestedStackLists(componentsOpt.get());
                }
            }
            var fixed = net.minecraft.util.datafix.DataFixers.getDataFixer().update(
                    net.minecraft.util.datafix.fixes.References.ITEM_STACK,
                    new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, working),
                    fromVersion, currentVersion);
            net.minecraft.nbt.CompoundTag upgraded =
                    fixed.getValue() instanceof net.minecraft.nbt.CompoundTag tag ? tag : working;
            if (!detachedNested.isEmpty()) {
                net.minecraft.nbt.CompoundTag upgradedComponents = upgraded.getCompound("components")
                        .orElseGet(() -> {
                            net.minecraft.nbt.CompoundTag created = new net.minecraft.nbt.CompoundTag();
                            upgraded.put("components", created);
                            return created;
                        });
                for (var entry : detachedNested.entrySet()) {
                    String key = entry.getKey();
                    net.minecraft.nbt.ListTag list = entry.getValue();
                    if ("minecraft:container".equals(key)) {
                        upgradeNestedContainerItems(list, currentVersion, effectiveDv, fromVersion, depth + 1);
                    } else {
                        upgradeNestedStackList(list, currentVersion, effectiveDv, fromVersion, depth + 1);
                    }
                    upgradedComponents.put(key, list);
                }
            }
            return upgraded;
        }
        boolean nestedChanged = false;
        if (!working.contains("Count") && depth < MAX_NESTED_STACK_DEPTH) {
            var componentsOpt = working.getCompound("components");
            if (componentsOpt.isPresent()) {
                nestedChanged = upgradeNestedStacks(componentsOpt.get(), currentVersion, effectiveDv, 0, depth + 1);
            }
        }
        return nestedChanged ? working : raw;
    }

    private static java.util.Map<String, net.minecraft.nbt.ListTag> detachNestedStackLists(
            net.minecraft.nbt.CompoundTag components) {
        java.util.Map<String, net.minecraft.nbt.ListTag> detached = null;
        for (String key : NESTED_STACK_COMPONENT_KEYS) {
            if (components.get(key) instanceof net.minecraft.nbt.ListTag list) {
                if (detached == null) {
                    detached = new java.util.LinkedHashMap<>();
                }
                detached.put(key, list);
                components.remove(key);
            }
        }
        return detached == null ? java.util.Map.of() : detached;
    }

    private static boolean upgradeNestedStacks(net.minecraft.nbt.CompoundTag components,
            int currentVersion, int parentDataVersion, int parentUpgradeVersion, int nextDepth) {
        boolean changed = false;
        if (components.get("minecraft:container") instanceof net.minecraft.nbt.ListTag entries) {
            changed |= upgradeNestedContainerItems(entries, currentVersion, parentDataVersion, parentUpgradeVersion, nextDepth);
        }
        if (components.get("minecraft:bundle_contents") instanceof net.minecraft.nbt.ListTag entries) {
            changed |= upgradeNestedStackList(entries, currentVersion, parentDataVersion, parentUpgradeVersion, nextDepth);
        }
        if (components.get("minecraft:charged_projectiles") instanceof net.minecraft.nbt.ListTag entries) {
            changed |= upgradeNestedStackList(entries, currentVersion, parentDataVersion, parentUpgradeVersion, nextDepth);
        }
        return changed;
    }

    private static boolean upgradeNestedContainerItems(net.minecraft.nbt.ListTag entries,
            int currentVersion, int parentDataVersion, int parentUpgradeVersion, int nextDepth) {
        boolean changed = false;
        for (net.minecraft.nbt.Tag entry : entries) {
            if (entry instanceof net.minecraft.nbt.CompoundTag slotEntry) {
                var itemOpt = slotEntry.getCompound("item");
                if (itemOpt.isPresent()) {
                    net.minecraft.nbt.CompoundTag original = itemOpt.get();
                    net.minecraft.nbt.CompoundTag upgraded = upgradeStackTag(
                            original, currentVersion, parentDataVersion, parentUpgradeVersion, nextDepth);
                    if (upgraded != original) {
                        slotEntry.put("item", upgraded);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    private static boolean upgradeNestedStackList(net.minecraft.nbt.ListTag entries,
            int currentVersion, int parentDataVersion, int parentUpgradeVersion, int nextDepth) {
        boolean changed = false;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i) instanceof net.minecraft.nbt.CompoundTag original) {
                net.minecraft.nbt.CompoundTag upgraded = upgradeStackTag(
                        original, currentVersion, parentDataVersion, parentUpgradeVersion, nextDepth);
                if (upgraded != original) {
                    entries.set(i, upgraded);
                    changed = true;
                }
            }
        }
        return changed;
    }

    public static net.minecraft.world.item.trading.MerchantOffers readUpgradedLegacyOffers(
            ValueInput entityInput, int fallbackDataVersion) {
        var offersChild = entityInput.child("Offers");
        if (offersChild.isEmpty()) {
            return null;
        }
        net.minecraft.nbt.CompoundTag rawOffers = offersChild.get().read(RAW_TAG_CODEC).orElse(null);
        if (rawOffers == null) {
            return null;
        }
        int effectiveDv = resolveEffectiveDataVersion(entityInput.getIntOr("DataVersion", 0), fallbackDataVersion);
        net.minecraft.nbt.CompoundTag upgradedOffers = upgradeLegacyOffersTag(
                rawOffers, currentDataVersion(), effectiveDv);
        if (upgradedOffers == null) {
            return null;
        }
        return net.minecraft.world.item.trading.MerchantOffers.CODEC.parse(
                entityInput.lookup().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),
                upgradedOffers).resultOrPartial().orElse(null);
    }

    static net.minecraft.nbt.CompoundTag upgradeLegacyOffersTag(
            net.minecraft.nbt.CompoundTag rawOffers, int currentVersion, int parentDataVersion) {
        if (rawOffers == null || !(rawOffers.get("Recipes") instanceof net.minecraft.nbt.ListTag rawRecipes)
                || rawRecipes.isEmpty()) {
            return null;
        }
        net.minecraft.nbt.CompoundTag working = rawOffers.copy();
        if (!(working.get("Recipes") instanceof net.minecraft.nbt.ListTag recipes)) {
            return null;
        }
        int effectiveDv = resolveEffectiveDataVersion(working.getIntOr("DataVersion", 0), parentDataVersion);
        boolean changed = false;
        for (net.minecraft.nbt.Tag entry : recipes) {
            if (!(entry instanceof net.minecraft.nbt.CompoundTag recipe)) {
                continue;
            }
            changed |= upgradeOfferStack(recipe, "buy", currentVersion, effectiveDv, false);
            changed |= upgradeOfferStack(recipe, "buyB", currentVersion, effectiveDv, true);
            changed |= upgradeOfferStack(recipe, "sell", currentVersion, effectiveDv, false);
        }
        return changed ? working : null;
    }

    private static boolean upgradeOfferStack(net.minecraft.nbt.CompoundTag recipe, String key,
            int currentVersion, int parentDataVersion, boolean dropIfEmpty) {
        var stackOpt = recipe.getCompound(key);
        if (stackOpt.isEmpty()) {
            return false;
        }
        net.minecraft.nbt.CompoundTag original = stackOpt.get();
        if (dropIfEmpty && (original.isEmpty()
                || "minecraft:air".equals(original.getStringOr("id", ""))
                || (original.contains("Count") && original.getByteOr("Count", (byte) 0) <= 0)
                || (original.contains("count") && original.getIntOr("count", 0) <= 0))) {
            recipe.remove(key);
            return true;
        }
        boolean legacy = original.contains("Count") || detectLegacyStackVersion(original, parentDataVersion) > 0;
        if (!legacy) {
            return false;
        }
        net.minecraft.nbt.CompoundTag upgraded = upgradeStackTag(original, currentVersion, parentDataVersion);
        if (dropIfEmpty && (upgraded == null || upgraded.isEmpty()
                || "minecraft:air".equals(upgraded.getStringOr("id", ""))
                || upgraded.getIntOr("count", 1) <= 0)) {
            recipe.remove(key);
            return true;
        }
        if (upgraded != original) {
            recipe.put(key, upgraded);
            return true;
        }
        return false;
    }

    private static boolean isLegacyJsonTextComponent(String value, boolean knownLegacyVersion) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.length() < 2) {
            return false;
        }
        if (knownLegacyVersion) {
            char first = trimmed.charAt(0);
            char last = trimmed.charAt(trimmed.length() - 1);
            if (!((first == '{' && last == '}')
                    || (first == '[' && last == ']')
                    || (first == '"' && last == '"'))) {
                return false;
            }
            var parsed = parseStrictJson(trimmed);
            if (parsed == null) {
                return false;
            }
            if (parsed.isJsonObject()) {
                return isTextComponentObject(parsed);
            }
            if (parsed.isJsonArray()) {
                return isLegacyJsonTextArray(parsed.getAsJsonArray());
            }
            return parsed.isJsonPrimitive() && parsed.getAsJsonPrimitive().isString();
        }
        return looksLikeJsonTextComponent(trimmed);
    }

    private static boolean isLegacyJsonTextArray(com.google.gson.JsonArray array) {
        if (array.isEmpty()) {
            return false;
        }
        for (var element : array) {
            if (element.isJsonObject()) {
                continue;
            }
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                continue;
            }
            return false;
        }
        return true;
    }

    private static com.google.gson.JsonElement parseStrictJson(String trimmed) {
        try (com.google.gson.stream.JsonReader reader =
                     new com.google.gson.stream.JsonReader(new java.io.StringReader(trimmed))) {
            reader.setStrictness(com.google.gson.Strictness.STRICT);
            com.google.gson.JsonElement parsed = com.google.gson.JsonParser.parseReader(reader);
            if (reader.peek() != com.google.gson.stream.JsonToken.END_DOCUMENT) {
                return null;
            }
            return parsed;
        } catch (com.google.gson.JsonParseException | java.io.IOException | IllegalStateException e) {
            return null;
        }
    }

    static boolean looksLikeJsonTextComponent(String value) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.length() < 4) {
            return false;
        }
        char first = trimmed.charAt(0);
        char last = trimmed.charAt(trimmed.length() - 1);
        if (first == '{' && last == '}') {
            return isTextComponentObject(parseStrictJson(trimmed));
        }
        if (first == '[' && last == ']') {
            var parsed = parseStrictJson(trimmed);
            if (parsed == null || !parsed.isJsonArray()) {
                return false;
            }
            for (var element : parsed.getAsJsonArray()) {
                if (isTextComponentObject(element)) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    private static boolean isTextComponentObject(com.google.gson.JsonElement parsed) {
        if (parsed == null || !parsed.isJsonObject()) {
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
    }

    public static ItemStack readSavedItem(ValueInput input) {
        return readSavedItem(input, 0);
    }

    static int readLegacyCount(net.minecraft.nbt.CompoundTag tag) {
        if (tag.get("Count") instanceof net.minecraft.nbt.ByteTag) {
            return tag.getByteOr("Count", (byte) 0) & 0xFF;
        }
        return tag.getIntOr("Count", 0);
    }

    private static final java.util.Set<String> WARNED_LOAD_CAPS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void warnLoadCapOnce(ItemStack stack, int uncappedCount) {
        if (WARNED_LOAD_CAPS.size() < 64 && WARNED_LOAD_CAPS.add(stack.getItem() + ":" + uncappedCount)) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                    "Capped restored legacy stack {} count from {} to 99 during 26.x load",
                    stack.getItem(), uncappedCount);
        }
    }

    public static ItemStack readSavedItem(ValueInput input, int parentDataVersion) {
        int fromVersion = detectLegacyStackVersion(input, parentDataVersion);
        if (fromVersion <= 0 && input.getIntOr("count", 0) <= 99) {
            return input.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
        }
        boolean hasLegacyCount = input.getInt("Count").isPresent();
        net.minecraft.nbt.CompoundTag raw = input.read(RAW_TAG_CODEC).orElse(null);
        if (raw == null) {
            if (hasLegacyCount) {
                // Custom block entity IDs are not in vanilla's schema: update legacy stacks explicitly.
                final net.minecraft.nbt.CompoundTag fallback = new net.minecraft.nbt.CompoundTag();
                fallback.putString("id", input.getStringOr("id", "minecraft:air"));
                fallback.putByte("Count", input.getByteOr("Count", (byte) 0));
                input.read("tag", net.minecraft.nbt.CompoundTag.CODEC).ifPresent(tag -> fallback.put("tag", tag));
                raw = fallback;
            } else {
                return input.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
            }
        } else {
            raw = raw.copy();
        }
        int realCount = raw.getIntOr("RealCount", 0);
        Integer modernCount = raw.contains("count") ? raw.getIntOr("count", 0) : null;
        Integer legacyCount = raw.contains("Count") ? readLegacyCount(raw) : null;
        int rawSavedCount = modernCount != null ? modernCount : (legacyCount != null ? legacyCount : 0);
        int resolvedCount = realCount > 0
                ? com.kingodogo.buildscape.block.GlassJarCountHelper.resolveUnboundedRealCount(
                        rawSavedCount, realCount, modernCount, legacyCount)
                : rawSavedCount;
        boolean useRealCount = realCount > 0 && resolvedCount == realCount;
        if (hasLegacyCount && modernCount == null && (useRealCount || resolvedCount > 64)) {
            raw.putByte("Count", (byte) Math.min(resolvedCount, 64));
        } else if (modernCount != null && (useRealCount || modernCount > 99)) {
            raw.putInt("count", Math.min(resolvedCount, 99));
        }
        raw.remove("RealCount");
        int effectiveDv = resolveEffectiveDataVersion(input.getIntOr("DataVersion", 0), parentDataVersion);
        net.minecraft.nbt.CompoundTag upgraded = upgradeStackTag(raw, currentDataVersion(), effectiveDv);
        int postUpgradeCount = upgraded.getIntOr("count", 0);
        int uncappedCount = Math.max(resolvedCount, postUpgradeCount);
        if (postUpgradeCount > 99) {
            upgraded = upgraded.copy();
            upgraded.putInt("count", 99);
        }
        ItemStack result = ItemStack.CODEC.parse(
                input.lookup().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),
                upgraded).resultOrPartial().orElse(ItemStack.EMPTY);
        if (result.isEmpty() && !hasLegacyCount) {
            result = input.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
        }
        if (!result.isEmpty() && (useRealCount || resolvedCount > 64 || postUpgradeCount > 99)) {
            // ItemStack.CODEC rejects counts above 99, which would drop the whole stack on the next save.
            int capped = Math.min(uncappedCount, 99);
            if (uncappedCount > 99) {
                warnLoadCapOnce(result, uncappedCount);
            }
            result.setCount(capped);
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
        return readItemChild(input, key, rootDataVersion);
    }

    /** Reads a stack stored under {@code key}, upgrading legacy pre-1.20.5 and pre-26.2 stacks through the item data fixer. */
    private static ItemStack readItemChild(ValueInput parent, String key, int parentDataVersion) {
        var child = parent.child(key);
        if (child.isPresent() && isLegacyStack(child.get(), parentDataVersion)) {
            return readSavedItem(child.get(), parentDataVersion);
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
                    ? readItemChild(child, "Item", rootDataVersion)
                    : readSavedItem(child, rootDataVersion);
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
        return input.child(key).map(child -> new ValueInputData(child, rootDataVersion));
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
