package com.kingodogo.buildscape.cfgscreen;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.ConfigBackgrounds;
import com.kingodogo.buildscape.client.screen.ConfigThemes;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.config.PresetsConfig;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.RequestPillarIdsPacket;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.mergeDiscoveredTags;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.shouldCacheTagDiscovery;

/**
 * Registry discovery, item/tag filtering, and pillar sync helpers for {@link BuildScapeConfigScreen}.
 */
public final class ConfigScreenDataManager {

    private static final Pattern SEARCH_WHITESPACE = Pattern.compile("\\s+");

    public static final List<Item> STATIC_AVAILABLE_ITEMS = new ArrayList<>();
    public static final List<String> STATIC_AVAILABLE_MOD_NAMESPACES = new ArrayList<>();
    public static volatile boolean itemsCached = false;

    public static final List<String> STATIC_ALL_REGISTERED_TAGS = new ArrayList<>();
    public static final Map<String, Integer> STATIC_TAG_ITEM_COUNTS = new HashMap<>();
    public static volatile boolean tagsCached = false;
    // Tags are unbound on the title screen; remembering that avoids rescanning every item each frame.
    private static volatile boolean emptyTagScan;
    private static java.lang.ref.WeakReference<net.minecraft.world.level.Level> cachedTagLevel = new java.lang.ref.WeakReference<>(null);

    public static long lastPillarsSyncTime = 0L;
    private static final long PILLARS_SYNC_COOLDOWN_MS = 5000L;

    private static final ConfigWarmupState CONFIG_WARMUP_STATE = new ConfigWarmupState();

    private ConfigScreenDataManager() {}

    static final class ConfigWarmupState {
        private final AtomicBoolean running = new AtomicBoolean();
        private volatile boolean complete;

        boolean tryBegin() {
            return !complete && running.compareAndSet(false, true);
        }

        void finish(boolean succeeded) {
            if (succeeded) {
                complete = true;
            }
            running.set(false);
        }

        boolean isComplete() {
            return complete;
        }
    }

    public static boolean isItemsCached() {
        return CONFIG_WARMUP_STATE.isComplete();
    }

