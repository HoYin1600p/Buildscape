package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.registry.VanillaReplacementAliases;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Data-only conversion before vanilla attempts to decode or instantiate the saved type. */
public final class RemovedBlockEntityData {
    public record Migration(CompoundTag tag) {}

    private static final Logger LOGGER = LoggerFactory.getLogger(RemovedBlockEntityData.class);
    private static final String SCOPE = "minecraft262";
    private static final Set<String> RETIRED_BLOCK_TARGETS = VanillaReplacementAliases.forCluster(SCOPE).stream()
            .filter(VanillaReplacementAliases.Alias::block)
            .map(VanillaReplacementAliases.Alias::target).collect(Collectors.toUnmodifiableSet());
    private static final int MAX_VANILLA_STACK_COUNT = 99;
    private static final int CHEST_SLOTS = 27;
    private static final int SHELF_SLOTS = 3;
    private static final Set<String> STANDARD_STACK_KEYS = Set.of(
            "id", "Count", "count", "tag", "components", "RealCount", "Slot");
    private static final Set<String> SIGN_TYPES = Set.of(
            "buildscape:bamboo_sign_block_entity", "buildscape:mangrove_sign_block_entity",
            "buildscape:bamboo_hanging_sign_block_entity", "buildscape:mangrove_hanging_sign_block_entity");

    private RemovedBlockEntityData() {}

