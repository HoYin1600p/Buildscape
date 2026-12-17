package com.kingodogo.buildscape.rewards;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.SyncPlayerUnlocksPacket;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages server-side and client-side DGA Code unlocks, DEV-only access, and a local fallback cache.
 * The cache carries a per-install checksum that only detects corrupted or copied cache files; it is not tamper-proof.
 */
public final class PlayerUnlockManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CACHE_FILE_NAME = "rewards_unlocks_cache.json";
    private static final String CACHE_KEY_FILE_NAME = "rewards_unlocks_cache.key";
    private static volatile byte[] cacheKey;

    private static final Map<UUID, PlayerUnlockState> SERVER_STATES = new ConcurrentHashMap<>();
    private static final Object CACHE_LOCK = new Object();
    private static volatile PlayerUnlockState clientState = PlayerUnlockState.EMPTY;

    public static final class PlayerUnlockState {
        public static final PlayerUnlockState EMPTY = new PlayerUnlockState(Set.of(), Set.of(), false, 0L);

        private final Set<String> unlocks;
        private final Set<String> devUnlocks;
        private final boolean isDev;
        private final long updatedAt;

        public PlayerUnlockState(Set<String> unlocks, Set<String> devUnlocks, boolean isDev, long updatedAt) {
            this.unlocks = Collections.unmodifiableSet(normalizeSet(unlocks));
            this.devUnlocks = Collections.unmodifiableSet(normalizeSet(devUnlocks));
            this.isDev = isDev;
            this.updatedAt = updatedAt;
        }

        public Set<String> getUnlocks() {
            return unlocks;
        }

        public Set<String> getDevUnlocks() {
            return devUnlocks;
        }

        public boolean isDev() {
            return isDev;
        }

        public long getUpdatedAt() {
            return updatedAt;
        }

        public boolean hasAllUnlockTag() {
            return devUnlocks.contains("all") || devUnlocks.contains("*")
                    || unlocks.contains("all") || unlocks.contains("*");
        }

        public boolean hasUnlock(String unlockId) {
            if (unlockId == null) return false;
            if (hasAllUnlockTag()) return true;
            String key = unlockId.trim().toLowerCase(Locale.ROOT);
            return unlocks.contains(key) || devUnlocks.contains(key);
        }

        public boolean hasDevUnlock(String unlockId, UUID uuid) {
            if (RewardRegistry.isCoreDev(uuid)) {
                return true;
            }
            if (!isDev) return false;
            if (unlockId == null || hasAllUnlockTag()) return true;
            String key = unlockId.trim().toLowerCase(Locale.ROOT);
            return devUnlocks.isEmpty() || devUnlocks.contains(key);
        }
    }

    private PlayerUnlockManager() {}

    public static PlayerUnlockState getClientState() {
        return clientState;
    }

    public static void updateClientState(Set<String> unlocks, Set<String> devUnlocks, boolean isDev) {
        PlayerUnlockState prev = clientState;
        PlayerUnlockState next = new PlayerUnlockState(unlocks, devUnlocks, isDev, System.currentTimeMillis());
        clientState = next;
        if (prev.isDev() != next.isDev()
                || !prev.getUnlocks().equals(next.getUnlocks())
                || !prev.getDevUnlocks().equals(next.getDevUnlocks())) {
            invalidateCreativeTabsCache();
        }
    }

    public static void clearClientState() {
        boolean hadState = clientState != PlayerUnlockState.EMPTY;
        clientState = PlayerUnlockState.EMPTY;
        if (hadState) {
            invalidateCreativeTabsCache();
        }
    }

    public static void invalidateCreativeTabsCache() {
        if (!Services.PLATFORM.isClient()) return;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null) return;
            mc.execute(() -> {
                try {
                    // Compiled path first: CACHED_PARAMETERS has an obfuscated name in intermediary/SRG runtimes.
                    if (Services.PLATFORM.invalidateCreativeTabsCache()) return;
                } catch (Throwable t) {
                    BuildscapeCommon.LOGGER.debug("Buildscape: creative tab refresh failed", t);
                }
                try {
                    Class<?> tabsClass = Class.forName("net.minecraft.world.item.CreativeModeTabs");
                    java.lang.reflect.Field f = tabsClass.getDeclaredField("CACHED_PARAMETERS");
                    f.setAccessible(true);
                    f.set(null, null);
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public static boolean clientHasDevAccess() {
        UUID clientUuid = parseUuid(Services.PLATFORM.getCurrentUserUuid());
        if (RewardRegistry.isCoreDev(clientUuid)) {
            return true;
        }
        return clientState.isDev() || !clientState.getDevUnlocks().isEmpty();
    }

    private static boolean clientHasDevAccessFor(RewardDefinition def) {
        UUID clientUuid = parseUuid(Services.PLATFORM.getCurrentUserUuid());
        return clientState.hasDevUnlock(def.unlockId(), clientUuid);
    }

    public static boolean clientCanAccess(RewardDefinition def) {
        if (def == null) return true;
        if (def.devOnly()) {
            return clientHasDevAccessFor(def);
        }
        return clientState.hasUnlock(def.unlockId());
    }

    public static boolean clientCanAccessItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        return clientCanAccess(RewardRegistry.getByItemStack(stack));
    }

    public static boolean clientCanAccessItemId(String rawId) {
        if (rawId == null || rawId.isBlank()) return true;
        String full = rawId.contains(":") ? rawId : "buildscape:" + rawId;
        RewardDefinition def = RewardRegistry.getByItemId(com.kingodogo.buildscape.util.CommonId.tryParse(full));
        return clientCanAccess(def);
    }

    public static PlayerUnlockState getServerState(UUID uuid) {
        if (uuid == null) return PlayerUnlockState.EMPTY;
        PlayerUnlockState cached = SERVER_STATES.get(uuid);
        if (cached != null) {
            return cached;
        }
        PlayerUnlockState disk = loadSignedCacheEntry(uuid);
        if (disk != null) {
            PlayerUnlockState raced = SERVER_STATES.putIfAbsent(uuid, disk);
            return raced != null ? raced : disk;
        }
        // Remember the miss so per-tick callers do not re-read the cache file; the async API refresh replaces it.
        SERVER_STATES.putIfAbsent(uuid, PlayerUnlockState.EMPTY);
        return PlayerUnlockState.EMPTY;
    }

    /** Drops a player's in-memory server state when they leave the server. */
    public static void onServerPlayerLeave(UUID uuid) {
        if (uuid != null) {
            SERVER_STATES.remove(uuid);
        }
    }

    public static void refreshServerPlayerAsync(ServerPlayer player) {
        refreshServerPlayerAsync(player, true);
    }

    public static void refreshServerPlayerAsync(ServerPlayer player, boolean sendInitialCache) {
        if (player == null) return;
        UUID uuid = player.getUUID();
        String username = Services.PLATFORM.getPlayerProfileName(player);
        MinecraftServer server = Services.PLATFORM.getServer(player);

        // Immediately push cached/disk state on join so recipes work right away
        if (sendInitialCache) {
            PlayerUnlockState initial = getServerState(uuid);
            if (initial != PlayerUnlockState.EMPTY || RewardRegistry.isCoreDev(uuid)) {
                PacketFactory.sendToPlayer(player, new SyncPlayerUnlocksPacket(
                        initial.getUnlocks(),
                        initial.getDevUnlocks(),
                        initial.isDev() || RewardRegistry.isCoreDev(uuid)
                ));
            }
        }

        RewardApiClient.getInstance().fetchUnlocks(uuid, username).thenAccept(result -> {
            if (result == null || !result.ok()) {
                return;
            }
            if (result.catalog() != null && RewardRegistry.applyRemoteCatalog(result.catalog())) {
                invalidateCreativeTabsCache();
            }
            boolean isDev = result.isDev() || RewardRegistry.isCoreDev(uuid);
            PlayerUnlockState updated = new PlayerUnlockState(
                    result.unlocks(),
                    result.devUnlocks(),
                    isDev,
                    System.currentTimeMillis()
            );
            SERVER_STATES.put(uuid, updated);
            saveSignedCacheEntry(uuid, updated);

            if (server != null && server.isRunning()) {
                server.execute(() -> {
                    ServerPlayer live = server.getPlayerList().getPlayer(uuid);
                    if (live != null) {
                        PacketFactory.sendToPlayer(live, new SyncPlayerUnlocksPacket(
                                updated.getUnlocks(),
                                updated.getDevUnlocks(),
                                updated.isDev()
                        ));
                    }
                });
            }
        });
    }

    public static boolean canCraftItem(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        RewardDefinition def = RewardRegistry.getByItemStack(stack);
        if (def == null) {
            return true;
        }
        if (player == null) {
            return false;
        }
        UUID uuid = player.getUUID();
        Level level = Services.PLATFORM.getEntityLevel(player);
        PlayerUnlockState state = (level != null && level.isClientSide()) ? clientState : getServerState(uuid);

        if (def.devOnly()) {
            return state.hasDevUnlock(def.unlockId(), uuid);
        }
        return state.hasUnlock(def.unlockId());
    }

    public static boolean canHoldOrPlaceDevItem(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        RewardDefinition def = RewardRegistry.getByItemStack(stack);
        if (def == null || !def.devOnly()) {
            return true;
        }
        if (player == null) {
            return false;
        }
        UUID uuid = player.getUUID();
        Level level = Services.PLATFORM.getEntityLevel(player);
        PlayerUnlockState state = (level != null && level.isClientSide()) ? clientState : getServerState(uuid);
        return state.hasDevUnlock(def.unlockId(), uuid);
    }

    public static boolean canPlaceDevBlock(Player player, net.minecraft.world.level.block.Block block) {
        if (block == null) return true;
        RewardDefinition def = RewardRegistry.getByBlock(block);
        if (def == null || !def.devOnly()) {
            return true;
        }
        if (player == null) {
            return false;
        }
        UUID uuid = player.getUUID();
        Level level = Services.PLATFORM.getEntityLevel(player);
        PlayerUnlockState state = (level != null && level.isClientSide()) ? clientState : getServerState(uuid);
        return state.hasDevUnlock(def.unlockId(), uuid);
    }

    public static UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            String clean = raw.trim().replace("-", "");
            if (clean.length() != 32) return UUID.fromString(raw.trim());
            return UUID.fromString(clean.substring(0, 8) + "-"
                    + clean.substring(8, 12) + "-"
                    + clean.substring(12, 16) + "-"
                    + clean.substring(16, 20) + "-"
                    + clean.substring(20));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static Set<String> normalizeSet(Set<String> input) {
        Set<String> out = new LinkedHashSet<>();
        if (input != null) {
            for (String s : input) {
                if (s != null && !s.isBlank()) {
                    out.add(s.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return out;
    }

    private static Path getCacheFile() {
        return Services.PLATFORM.getConfigDir().resolve("buildscape").resolve(CACHE_FILE_NAME);
    }

    private static PlayerUnlockState loadSignedCacheEntry(UUID uuid) {
        synchronized (CACHE_LOCK) {
            try {
                Path file = getCacheFile();
                if (!Files.exists(file)) return null;
                String raw = Files.readString(file, StandardCharsets.UTF_8);
                JsonElement parsed = JsonParser.parseString(raw);
                if (!parsed.isJsonObject()) return null;
                JsonObject root = parsed.getAsJsonObject();
                String key = uuid.toString().toLowerCase(Locale.ROOT);
                if (!root.has(key) || !root.get(key).isJsonObject()) return null;
                JsonObject entry = root.getAsJsonObject(key);

                List<String> unlocks = readStringArray(entry, "unlocks");
                List<String> devUnlocks = readStringArray(entry, "devUnlocks");
                boolean isDev = entry.has("isDev") && entry.get("isDev").getAsBoolean();
                long updatedAt = entry.has("updatedAt") ? entry.get("updatedAt").getAsLong() : 0L;
                String sig = entry.has("sig") ? entry.get("sig").getAsString() : "";

                String expectedSig = computeSignature(key, unlocks, devUnlocks, isDev, updatedAt);
                if (!MessageDigest.isEqual(sig.getBytes(StandardCharsets.UTF_8), expectedSig.getBytes(StandardCharsets.UTF_8))) {
                    BuildscapeCommon.LOGGER.warn("Ignoring DGA unlocks cache entry that failed its checksum for {}", key);
                    return null;
                }

                return new PlayerUnlockState(new LinkedHashSet<>(unlocks), new LinkedHashSet<>(devUnlocks), isDev, updatedAt);
            } catch (Exception e) {
                BuildscapeCommon.LOGGER.debug("Failed to read DGA unlocks cache: {}", e.getMessage());
                return null;
            }
        }
    }

    private static void saveSignedCacheEntry(UUID uuid, PlayerUnlockState state) {
        synchronized (CACHE_LOCK) {
            try {
                Path file = getCacheFile();
                Files.createDirectories(file.getParent());
                JsonObject root = new JsonObject();
                if (Files.exists(file)) {
                    try {
                        JsonElement existing = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                        if (existing.isJsonObject()) {
                            root = existing.getAsJsonObject();
                        }
                    } catch (Exception ignored) {
                    }
                }

                String key = uuid.toString().toLowerCase(Locale.ROOT);
                List<String> unlocks = new ArrayList<>(state.getUnlocks());
                List<String> devUnlocks = new ArrayList<>(state.getDevUnlocks());
                Collections.sort(unlocks);
                Collections.sort(devUnlocks);

                JsonObject entry = new JsonObject();
                entry.add("unlocks", toJsonArray(unlocks));
                entry.add("devUnlocks", toJsonArray(devUnlocks));
                entry.addProperty("isDev", state.isDev());
                entry.addProperty("updatedAt", state.getUpdatedAt());
                entry.addProperty("sig", computeSignature(key, unlocks, devUnlocks, state.isDev(), state.getUpdatedAt()));
                root.add(key, entry);

                Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
            } catch (Exception e) {
                BuildscapeCommon.LOGGER.debug("Failed to write DGA unlocks cache: {}", e.getMessage());
            }
        }
    }

    /**
     * Per-install random key, generated on first use and stored next to the cache file. A missing or corrupt
     * key file is regenerated (older cache entries then fail the checksum and are ignored).
     */
    private static byte[] getCacheKey() {
        byte[] key = cacheKey;
        if (key != null) return key;
        synchronized (CACHE_LOCK) {
            if (cacheKey != null) return cacheKey;
            Path keyFile = getCacheFile().resolveSibling(CACHE_KEY_FILE_NAME);
            byte[] loaded = null;
            try {
                if (Files.exists(keyFile)) {
                    byte[] decoded = Base64.getDecoder().decode(Files.readString(keyFile, StandardCharsets.UTF_8).trim());
                    if (decoded.length == 32) loaded = decoded;
                }
            } catch (Exception ignored) {
            }
            if (loaded == null) {
                loaded = new byte[32];
                new SecureRandom().nextBytes(loaded);
                try {
                    Files.createDirectories(keyFile.getParent());
                    Files.writeString(keyFile, Base64.getEncoder().encodeToString(loaded), StandardCharsets.UTF_8);
                } catch (Exception e) {
                    BuildscapeCommon.LOGGER.debug("Failed to write DGA unlocks cache key: {}", e.getMessage());
                }
            }
            cacheKey = loaded;
            return loaded;
        }
    }

    private static String computeSignature(String uuid, List<String> unlocks, List<String> devUnlocks, boolean isDev, long updatedAt) throws Exception {
        String payload = uuid + "|" + String.join(",", unlocks) + "|" + String.join(",", devUnlocks) + "|" + isDev + "|" + updatedAt;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(getCacheKey(), "HmacSHA256"));
        byte[] bytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b));
        }
        return sb.toString();
    }

    private static List<String> readStringArray(JsonObject obj, String key) {
        List<String> list = new ArrayList<>();
        if (!obj.has(key) || !obj.get(key).isJsonArray()) return list;
        for (JsonElement el : obj.getAsJsonArray(key)) {
            if (el.isJsonPrimitive()) {
                list.add(el.getAsString());
            }
        }
        return list;
    }

    private static JsonArray toJsonArray(List<String> values) {
        JsonArray arr = new JsonArray();
        for (String v : values) {
            arr.add(v);
        }
        return arr;
    }
}
