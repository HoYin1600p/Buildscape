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
    private static final String SCOPE = "minecraft263";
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
        saved.getList("Items").ifPresent(entries -> {
            ListTag items = new ListTag();
            Set<Integer> usedSlots = new HashSet<>();
            List<OverflowStack> overflows = new ArrayList<>();
            for (Tag entry : entries) {
                if (entry instanceof CompoundTag stack) {
                    int slot = stack.getIntOr("Slot", -1);
                    if (slot >= 0 && slot < CHEST_SLOTS) usedSlots.add(slot);
                    UpgradedStack upgraded = upgradeItemStack(stack);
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
        return converted;
    }

    public static CompoundTag convertSign(CompoundTag saved, String vanillaType) {
        // Both deleted sign subclasses inherit front_text, back_text and is_waxed unchanged.
        return withType(saved, vanillaType);
    }

    public static CompoundTag convertDecoratedPot(CompoundTag saved, String vanillaType) {
        CompoundTag converted = withType(saved, vanillaType);
        if (converted.contains("StoredItem") && !converted.contains("item")) {
            converted.getCompound("StoredItem").ifPresent(stack -> {
                UpgradedStack upgraded = upgradeItemStack(stack);
                converted.put("item", upgraded.tag());
                if (upgraded.overflowCount() > 0) {
                    LOGGER.warn("Decorated pot stack {} overflowed vanilla 99-item limit by {} items",
                            upgraded.tag().getStringOr("id", ""), upgraded.overflowCount());
                }
            });
            converted.remove("StoredItem");
        } else {
            converted.getCompound("item").ifPresent(stack -> {
                UpgradedStack upgraded = upgradeItemStack(stack);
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
            UpgradedStack upgraded = upgradeItemStack(child.getCompound("Item").orElse(child));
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

    private record UpgradedStack(CompoundTag tag, int overflowCount) {}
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

    /** Pre-1.20.5 stacks inside custom block entities are outside vanilla's schema, so upgrade them here. */
    private static UpgradedStack upgradeItemStack(CompoundTag stackTag) {
        CompoundTag copy = stackTag.copy();
        int realCount = copy.getIntOr("RealCount", 0);
        CompoundTag upgraded;
        if (!copy.contains("Count") || copy.contains("count")) {
            upgraded = copy;
        } else {
            CompoundTag legacy = copy.copy();
            legacy.putString("id", copy.getStringOr("id", "minecraft:air"));
            legacy.putByte("Count", realCount > 0
                    ? (byte) Math.min(realCount, 64)
                    : copy.getByteOr("Count", (byte) 0));
            legacy.remove("RealCount");
            legacy.remove("Slot");
            Tag fixed = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, legacy),
                    3465, SharedConstants.getCurrentVersion().dataVersion().version()).getValue();
            if (!(fixed instanceof CompoundTag fixedTag)) {
                upgraded = copy;
            } else {
                upgraded = fixedTag;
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
        int effectiveCount = Math.max(realCount, upgraded.getIntOr("count", 0));
        int overflow = 0;
        if (effectiveCount > MAX_VANILLA_STACK_COUNT) {
            upgraded.putInt("count", MAX_VANILLA_STACK_COUNT);
            overflow = effectiveCount - MAX_VANILLA_STACK_COUNT;
        } else if (realCount > 0) {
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