    /** Null means vanilla can load the original; a null tag means quietly drop this invalid entity. */
    public static Migration prepare(BlockState state, CompoundTag saved) {
        Identifier savedId = Identifier.tryParse(saved.getStringOr("id", ""));
        if (savedId == null || !savedId.getNamespace().equals("buildscape")) return null;
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        // In particular, buildscape:stripped_bamboo_shelf must keep its own shelf type and format.
        BlockEntityType<?> oldType = BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(savedId);
        if (!isCandidate(savedId, blockId, oldType != null && oldType.isValid(state))) return null;

        String target = blockId.toString();
        boolean chest = savedId.toString().equals("buildscape:copper_chest")
                && RETIRED_BLOCK_TARGETS.contains(target) && target.endsWith("copper_chest");
        boolean shelf = savedId.toString().equals("buildscape:shelf")
                && RETIRED_BLOCK_TARGETS.contains(target) && target.endsWith("_shelf");
        boolean pot = savedId.toString().equals("buildscape:decorated_pot_block_entity")
                && target.equals("minecraft:decorated_pot") && RETIRED_BLOCK_TARGETS.contains(target);
        // Hanging and wall signs share the retired wood family's ordinary sign data.
        String signTarget = target.replace("_wall_hanging_sign", "_sign")
                .replace("_hanging_sign", "_sign").replace("_wall_sign", "_sign");
        boolean sign = SIGN_TYPES.contains(savedId.toString())
                && target.endsWith("_sign") && RETIRED_BLOCK_TARGETS.contains(signTarget);
        if (!chest && !shelf && !pot && !sign) return new Migration(null);

        // Select the type accepted by this block: chest, sign, hanging_sign, shelf or decorated_pot.
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            Identifier typeId = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            if (typeId.getNamespace().equals("minecraft") && type.isValid(state)) {
                CompoundTag converted = shelf ? convertShelf(saved, typeId.toString())
                        : chest ? convertChest(saved, typeId.toString())
                        : pot ? convertDecoratedPot(saved, typeId.toString())
                        : convertSign(saved, typeId.toString());
                return new Migration(converted);
            }
        }
        return new Migration(null);
    }

    static boolean isCandidate(Identifier savedType, Identifier block, boolean validSavedType) {
        return savedType.getNamespace().equals("buildscape")
                && block.getNamespace().equals("minecraft") && !validSavedType;
    }

    public static void logDropped(BlockPos pos, BlockState state, CompoundTag saved) {
        LOGGER.debug("Dropping retired Buildscape block entity {} on {} at {}",
                saved.getStringOr("id", ""), BuiltInRegistries.BLOCK.getKey(state.getBlock()), pos);
    }

    public static CompoundTag convertChest(CompoundTag saved, String vanillaType) {
        // CopperChestBlockEntity extends vanilla ChestBlockEntity without overriding persistence.
        // Copy all fields, including Items, CustomName, lock, LootTable and LootTableSeed.
        CompoundTag converted = withType(saved, vanillaType);
        int parentDataVersion = converted.getIntOr("DataVersion", 0);
        saved.getList("Items").ifPresent(entries -> {
            ListTag items = new ListTag();
            Set<Integer> usedSlots = new HashSet<>();
            List<OverflowStack> overflows = new ArrayList<>();
            for (Tag entry : entries) {
                if (entry instanceof CompoundTag stack) {
                    int slot = stack.getIntOr("Slot", -1);
                    if (slot >= 0 && slot < CHEST_SLOTS) usedSlots.add(slot);
                    UpgradedStack upgraded = upgradeItemStack(stack, parentDataVersion);
                    items.add(upgraded.tag());
                    if (upgraded.overflowCount() > 0) {
                        overflows.add(new OverflowStack(upgraded.tag(), upgraded.overflowCount()));
                    }
                } else {
                    items.add(entry.copy());
                }
            }
            distributeOverflows(items, usedSlots, overflows, CHEST_SLOTS);
            converted.put("Items", items);
        });
        int textFromVersion = textMigrationFromVersion(converted);
        if (textFromVersion > 0
                && converted.get("CustomName") instanceof net.minecraft.nbt.StringTag customName
                && looksLikeJson(customName.value())) {
            CompoundTag nameOnly = new CompoundTag();
            nameOnly.putString("id", vanillaType);
            nameOnly.putString("CustomName", customName.value());
            CompoundTag fixedName = upgradeBlockEntity(nameOnly, textFromVersion);
            Tag upgradedName = fixedName.get("CustomName");
            if (upgradedName != null) converted.put("CustomName", upgradedName);
        }
        return converted;
    }

    public static CompoundTag convertSign(CompoundTag saved, String vanillaType) {
        // Both deleted sign subclasses inherit front_text, back_text and is_waxed unchanged.
        CompoundTag converted = withType(saved, vanillaType);
        if (!converted.contains("front_text") && hasLegacyFlatSignKeys(converted)) {
            int dv = converted.getIntOr("DataVersion", 0);
            int fromVersion = (dv > 0 && dv <= PRE_DOUBLE_SIDED_SIGN_VERSION) ? dv : PRE_DOUBLE_SIDED_SIGN_VERSION;
            return upgradeBlockEntity(converted, fromVersion);
        }
        int textFromVersion = textMigrationFromVersion(converted);
        if (textFromVersion > 0 && hasJsonSignMessages(converted)) {
            return upgradeBlockEntity(converted, textFromVersion);
        }
        return converted;
    }

    public static CompoundTag convertDecoratedPot(CompoundTag saved, String vanillaType) {
        CompoundTag converted = withType(saved, vanillaType);
        int parentDataVersion = converted.getIntOr("DataVersion", 0);
        if (converted.contains("StoredItem") && !converted.contains("item")) {
            converted.getCompound("StoredItem").ifPresent(stack -> {
                UpgradedStack upgraded = upgradeItemStack(stack, parentDataVersion);
                converted.put("item", upgraded.tag());
                if (upgraded.overflowCount() > 0) {
                    LOGGER.warn("Decorated pot stack {} overflowed vanilla 99-item limit by {} items",
                            upgraded.tag().getStringOr("id", ""), upgraded.overflowCount());
                }
            });
            converted.remove("StoredItem");
        } else {
            converted.getCompound("item").ifPresent(stack -> {
                UpgradedStack upgraded = upgradeItemStack(stack, parentDataVersion);
                converted.put("item", upgraded.tag());
                if (upgraded.overflowCount() > 0) {
                    LOGGER.warn("Decorated pot stack {} overflowed vanilla 99-item limit by {} items",
                            upgraded.tag().getStringOr("id", ""), upgraded.overflowCount());
                }
            });
        }
        return converted;
    }

    public static CompoundTag convertShelf(CompoundTag saved, String vanillaType) {
        CompoundTag converted = withType(saved, vanillaType);
        int parentDataVersion = converted.getIntOr("DataVersion", 0);
        ListTag items = new ListTag();
        Set<Integer> usedSlots = new HashSet<>();
        List<OverflowStack> overflows = new ArrayList<>();
        for (Tag entry : saved.getListOrEmpty("Items")) {
            if (!(entry instanceof CompoundTag child)) continue;
            int slot = child.getIntOr("Slot", -1);
            if (slot < 0 || slot >= SHELF_SLOTS) continue;
            usedSlots.add(slot);
            // ValueOutputData.putItemList stores {Slot: int, Item: ItemStack.CODEC}.
            // ContainerHelper expects ItemStack.MAP_CODEC flattened beside an unsigned-byte Slot.
            UpgradedStack upgraded = upgradeItemStack(child.getCompound("Item").orElse(child), parentDataVersion);
            CompoundTag stack = upgraded.tag();
            stack.remove("Item");
            stack.putByte("Slot", (byte) slot);
            items.add(stack);
            if (upgraded.overflowCount() > 0) {
                overflows.add(new OverflowStack(stack, upgraded.overflowCount()));
            }
        }
        distributeOverflows(items, usedSlots, overflows, SHELF_SLOTS);
        converted.put("Items", items);
        // align_items_to_bottom has the same key and meaning in the vanilla shelf.
        return converted;
    }

    private static final int PRE_DOUBLE_SIDED_SIGN_VERSION = 3120;
    private static final int PRE_COMPONENT_TEXT_VERSION = 4189;

    private static int currentDataVersion() {
        return SharedConstants.getCurrentVersion().dataVersion().version();
    }

    private static int textMigrationFromVersion(CompoundTag tag) {
        int dv = tag.getIntOr("DataVersion", 0);
        if (dv >= currentDataVersion() || dv > PRE_COMPONENT_TEXT_VERSION) {
            return 0;
        }
        return dv > 0 ? dv : PRE_COMPONENT_TEXT_VERSION;
    }

    private static boolean hasLegacyFlatSignKeys(CompoundTag tag) {
        return tag.contains("Text1") || tag.contains("Text2") || tag.contains("Text3") || tag.contains("Text4")
                || tag.contains("FilteredText1") || tag.contains("FilteredText2")
                || tag.contains("FilteredText3") || tag.contains("FilteredText4")
                || tag.contains("Color") || tag.contains("GlowingText");
    }

    private static boolean hasJsonSignMessages(CompoundTag tag) {
        return hasJsonSideMessages(tag, "front_text") || hasJsonSideMessages(tag, "back_text");
    }

    private static boolean hasJsonSideMessages(CompoundTag tag, String side) {
        CompoundTag text = tag.getCompound(side).orElse(null);
        if (text == null) return false;
        return hasJsonStringEntry(text, "messages") || hasJsonStringEntry(text, "filtered_messages");
    }

    private static boolean hasJsonStringEntry(CompoundTag tag, String listKey) {
        for (Tag entry : tag.getListOrEmpty(listKey)) {
            if (entry instanceof net.minecraft.nbt.StringTag str && looksLikeJson(str.value())) {
                return true;
            }
        }
        return false;
    }

    private static boolean looksLikeJson(String value) {
        if (value == null) return false;
        String trimmed = value.trim();
        return trimmed.length() >= 2
                && ((trimmed.charAt(0) == '{' && trimmed.charAt(trimmed.length() - 1) == '}')
                || (trimmed.charAt(0) == '[' && trimmed.charAt(trimmed.length() - 1) == ']')
                || (trimmed.charAt(0) == '"' && trimmed.charAt(trimmed.length() - 1) == '"'));
    }

    private static CompoundTag upgradeBlockEntity(CompoundTag tag, int fromVersion) {
        int currentVersion = currentDataVersion();
        if (fromVersion >= currentVersion) return tag;
        // Convert plain non-JSON legacy sign lines to literal JSON text before DFU parses them.
        if (fromVersion <= PRE_DOUBLE_SIDED_SIGN_VERSION) {
            for (String key : new String[] {
                    "Text1", "Text2", "Text3", "Text4",
                    "FilteredText1", "FilteredText2", "FilteredText3", "FilteredText4"}) {
                if (tag.get(key) instanceof net.minecraft.nbt.StringTag str && !looksLikeJson(str.value())) {
                    com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
                    obj.addProperty("text", str.value());
                    tag.putString(key, obj.toString());
                }
            }
        }
        var fixed = DataFixers.getDataFixer().update(
                References.BLOCK_ENTITY,
                new Dynamic<>(NbtOps.INSTANCE, tag),
                fromVersion, currentVersion);
        if (!(fixed.getValue() instanceof CompoundTag upgraded)) return tag;
        if (fromVersion <= PRE_DOUBLE_SIDED_SIGN_VERSION && upgraded.contains("front_text")) {
            for (String key : new String[] {
                    "Text1", "Text2", "Text3", "Text4",
                    "FilteredText1", "FilteredText2", "FilteredText3", "FilteredText4",
                    "Color", "GlowingText"}) {
                upgraded.remove(key);
            }
        }
        return upgraded;
    }

    record UpgradedStack(CompoundTag tag, int overflowCount) {}
    private record OverflowStack(CompoundTag template, int remaining) {}

    private static void distributeOverflows(ListTag items, Set<Integer> usedSlots,
            List<OverflowStack> overflows, int maxSlots) {
        if (overflows.isEmpty()) return;
        int nextSlot = 0;
        for (OverflowStack overflow : overflows) {
            int remaining = overflow.remaining();
            while (remaining > 0) {
                while (nextSlot < maxSlots && usedSlots.contains(nextSlot)) nextSlot++;
                if (nextSlot >= maxSlots) {
                    LOGGER.warn("No free container slots left to place {} overflow items of {}",
                            remaining, overflow.template().getStringOr("id", ""));
                    break;
                }
                int chunk = Math.min(remaining, MAX_VANILLA_STACK_COUNT);
                CompoundTag extra = overflow.template().copy();
                extra.putInt("count", chunk);
                extra.putByte("Slot", (byte) nextSlot);
                items.add(extra);
                usedSlots.add(nextSlot);
                remaining -= chunk;
                nextSlot++;
            }
        }
    }

    /** Pre-26.2 stacks inside custom block entities are outside vanilla's schema, so upgrade them here. */
    private static UpgradedStack upgradeItemStack(CompoundTag stackTag, int parentDataVersion) {
        return upgradeItemStack(stackTag, parentDataVersion,
                (legacy, dv) -> ValueInputData.upgradeStackTag(legacy, currentDataVersion(), dv));
    }

    static UpgradedStack upgradeItemStack(CompoundTag stackTag, int parentDataVersion,
            java.util.function.BiFunction<CompoundTag, Integer, CompoundTag> stackUpgrader) {
        CompoundTag copy = stackTag.copy();
        int rawRealCount = copy.getIntOr("RealCount", 0);
        Integer modernCount = copy.contains("count") ? copy.getIntOr("count", 0) : null;
        Integer legacyCount = copy.contains("Count") ? ValueInputData.readLegacyCount(copy) : null;
        int savedCount = modernCount != null ? modernCount : (legacyCount != null ? legacyCount : 0);
        int resolvedRealCount = rawRealCount > 0
                ? com.kingodogo.buildscape.block.GlassJarCountHelper.resolveUnboundedRealCount(
                        savedCount, rawRealCount, modernCount, legacyCount)
                : 0;
        boolean useRealCount = rawRealCount > 0 && resolvedRealCount == rawRealCount;
        boolean clampedLegacyCount = copy.contains("Count") && !copy.contains("count") && savedCount > 64;
        int fromVersion = ValueInputData.detectLegacyStackVersion(copy, parentDataVersion);
        CompoundTag upgraded;
        if (fromVersion <= 0) {
            upgraded = copy;
        } else {
            CompoundTag legacy = copy.copy();
            if (copy.contains("Count") && !copy.contains("count")) {
                legacy.putString("id", copy.getStringOr("id", "minecraft:air"));
                legacy.putByte("Count", useRealCount
                        ? (byte) Math.min(resolvedRealCount, 64)
                        : clampedLegacyCount
                                ? (byte) 64
                                : copy.getByteOr("Count", (byte) 0));
            }
            legacy.remove("RealCount");
            legacy.remove("Slot");
            CompoundTag fixed = stackUpgrader.apply(legacy, parentDataVersion);
            if (fixed == legacy) {
                return new UpgradedStack(copy, 0);
            } else {
                upgraded = fixed;
                for (String key : copy.keySet()) {
                    if (!STANDARD_STACK_KEYS.contains(key) && !upgraded.contains(key)) {
                        Tag extra = copy.get(key);
                        if (extra != null) upgraded.put(key, extra.copy());
                    }
                }
                // Slot belongs to the container, not to the item stack schema.
                Tag slot = copy.get("Slot");
                if (slot != null) upgraded.put("Slot", slot);
            }
        }
        int postUpgradeCount = upgraded.getIntOr("count", 0);
        int effectiveCount = useRealCount
                ? Math.max(resolvedRealCount, postUpgradeCount)
                : clampedLegacyCount && postUpgradeCount > 0
                        ? Math.max(savedCount, postUpgradeCount)
                        : postUpgradeCount;
        int overflow = 0;
        if (effectiveCount > MAX_VANILLA_STACK_COUNT) {
            upgraded.putInt("count", MAX_VANILLA_STACK_COUNT);
            overflow = effectiveCount - MAX_VANILLA_STACK_COUNT;
        } else if (useRealCount || (clampedLegacyCount && effectiveCount > 0)) {
            upgraded.putInt("count", effectiveCount);
        }
        upgraded.remove("RealCount");
        return new UpgradedStack(upgraded, overflow);
    }

    private static CompoundTag withType(CompoundTag saved, String vanillaType) {
        CompoundTag converted = saved.copy();
        converted.putString("id", vanillaType);
        return converted;
    }
}
