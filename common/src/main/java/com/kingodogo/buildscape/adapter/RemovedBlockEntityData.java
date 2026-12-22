package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.registry.VanillaReplacementAliases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.stream.Collectors;

/** Data-only conversion before vanilla attempts to decode or instantiate the saved type. */
public final class RemovedBlockEntityData {
    public record Migration(CompoundTag tag) {}

    private static final Logger LOGGER = LoggerFactory.getLogger(RemovedBlockEntityData.class);
    private static final Set<String> RETIRED_BLOCK_TARGETS = VanillaReplacementAliases.ALL.stream()
            .filter(VanillaReplacementAliases.Alias::block)
            .map(VanillaReplacementAliases.Alias::target).collect(Collectors.toUnmodifiableSet());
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
        // Hanging and wall signs share the retired wood family's ordinary sign data.
        String signTarget = target.replace("_wall_hanging_sign", "_sign")
                .replace("_hanging_sign", "_sign").replace("_wall_sign", "_sign");
        boolean sign = SIGN_TYPES.contains(savedId.toString())
                && target.endsWith("_sign") && RETIRED_BLOCK_TARGETS.contains(signTarget);
        if (!chest && !shelf && !sign) return new Migration(null);

        // Select the type accepted by this block: chest, sign, hanging_sign or shelf.
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            Identifier typeId = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            if (typeId.getNamespace().equals("minecraft") && type.isValid(state)) {
                CompoundTag converted = shelf ? convertShelf(saved, typeId.toString())
                        : chest ? convertChest(saved, typeId.toString()) : convertSign(saved, typeId.toString());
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
        if (converted.get("CustomName") instanceof net.minecraft.nbt.StringTag customName
                && looksLikeJson(customName.value())) {
            return upgradeBlockEntity(converted, PRE_COMPONENT_TEXT_VERSION);
        }
        return converted;
    }

    public static CompoundTag convertSign(CompoundTag saved, String vanillaType) {
        // Both deleted sign subclasses inherit front_text, back_text and is_waxed unchanged.
        CompoundTag converted = withType(saved, vanillaType);
        if (!converted.contains("front_text") && hasLegacyFlatSignKeys(converted)) {
            return upgradeBlockEntity(converted, PRE_DOUBLE_SIDED_SIGN_VERSION);
        }
        if (hasJsonSignMessages(converted)) {
            return upgradeBlockEntity(converted, PRE_COMPONENT_TEXT_VERSION);
        }
        return converted;
    }

    public static CompoundTag convertShelf(CompoundTag saved, String vanillaType) {
        CompoundTag converted = withType(saved, vanillaType);
        ListTag items = new ListTag();
        for (Tag entry : saved.getListOrEmpty("Items")) {
            if (!(entry instanceof CompoundTag child)) continue;
            int slot = child.getIntOr("Slot", -1);
            if (slot < 0 || slot >= 3) continue;
            // ValueOutputData.putItemList stores {Slot: int, Item: ItemStack.CODEC}.
            // ContainerHelper expects ItemStack.MAP_CODEC flattened beside an unsigned-byte Slot.
            CompoundTag stack = child.getCompound("Item").map(CompoundTag::copy).orElseGet(child::copy);
            stack.remove("Item");
            stack.putByte("Slot", (byte) slot);
            items.add(stack);
        }
        converted.put("Items", items);
        // align_items_to_bottom has the same key and meaning in the vanilla shelf.
        return converted;
    }

    private static final int PRE_DOUBLE_SIDED_SIGN_VERSION = 2975;
    private static final int PRE_COMPONENT_TEXT_VERSION = 4189;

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
        int currentVersion = net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version();
        if (fromVersion >= currentVersion) return tag;
        // Convert plain non-JSON legacy sign lines to literal JSON text before DFU parses them.
        if (fromVersion == PRE_DOUBLE_SIDED_SIGN_VERSION) {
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
        var fixed = net.minecraft.util.datafix.DataFixers.getDataFixer().update(
                net.minecraft.util.datafix.fixes.References.BLOCK_ENTITY,
                new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, tag),
                fromVersion, currentVersion);
        if (!(fixed.getValue() instanceof CompoundTag upgraded)) return tag;
        if (fromVersion == PRE_DOUBLE_SIDED_SIGN_VERSION && upgraded.contains("front_text")) {
            for (String key : new String[] {
                    "Text1", "Text2", "Text3", "Text4",
                    "FilteredText1", "FilteredText2", "FilteredText3", "FilteredText4",
                    "Color", "GlowingText"}) {
                upgraded.remove(key);
            }
        }
        return upgraded;
    }

    private static CompoundTag withType(CompoundTag saved, String vanillaType) {
        CompoundTag converted = saved.copy();
        converted.putString("id", vanillaType);
        return converted;
    }
}
