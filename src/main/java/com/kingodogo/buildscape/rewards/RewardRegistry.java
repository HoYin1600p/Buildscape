package com.kingodogo.buildscape.rewards;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Central registry of Insider Rewards, DEV-only restricted decor blocks, and core developer UUIDs.
 * Defaults are loaded from {@code data/buildscape/rewards.json} and can be updated dynamically at runtime
 * from the Buildscape Rewards API catalog.
 */
public final class RewardRegistry {

    private static final String DEFAULT_REWARDS_RESOURCE = "/data/buildscape/rewards.json";

    /**
     * Hardcoded core developer UUIDs that always retain dev access even when offline.
     */
    public static final Set<UUID> CORE_DEV_UUIDS = Set.of(
            UUID.fromString("b9bdebb4-b918-405b-af78-4148515513f3") // Kyroxova
    );

    private static volatile List<RewardDefinition> orderedRewards = List.of();
    private static volatile Map<String, RewardDefinition> byUnlockId = Map.of();
    private static volatile Map<String, RewardDefinition> byItemId = Map.of();
    private static volatile int catalogVersion = 0;
    private static final Set<String> REJECTED_IDS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static {
        loadBundledDefaults();
    }

    private RewardRegistry() {}

    private static void loadBundledDefaults() {
        try (InputStream stream = RewardRegistry.class.getResourceAsStream(DEFAULT_REWARDS_RESOURCE)) {
            if (stream == null) {
                BuildscapeCommon.LOGGER.warn("Bundled rewards catalog not found at {}", DEFAULT_REWARDS_RESOURCE);
                return;
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (root != null && root.isJsonArray()) {
                    applyCatalogInternal(parseCatalogJson(root.getAsJsonArray()));
                }
            }
        } catch (Exception e) {
            BuildscapeCommon.LOGGER.warn("Failed to load bundled rewards catalog: {}", e.getMessage());
        }
    }

    public static List<RewardDefinition> parseCatalogJson(JsonArray array) {
        if (array == null) return List.of();
        List<RewardDefinition> parsed = new ArrayList<>();
        for (JsonElement el : array) {
            if (!el.isJsonObject()) continue;
            JsonObject obj = el.getAsJsonObject();
            String unlockId = getStr(obj, "unlock_id");
            String itemId = getStr(obj, "item_id");
            if (unlockId == null || unlockId.isBlank() || itemId == null || itemId.isBlank()) {
                continue;
            }
            String fullItemId = (itemId.contains(":") ? itemId : "buildscape:" + itemId)
                    .trim().toLowerCase(Locale.ROOT);
            if (!isBuildscapeItemId(fullItemId) || CommonId.tryParse(fullItemId) == null) {
                warnRejectedOnce(fullItemId);
                continue;
            }
            boolean devOnly = obj.has("dev_only") && !obj.get("dev_only").isJsonNull()
                    && obj.get("dev_only").getAsBoolean();
            String displayName = getStr(obj, "display_name");
            if (displayName == null || displayName.isBlank()) {
                displayName = unlockId;
            }
            String description = getStr(obj, "description");
            if (description == null || description.isBlank()) {
                description = devOnly ? "Exclusive developer decor block" : "Unlocked via Buildscape Insider Reward";
            }
            parsed.add(new RewardDefinition(unlockId, fullItemId, displayName, description, devOnly));
        }
        return parsed;
    }

    private static boolean isBuildscapeItemId(String itemId) {
        return itemId != null && itemId.trim().toLowerCase(Locale.ROOT).startsWith("buildscape:");
    }

    private static void warnRejectedOnce(String itemId) {
        if (REJECTED_IDS.add(itemId.trim().toLowerCase(Locale.ROOT))) {
            BuildscapeCommon.LOGGER.warn("Ignoring rewards catalog entry for invalid or non-buildscape item id: {}", itemId);
        }
    }

    private static String getStr(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return null;
        try {
            return obj.get(key).getAsString().trim();
        } catch (Exception ignored) {
            return null;
        }
    }

    public static synchronized boolean applyRemoteCatalog(List<RewardDefinition> remote) {
        if (remote == null) return false;
        return applyCatalogInternal(remote);
    }

    private static boolean applyCatalogInternal(List<RewardDefinition> entries) {
        List<RewardDefinition> nextList = new ArrayList<>();
        Map<String, RewardDefinition> nextByUnlock = new LinkedHashMap<>();
        Map<String, RewardDefinition> nextByItem = new LinkedHashMap<>();

        for (RewardDefinition def : entries) {
            if (def == null || def.unlockId() == null || def.itemId() == null) continue;
            if (!isBuildscapeItemId(def.itemId())) {
                warnRejectedOnce(def.itemId());
                continue;
            }
            String unlockKey = def.unlockId().trim().toLowerCase(Locale.ROOT);
            String itemKey = def.itemId().trim().toLowerCase(Locale.ROOT);
            if (unlockKey.isEmpty() || itemKey.isEmpty() || nextByUnlock.containsKey(unlockKey)) continue;
            nextList.add(def);
            nextByUnlock.put(unlockKey, def);
            nextByItem.put(itemKey, def);
        }

        List<RewardDefinition> immutableList = Collections.unmodifiableList(nextList);
        if (immutableList.equals(orderedRewards)) {
            return false;
        }
        orderedRewards = immutableList;
        byUnlockId = Collections.unmodifiableMap(nextByUnlock);
        byItemId = Collections.unmodifiableMap(nextByItem);
        catalogVersion++;
        return true;
    }

    public static int getCatalogVersion() {
        return catalogVersion;
    }

    public static List<RewardDefinition> getAllRewards() {
        return orderedRewards;
    }

    public static List<RewardDefinition> getVisibleRewards(boolean includeDev) {
        List<RewardDefinition> snapshot = orderedRewards;
        if (includeDev) {
            return snapshot;
        }
        List<RewardDefinition> visible = new ArrayList<>();
        for (RewardDefinition def : snapshot) {
            if (!def.devOnly()) {
                visible.add(def);
            }
        }
        return visible;
    }

    public static RewardDefinition getByUnlockId(String unlockId) {
        if (unlockId == null) return null;
        return byUnlockId.get(unlockId.trim().toLowerCase(Locale.ROOT));
    }

    public static RewardDefinition getByItemId(CommonId id) {
        if (id == null) return null;
        return byItemId.get(id.toString().toLowerCase(Locale.ROOT));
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
        RewardDefinition def = byItemId.get(full.toLowerCase(Locale.ROOT));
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
        return item != null && Services.PLATFORM.areItemComponentsBound(item) ? new ItemStack(item) : ItemStack.EMPTY;
    }
}
