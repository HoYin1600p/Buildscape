package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Central registry of DGA Code rewards, DEV-only restricted decor blocks, and core developer UUIDs.
 */
public final class RewardRegistry {

    /**
     * Hardcoded core developer UUIDs that always retain dev access even when offline.
     */
    public static final Set<UUID> CORE_DEV_UUIDS = Set.of(
            UUID.fromString("b9bdebb4-b918-405b-af78-4148515513f3") // Kyroxova
    );

    private static final List<RewardDefinition> ORDERED_REWARDS = new ArrayList<>();
    private static final Map<String, RewardDefinition> BY_UNLOCK_ID = new LinkedHashMap<>();
    private static final Map<String, RewardDefinition> BY_ITEM_ID = new LinkedHashMap<>();

    static {
        register(new RewardDefinition(
                "decor_test_1",
                "buildscape:decor_test_1",
                "Decor Test 1",
                "Unlocked via Buildscape Insider Reward",
                false
        ));
        register(new RewardDefinition(
                "decor_test_2",
                "buildscape:decor_test_2",
                "Decor Test 2",
                "Unlocked via Buildscape Insider Reward",
                false
        ));
        register(new RewardDefinition(
                "decor_test_3",
                "buildscape:decor_test_3",
                "Decor Test 3 (DEV)",
                "Exclusive developer decor block",
                true
        ));
    }

    private RewardRegistry() {}

    private static void register(RewardDefinition def) {
        ORDERED_REWARDS.add(def);
        BY_UNLOCK_ID.put(def.unlockId().toLowerCase(Locale.ROOT), def);
        BY_ITEM_ID.put(def.itemId().toLowerCase(Locale.ROOT), def);
    }

    public static List<RewardDefinition> getAllRewards() {
        return Collections.unmodifiableList(ORDERED_REWARDS);
    }

    public static List<RewardDefinition> getVisibleRewards(boolean includeDev) {
        if (includeDev) {
            return Collections.unmodifiableList(ORDERED_REWARDS);
        }
        List<RewardDefinition> visible = new ArrayList<>();
        for (RewardDefinition def : ORDERED_REWARDS) {
            if (!def.devOnly()) {
                visible.add(def);
            }
        }
        return visible;
    }

    public static RewardDefinition getByUnlockId(String unlockId) {
        if (unlockId == null) return null;
        return BY_UNLOCK_ID.get(unlockId.trim().toLowerCase(Locale.ROOT));
    }

    public static RewardDefinition getByItemId(CommonId id) {
        if (id == null) return null;
        return BY_ITEM_ID.get(id.toString().toLowerCase(Locale.ROOT));
    }

    public static RewardDefinition getByItemStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        CommonId itemId = Services.PLATFORM.getItemId(stack.getItem());
        return getByItemId(itemId);
    }

    public static RewardDefinition getByBlock(Block block) {
        if (block == null) return null;
        CommonId blockId = Services.PLATFORM.getBlockId(block);
        return getByItemId(blockId);
    }

    public static boolean isDevOnlyItem(ItemStack stack) {
        RewardDefinition def = getByItemStack(stack);
        return def != null && def.devOnly();
    }

    public static boolean isDevOnlyItemId(String rawId) {
        if (rawId == null || rawId.isBlank()) return false;
        String full = rawId.contains(":") ? rawId : "buildscape:" + rawId;
        RewardDefinition def = BY_ITEM_ID.get(full.toLowerCase(Locale.ROOT));
        return def != null && def.devOnly();
    }

    public static boolean isDevOnlyBlock(Block block) {
        RewardDefinition def = getByBlock(block);
        return def != null && def.devOnly();
    }

    public static boolean isCoreDev(UUID uuid) {
        return uuid != null && CORE_DEV_UUIDS.contains(uuid);
    }

    public static ItemStack createDisplayStack(RewardDefinition def) {
        if (def == null) return ItemStack.EMPTY;
        CommonId id = CommonId.parse(def.itemId());
        Item item = Services.PLATFORM.getItem(id);
        return item != null ? new ItemStack(item) : ItemStack.EMPTY;
    }
}