    public static void warmupAsync() {
        if (!CONFIG_WARMUP_STATE.tryBegin()) return;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            boolean succeeded = false;
            try {
                populateStaticItemCache();
                BuildscapeClientConfig.get();
                PresetsConfig.get();
                ConfigThemes.getAllThemes();
                ConfigBackgrounds.refreshCustomBackgrounds();
                succeeded = true;
            } catch (Throwable error) {
                BuildscapeCommon.LOGGER.warn("Failed to warm up the config screen", error);
            } finally {
                CONFIG_WARMUP_STATE.finish(succeeded);
            }
        });
    }

    public static synchronized void populateStaticItemCache() {
        if (itemsCached) return;
        List<Item> items = new ArrayList<>();
        for (Item item : Services.PLATFORM.getAllItems()) {
            if (item != null && item != Items.AIR) {
                items.add(item);
            }
        }
        if (items.isEmpty()) {
            for (int rawId = 1; rawId < 2500; rawId++) {
                Item item = Services.PLATFORM.getItemByRawId(rawId);
                if (item != null && item != Items.AIR) {
                    items.add(item);
                }
            }
        }
        Set<String> modSet = new LinkedHashSet<>();
        modSet.add("minecraft");
        modSet.add("buildscape");
        for (Item item : items) {
            CommonId cid = Services.PLATFORM.getItemId(item);
            if (cid != null && cid.getNamespace() != null && !cid.getNamespace().isEmpty()) {
                modSet.add(cid.getNamespace());
            }
        }
        synchronized (STATIC_AVAILABLE_ITEMS) {
            STATIC_AVAILABLE_ITEMS.clear();
            STATIC_AVAILABLE_ITEMS.addAll(items);
            STATIC_AVAILABLE_MOD_NAMESPACES.clear();
            STATIC_AVAILABLE_MOD_NAMESPACES.addAll(modSet);
            itemsCached = true;
        }
    }

    public static synchronized void populateStaticTagCache() {
        if (!itemsCached) populateStaticItemCache();
        if (tagsCached || emptyTagScan) return;
        Map<String, Integer> counts = new HashMap<>();
        List<String> holderTags = new ArrayList<>();
        synchronized (STATIC_AVAILABLE_ITEMS) {
            for (Item item : STATIC_AVAILABLE_ITEMS) {
                try {
                    item.builtInRegistryHolder().tags().forEach(tagKey -> {
                        String id = "#" + tagKey.location();
                        holderTags.add(id);
                        counts.put(id, counts.getOrDefault(id, 0) + 1);
                    });
                } catch (Exception ignored) {}
            }
        }
        List<String> tags = mergeDiscoveredTags(Services.PLATFORM.getAllItemTagIds(), holderTags);
        synchronized (STATIC_ALL_REGISTERED_TAGS) {
            STATIC_ALL_REGISTERED_TAGS.clear();
            STATIC_ALL_REGISTERED_TAGS.addAll(tags);
            STATIC_TAG_ITEM_COUNTS.clear();
            STATIC_TAG_ITEM_COUNTS.putAll(counts);
            tagsCached = shouldCacheTagDiscovery(tags);
            emptyTagScan = !tagsCached;
        }
    }

    public static void cacheAvailableItems(BuildScapeConfigScreen s) {
        if (!itemsCached) {
            warmupAsync();
            return;
        }
        if (s.availableItems.isEmpty() && !STATIC_AVAILABLE_ITEMS.isEmpty()) {
            synchronized (STATIC_AVAILABLE_ITEMS) {
                s.availableItems.clear();
                s.availableItems.addAll(STATIC_AVAILABLE_ITEMS);
                s.availableModNamespaces.clear();
                s.availableModNamespaces.addAll(STATIC_AVAILABLE_MOD_NAMESPACES);
            }
        }
    }

    public static void rebuildActiveItemsCache(BuildScapeConfigScreen s) {
        s.cachedActiveItems.clear();
        s.cachedActiveTags.clear();
        PillarParticleConfig cfg = PillarParticleConfig.get();
        for (String id : cfg.items) {
            if (id == null) continue;
            if (id.startsWith("#")) {
                s.cachedActiveTags.add(id);
            } else {
                CommonId cid = CommonId.tryParse(id);
                if (cid != null) {
                    Item item = Services.PLATFORM.getItem(cid);
                    if (item != null && item != Items.AIR) {
                        s.cachedActiveItems.add(item);
                    }
                }
            }
        }
    }

    public static void resetTagCacheIfLevelChanged(BuildScapeConfigScreen s, net.minecraft.world.level.Level level) {
        if (cachedTagLevel.get() != level) {
            cachedTagLevel = new java.lang.ref.WeakReference<>(level);
            synchronized (STATIC_ALL_REGISTERED_TAGS) {
                tagsCached = false;
                emptyTagScan = false;
                STATIC_ALL_REGISTERED_TAGS.clear();
                STATIC_TAG_ITEM_COUNTS.clear();
            }
            s.allRegisteredTags.clear();
            s.tagItemCounts.clear();
            refreshTagNamespaces(s);
            s.tagsListDirty = true;
            s.inventoryTagsDirty = true;
        }
    }

    public static void loadRegisteredTags(BuildScapeConfigScreen s) {
        if (tagsCached) {
            if (s.allRegisteredTags.isEmpty()) {
                synchronized (STATIC_ALL_REGISTERED_TAGS) {
                    s.allRegisteredTags.clear();
                    s.allRegisteredTags.addAll(STATIC_ALL_REGISTERED_TAGS);
                    s.tagItemCounts.clear();
                    s.tagItemCounts.putAll(STATIC_TAG_ITEM_COUNTS);
                    refreshTagNamespaces(s);
                }
            }
            return;
        }
        populateStaticTagCache();
        if (tagsCached) {
            loadRegisteredTags(s);
        }
    }

    public static void refreshTagNamespaces(BuildScapeConfigScreen s) {
        s.availableTagNamespaces.clear();
        s.availableTagNamespaces.addAll(discoverNamespaces(s.allRegisteredTags));
        if (s.tagSearchNamespaceIndex >= s.availableTagNamespaces.size()) {
            s.tagSearchNamespaceIndex = -1;
        }
    }

    public static List<Item> getPlayerInventoryItems(BuildScapeConfigScreen s) {
        if (s.cachedInventoryItems.isEmpty()) {
            refreshInventoryItemsCache(s);
        }
        return s.cachedInventoryItems;
    }

    public static void refreshInventoryItemsCache(BuildScapeConfigScreen s) {
        s.cachedInventoryItems.clear();
        s.inventoryTagsDirty = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            Set<Item> set = new LinkedHashSet<>();
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.getItem() != Items.AIR) {
                    set.add(stack.getItem());
                }
            }
            s.cachedInventoryItems.addAll(set);
        }
    }

    public static List<Item> getFilteredItemsList(BuildScapeConfigScreen s) {
        if (s.itemsListDirty) {
            refreshFilteredItems(s);
            s.itemsListDirty = false;
        }
        return s.cachedFilteredItems;
    }

    private static void refreshFilteredItems(BuildScapeConfigScreen s) {
        s.cachedFilteredItems.clear();
        switch (s.itemFilterMode) {
            case 0 -> s.cachedFilteredItems.addAll(s.availableItems);
            case 1 -> {
                refreshInventoryItemsCache(s);
                s.cachedFilteredItems.addAll(s.cachedInventoryItems);
            }
            case 2 -> {
                for (Item item : s.availableItems) {
                    if (s.cachedActiveItems.contains(item)) {
                        s.cachedFilteredItems.add(item);
                    }
                }
            }
        }
        String selectedNamespace = s.itemSearchNamespaceIndex >= 0 && s.itemSearchNamespaceIndex < s.availableModNamespaces.size()
                ? s.availableModNamespaces.get(s.itemSearchNamespaceIndex) : null;
        String query = normalizeSearchText(s.itemSearchFilter);
        s.cachedFilteredItems.removeIf(item -> {
            CommonId id = Services.PLATFORM.getItemId(item);
            if (id == null || selectedNamespace != null && !selectedNamespace.equalsIgnoreCase(id.getNamespace())) {
                return true;
            }
            if (query.isEmpty() || normalizeSearchText(id.toString()).contains(query)) return false;
            ItemStack stack = s.itemStackCache.computeIfAbsent(item,
                    i -> Services.PLATFORM.areItemComponentsBound(i) ? new ItemStack(i) : null);
            // Without a stack there is no display name, so only the ID match above applies.
            return stack == null || !normalizeSearchText(stack.getHoverName().getString()).contains(query);
        });
    }

    private static Set<String> getInventoryTagsSet(BuildScapeConfigScreen s) {
        if (!s.inventoryTagsDirty && !s.cachedInventoryTags.isEmpty()) {
            return s.cachedInventoryTags;
        }
        s.cachedInventoryTags.clear();
        for (Item item : getPlayerInventoryItems(s)) {
            try {
                item.builtInRegistryHolder().tags().forEach(tk -> s.cachedInventoryTags.add("#" + tk.location().toString()));
            } catch (Exception ignored) {}
        }
        s.inventoryTagsDirty = false;
        return s.cachedInventoryTags;
    }

    public static List<String> getFilteredTagsList(BuildScapeConfigScreen s) {
        if (tagsCached && s.allRegisteredTags.isEmpty()) {
            synchronized (STATIC_ALL_REGISTERED_TAGS) {
                s.allRegisteredTags.clear();
                s.allRegisteredTags.addAll(STATIC_ALL_REGISTERED_TAGS);
                s.tagItemCounts.clear();
                s.tagItemCounts.putAll(STATIC_TAG_ITEM_COUNTS);
            }
            refreshTagNamespaces(s);
        }
        if (!tagsCached) {
            loadRegisteredTags(s);
        }
        if (!s.tagsListDirty) {
            return s.cachedFilteredTags;
        }
        s.cachedFilteredTags.clear();
        PillarParticleConfig cfg = PillarParticleConfig.get();

        Set<String> invTagSet = (s.tagFilterMode == 1) ? getInventoryTagsSet(s) : null;
        String selectedNamespace = s.tagSearchNamespaceIndex >= 0 && s.tagSearchNamespaceIndex < s.availableTagNamespaces.size()
                ? s.availableTagNamespaces.get(s.tagSearchNamespaceIndex) : null;

        for (String tagId : s.allRegisteredTags) {
            String normalizedTag = tagId.startsWith("#") ? tagId.substring(1) : tagId;
            if (selectedNamespace != null && !normalizedTag.regionMatches(true, 0, selectedNamespace + ":", 0, selectedNamespace.length() + 1)) {
                continue;
            }
            if (!matchesConfigSearch(tagId, normalizedTag, s.tagSearchFilter)) {
                continue;
            }
            switch (s.tagFilterMode) {
                case 0 -> s.cachedFilteredTags.add(tagId);
                case 1 -> {
                    if (invTagSet != null && invTagSet.contains(tagId)) {
                        s.cachedFilteredTags.add(tagId);
                    }
                }
                case 2 -> {
                    if (cfg.items.contains(tagId)) {
                        s.cachedFilteredTags.add(tagId);
                    }
                }
            }
        }
        s.tagsListDirty = false;
        return s.cachedFilteredTags;
    }

    public static ItemStack getItemStackFromId(BuildScapeConfigScreen s, String idStr) {
        if (idStr == null || idStr.isEmpty() || idStr.startsWith("#")) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = s.stringToStackCache.computeIfAbsent(idStr, str -> {
            CommonId cid = CommonId.tryParse(str);
            if (cid != null) {
                Item item = Services.PLATFORM.getItem(cid);
                if (item != null && item != Items.AIR && Services.PLATFORM.areItemComponentsBound(item)) {
                    return new ItemStack(item);
                }
            }
            return null;
        });
        return stack != null ? stack : ItemStack.EMPTY;
    }

    public static void syncPillars() {
        syncPillars(false);
    }

    public static void syncPillars(boolean force) {
        // No player means no connection (title screen), where sending a packet crashes on Forge.
        if (Services.PLATFORM.getClientPlayer() == null) return;
        long now = System.currentTimeMillis();
        if (now - lastPillarsSyncTime < PILLARS_SYNC_COOLDOWN_MS) {
            return;
        }
        lastPillarsSyncTime = now;
        PacketFactory.sendToServer(new RequestPillarIdsPacket(force));
    }

    public static boolean matchesConfigSearch(String id, String displayName, String query) {
        String normalizedQuery = normalizeSearchText(query);
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        String normalizedId = normalizeSearchText(id);
        String normalizedName = normalizeSearchText(displayName);
        return normalizedId.contains(normalizedQuery) || normalizedName.contains(normalizedQuery);
    }

    private static String normalizeSearchText(String value) {
        return value == null ? "" : SEARCH_WHITESPACE.matcher(value.trim().toLowerCase(Locale.ROOT)
                .replace('_', ' ').replace('-', ' ')).replaceAll(" ");
    }

    public static List<String> discoverNamespaces(Collection<String> identifiers) {
        Set<String> namespaces = new TreeSet<>();
        if (identifiers == null) {
            return new ArrayList<>();
        }
        for (String identifier : identifiers) {
            if (identifier == null) continue;
            String normalizedIdentifier = identifier.startsWith("#") ? identifier.substring(1) : identifier;
            int separator = normalizedIdentifier.indexOf(':');
            if (separator > 0 && separator < normalizedIdentifier.length() - 1) {
                namespaces.add(normalizedIdentifier.substring(0, separator).toLowerCase(Locale.ROOT));
            }
        }
        return new ArrayList<>(namespaces);
    }

    public static String capitalize(String str) {
        if (str == null || str.isEmpty()) return "";
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }
}
