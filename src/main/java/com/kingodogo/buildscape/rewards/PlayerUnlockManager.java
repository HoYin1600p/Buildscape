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
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Manages server-side and client-side DGA Code unlocks, DEV-only access, and a local fallback cache.
 * The cache carries a per-install checksum that only detects corrupted or copied cache files; it is not tamper-proof.
 * Clients keep their own copy of their account's normal unlocks (rewards_client_unlocks_cache.json); a server that
 * cannot reach the API and has no record of a player uses that copy, unverified and never for DEV access.
 * A normal reward is refused only when the rewards API has answered for the player in this session without it; while
 * the API is down or has not answered, the server does not block normal rewards and the client shows its own cached
 * unlocks. DEV gating does not depend on this.
 */
public final class PlayerUnlockManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CACHE_FILE_NAME = "rewards_unlocks_cache.json";
    private static final String CACHE_KEY_FILE_NAME = "rewards_unlocks_cache.key";
    /** The client's own copy of its account unlocks; a separate file so it never mixes with a server cache. */
    private static final String CLIENT_CACHE_FILE_NAME = "rewards_client_unlocks_cache.json";
    private static final String CLIENT_SIGNATURE_PREFIX = "client:";
    private static final long API_RETRY_DELAY_MINUTES = 5L;
    /** Created once the one-time legacy re-signing pass has run; legacy signatures are refused afterwards. */
    private static final String CACHE_MIGRATED_FILE_NAME = "rewards_unlocks_cache.migrated";
    /**
     * Static key that signed server cache entries before the per-install key (4.1.x). Entries that still carry
     * it are accepted exactly once, in a single pass that re-signs them with the per-install key (see
     * {@link #migrateLegacyEntries}); after that pass a legacy signature is just a failed checksum.
     */
    private static final byte[] LEGACY_CACHE_HMAC_KEY =
            "buildscape:rewards_unlocks:v1:integrity".getBytes(StandardCharsets.UTF_8);
    /** How long a lookup for a UUID that is not online (fake player, offline UUID) is remembered. */
    private static final long OFFLINE_LOOKUP_TTL_MS = 30_000L;
    private static final int OFFLINE_LOOKUP_MAX = 256;
    private static final Map<UUID, OfflineLookup> OFFLINE_LOOKUPS = new ConcurrentHashMap<>();

    private record OfflineLookup(PlayerUnlockState state, long expiresAtMs) {}
    private static volatile byte[] cacheKey;
    /** False while {@link #cacheKey} exists only in memory; nothing signed with such a key may reach disk. */
    private static volatile boolean cacheKeyPersisted;

    @FunctionalInterface
    interface KeyWriter {
        void write(Path keyFile, byte[] data) throws java.io.IOException;
    }

    /** Test hook: replaced to simulate a file system that refuses the key file. */
    static KeyWriter keyWriter = com.kingodogo.buildscape.core.io.AtomicFiles::write;

    private static final Map<UUID, PlayerUnlockState> SERVER_STATES = new ConcurrentHashMap<>();
    /** Players asked to report their client cache because the API failed and this server has no record of them. */
    private static final Set<UUID> AWAITING_CLIENT_REPORT = ConcurrentHashMap.newKeySet();
    /** Pending API retry per player, keyed to the token of the failed fetch that scheduled it. */
    private static final Map<UUID, Long> API_RETRY_SCHEDULED = new ConcurrentHashMap<>();
    /** Ties each async API callback to the fetch (and so the connection) that started it. */
    private static final FetchGenerations FETCH_GENERATIONS = new FetchGenerations();
    private static final Object CACHE_LOCK = new Object();
    private static final long VERSION_CHECK_INTERVAL_MS = 20_000L;
    private static volatile PlayerUnlockState clientState = PlayerUnlockState.EMPTY;
    /** The last rewards-API stateVersion this client knows. */
    private static final StateVersionTracker STATE_VERSION = new StateVersionTracker();
    private static volatile long lastVersionCheckMs;
    private static final java.util.concurrent.atomic.AtomicBoolean VERSION_CHECK_IN_FLIGHT =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    private static final AtomicBoolean POLL_REFRESH_IN_FLIGHT = new AtomicBoolean(false);
    private static final long POLL_REFRESH_TIMEOUT_SECONDS = 60;

    public static final class PlayerUnlockState {
        public static final PlayerUnlockState EMPTY = new PlayerUnlockState(Set.of(), Set.of(), false, 0L);

        private final Set<String> unlocks;
        private final Set<String> devUnlocks;
        private final boolean isDev;
        private final long updatedAt;
        private final boolean clientReported;
        private final boolean apiVerified;
        private final boolean refused;

        public PlayerUnlockState(Set<String> unlocks, Set<String> devUnlocks, boolean isDev, long updatedAt) {
            this(unlocks, devUnlocks, isDev, updatedAt, false, false);
        }

        private PlayerUnlockState(Set<String> unlocks, Set<String> devUnlocks, boolean isDev, long updatedAt,
                                  boolean clientReported, boolean apiVerified) {
            this(unlocks, devUnlocks, isDev, updatedAt, clientReported, apiVerified, false);
        }

        private PlayerUnlockState(Set<String> unlocks, Set<String> devUnlocks, boolean isDev, long updatedAt,
                                  boolean clientReported, boolean apiVerified, boolean refused) {
            this.unlocks = Collections.unmodifiableSet(normalizeSet(unlocks));
            this.devUnlocks = Collections.unmodifiableSet(normalizeSet(devUnlocks));
            this.isDev = isDev;
            this.updatedAt = updatedAt;
            this.clientReported = clientReported;
            this.apiVerified = apiVerified;
            this.refused = refused;
        }

        /** State taken from a rewards-API answer received in this session. */
        public static PlayerUnlockState fromApi(Set<String> unlocks, Set<String> devUnlocks, boolean isDev,
                                                long updatedAt) {
            return new PlayerUnlockState(unlocks, devUnlocks, isDev, updatedAt, false, true);
        }

        /**
         * Unverified state taken from the client's local cache while the API is unreachable. It carries normal
         * reward unlocks only, never isDev or devUnlocks. Like any state without an API answer it is
         * {@link #isClientReported() client-reported}, so {@link #hasDevUnlock} still lets a core-dev UUID through,
         * the same offline fallback a core dev gets when there is no state at all.
         */
        public static PlayerUnlockState fromClientReport(Collection<String> unlocks, long updatedAt) {
            return new PlayerUnlockState(namedUnlocksOnly(unlocks), Set.of(), false, updatedAt, true, false);
        }

        /** Wildcards would unlock rewards the player never claimed; only named unlocks carry over. */
        private static Set<String> namedUnlocksOnly(Collection<String> unlocks) {
            Set<String> kept = new LinkedHashSet<>();
            if (unlocks != null) {
                for (String id : unlocks) {
                    if (id != null && !"all".equalsIgnoreCase(id.trim()) && !"*".equals(id.trim())) {
                        kept.add(id);
                    }
                }
            }
            return kept;
        }

        /**
         * True when this state was not built from a rewards-API answer or this server's own cache: a client report
         * on the server, or on the client any state built while the server had no API answer for it.
         */
        public boolean isClientReported() {
            return clientReported;
        }

        /** True when this state comes from a rewards-API answer received in this session. */
        public boolean isApiVerified() {
            return apiVerified;
        }

        /**
         * This state after a positive API refusal: no normal unlocks, verified and never client-reported, so a later
         * client report cannot replace it. isDev and devUnlocks are kept for DEV-only rewards ({@link #hasDevUnlock}),
         * but no longer satisfy normal rewards ({@link #hasUnlock}). {@code keepCoreDevFallback} keeps the core-dev
         * offline fallback of {@link #hasDevUnlock} (it stores updatedAt 0, which that check accepts).
         */
        PlayerUnlockState refusedByApi(boolean keepCoreDevFallback) {
            return new PlayerUnlockState(Set.of(), devUnlocks, isDev, keepCoreDevFallback ? 0L : updatedAt,
                    false, true, true);
        }

        /** True when this state records an explicit rewards-API refusal. */
        public boolean isRefused() {
            return refused;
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
            String key = unlockId.trim().toLowerCase(Locale.ROOT);
            if (refused) {
                // After an explicit API refusal only normal unlocks count; DEV unlocks and their wildcards do not.
                return unlocks.contains("all") || unlocks.contains("*") || unlocks.contains(key);
            }
            if (hasAllUnlockTag()) return true;
            return unlocks.contains(key) || devUnlocks.contains(key);
        }

        /** True when {@link #hasDevUnlock} lets a core-dev UUID through: no API answer or cache record, or a report. */
        public boolean usesCoreDevFallback() {
            return updatedAt == 0L || clientReported;
        }

        public boolean hasDevUnlock(String unlockId, UUID uuid) {
            if (usesCoreDevFallback() && RewardRegistry.isCoreDev(uuid)) {
                return true;
            }
            if (!isDev) return false;
            if (unlockId == null) return true;
            if (hasAllUnlockTag()) return true;
            String key = unlockId.trim().toLowerCase(Locale.ROOT);
            return devUnlocks.contains(key) || unlocks.contains(key);
        }
    }

    private PlayerUnlockManager() {}

    public static PlayerUnlockState getClientState() {
        return clientState;
    }

    public static void noteRemoteStateVersion(String version) {
        STATE_VERSION.note(version);
    }

    /**
     * Records {@code version} only when none is known yet, so an older answer never replaces a newer one. The check
     * and the write hold the same lock as {@link #noteRemoteStateVersion}, so a concurrent newer write is not lost.
     */
    public static void noteRemoteStateVersionIfUnknown(String version) {
        STATE_VERSION.noteIfUnknown(version);
    }

    private static final long UI_VERSION_CHECK_INTERVAL_MS = 2_000L;

    public static void checkForRemoteUpdatesIfStale() {
        checkForRemoteUpdatesWithCooldown(VERSION_CHECK_INTERVAL_MS);
    }

    public static void checkForRemoteUpdatesOnUiOpen() {
        checkForRemoteUpdatesWithCooldown(UI_VERSION_CHECK_INTERVAL_MS);
    }

    /**
     * The logged-in account UUID, or null on a dedicated server (which has no client user and must never touch
     * client classes) or when the lookup is unavailable.
     */
    private static String currentUserUuidOrNull() {
        return currentUserUuidOrNull(Services.PLATFORM::isClient, Services.PLATFORM::hasCurrentUser,
                Services.PLATFORM::getCurrentUserUuid);
    }

    static String currentUserUuidOrNull(java.util.function.BooleanSupplier isClient,
                                        java.util.function.BooleanSupplier hasCurrentUser,
                                        java.util.function.Supplier<String> currentUserUuid) {
        try {
            if (!isClient.getAsBoolean() || !hasCurrentUser.getAsBoolean()) return null;
            return currentUserUuid.get();
        } catch (Throwable t) {
            BuildscapeCommon.LOGGER.debug("Client user lookup unavailable: {}", t.toString());
            return null;
        }
    }

    /**
     * Records the rewards stateVersion only when {@code uuid} is this physical client's own account. On a dedicated
     * server, or when the client lookup fails, nothing is recorded and nothing is thrown, so the verified server
     * state that follows is always stored.
     */
    static void noteRemoteStateVersionForLocalUser(UUID uuid, String stateVersion,
                                                   java.util.function.BooleanSupplier isClient,
                                                   java.util.function.BooleanSupplier hasCurrentUser,
                                                   java.util.function.Supplier<String> currentUserUuid) {
        try {
            String account = currentUserUuidOrNull(isClient, hasCurrentUser, currentUserUuid);
            // Older versions report the session UUID without dashes.
            if (uuid != null && uuid.equals(parseUuid(account))) {
                noteRemoteStateVersion(stateVersion);
            }
        } catch (Throwable t) {
            BuildscapeCommon.LOGGER.warn("Could not record the rewards state version for {}: {}", uuid, t.toString());
        }
    }

    /** Stores the API-verified state for a connected player; never depends on any client-side lookup. */
    static void storeVerifiedServerState(UUID uuid, PlayerUnlockState verified) {
        SERVER_STATES.put(uuid, verified);
        AWAITING_CLIENT_REPORT.remove(uuid);
    }

    private static void checkForRemoteUpdatesWithCooldown(long intervalMs) {
        if (currentUserUuidOrNull() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastVersionCheckMs < intervalMs) {
            return;
        }
        if (!VERSION_CHECK_IN_FLIGHT.compareAndSet(false, true)) {
            return;
        }
        lastVersionCheckMs = now;
        RewardApiClient.getInstance().fetchStateVersion().whenComplete((remoteVersion, ex) -> {
            try {
                if (ex == null && remoteVersion != null && !remoteVersion.isBlank()) {
                    String trimmed = remoteVersion.trim();
                    String prev = STATE_VERSION.get();
                    // Only one poll-triggered refresh at a time, so an older slow answer cannot overwrite newer state.
                    if ((prev == null || !prev.equals(trimmed)) && POLL_REFRESH_IN_FLIGHT.compareAndSet(false, true)) {
                        // Remember the new version only once /unlocks succeeded, so a failed refresh is retried
                        // on the next poll. A successful refresh already stores the version the API returned.
                        try {
                            // The timeout makes sure the in-flight flag clears even if the request never answers.
                            RewardClaimService.refreshUnlocksAsync()
                                    .orTimeout(POLL_REFRESH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                                    .whenComplete((outcome, refreshEx) -> {
                                        try {
                                            if (refreshEx == null && outcome != null && outcome.success()) {
                                                String stored = STATE_VERSION.get();
                                                if (stored == null || stored.equals(prev)) {
                                                    noteRemoteStateVersion(trimmed);
                                                }
                                            }
                                        } finally {
                                            POLL_REFRESH_IN_FLIGHT.set(false);
                                        }
                                    });
                        } catch (Throwable startFailed) {
                            POLL_REFRESH_IN_FLIGHT.set(false);
                            throw startFailed;
                        }
                    }
                }
            } finally {
                VERSION_CHECK_IN_FLIGHT.set(false);
            }
        });
    }

    /**
     * Applies unlock state on the client. {@code fromApi} is true when the state comes from a rewards-API answer
     * (this client's own, or one the server just fetched). Otherwise the server has no API answer for the player
     * (API down, unreachable or not answered yet): the state is then marked client-reported, like a client report on
     * the server, and this account's own cached unlocks are added to it, so a player who did unlock a reward keeps
     * it during an outage.
     */
    public static void updateClientState(Set<String> unlocks, Set<String> devUnlocks, boolean isDev, boolean fromApi) {
        PlayerUnlockState prev = clientState;
        long now = System.currentTimeMillis();
        PlayerUnlockState next;
        if (fromApi) {
            next = PlayerUnlockState.fromApi(unlocks, devUnlocks, isDev, now);
        } else {
            Set<String> shown = new LinkedHashSet<>();
            if (unlocks != null) shown.addAll(unlocks);
            UUID account = parseUuid(currentUserUuidOrNull());
            if (account != null) {
                shown.addAll(PlayerUnlockState.namedUnlocksOnly(getClientCachedUnlocks(account)));
            }
            // The packet cannot tell a state from the server's own disk record apart from one with no record, so
            // all of these are client-reported here, and hasDevUnlock lets a core-dev account see every DEV id as
            // allowed. That is display and client-side prediction only: the server decides with its own state.
            next = new PlayerUnlockState(shown, devUnlocks, isDev, now, true, false);
        }
        clientState = next;
        // The core-dev fallback in hasDevUnlock depends on clientReported and updatedAt, so a change there can
        // change which DEV rewards the creative tabs show even when the unlock sets are the same.
        if (prev.isDev() != next.isDev()
                || !prev.getUnlocks().equals(next.getUnlocks())
                || !prev.getDevUnlocks().equals(next.getDevUnlocks())
                || prev.isClientReported() != next.isClientReported()
                || prev.usesCoreDevFallback() != next.usesCoreDevFallback()) {
            invalidateCreativeTabsCache();
        }
    }

    /**
     * Applies unlock state from this client's own rewards-API answer (its claim or refresh) and saves its normal
     * unlocks to the client cache. Never call it with state a server sent: a modified server could then wipe or
     * plant cached unlocks that are later reported to other servers.
     */
    public static void updateClientStateFromApi(UUID ownerUuid, Set<String> unlocks, Set<String> devUnlocks, boolean isDev) {
        updateClientState(unlocks, devUnlocks, isDev, true);
        saveClientCacheFromApi(ownerUuid, unlocks);
    }

    /**
     * Saves the normal unlocks of this client's own rewards-API answer to the client cache under the account UUID,
     * so a server that cannot reach the API can still honour them. {@code ownerUuid} is the UUID the API answered
     * for; nothing is saved unless it is the logged-in account.
     */
    public static void saveClientCacheFromApi(UUID ownerUuid, Set<String> unlocks) {
        UUID account = parseUuid(currentUserUuidOrNull());
        if (account == null || !account.equals(ownerUuid)) return;
        // DEV access is never read back from this cache, so only normal unlocks are stored.
        saveSignedCacheEntry(getClientCacheFile(), CLIENT_SIGNATURE_PREFIX, account,
                new PlayerUnlockState(unlocks, Set.of(), false, System.currentTimeMillis()));
    }

    /**
     * Normal unlocks this client saved for {@code ownerUuid} while the API was reachable, or an empty set when it is
     * not the logged-in account or nothing valid is cached.
     */
    public static Set<String> getClientCachedUnlocks(UUID ownerUuid) {
        UUID account = parseUuid(currentUserUuidOrNull());
        if (account == null || !account.equals(ownerUuid)) return Set.of();
        PlayerUnlockState cached = loadSignedCacheEntry(getClientCacheFile(), CLIENT_SIGNATURE_PREFIX, account);
        return cached == null ? Set.of() : cached.getUnlocks();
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
        // Client-only types live in CreativeTabsCacheClientHandler so dedicated servers never load them here.
        try {
            com.kingodogo.buildscape.client.CreativeTabsCacheClientHandler.invalidate();
        } catch (Throwable ignored) {
        }
    }

    public static boolean clientHasDevAccess() {
        UUID clientUuid = parseUuid(currentUserUuidOrNull());
        if (RewardRegistry.isCoreDev(clientUuid)) {
            return true;
        }
        return clientState.isDev();
    }

    private static boolean clientHasDevAccessFor(RewardDefinition def) {
        UUID clientUuid = parseUuid(currentUserUuidOrNull());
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

    /** Server state without a server context: nothing is remembered for a UUID with no stored state. */
    public static PlayerUnlockState getServerState(UUID uuid) {
        return getServerState(uuid, null);
    }

    /**
     * Server state for {@code uuid}. State is kept in memory only for players online on {@code server}, so UUIDs
     * that never leave (fake players, offline lookups) do not stay for the server's lifetime.
     */
    public static PlayerUnlockState getServerState(UUID uuid, MinecraftServer server) {
        if (uuid == null) return PlayerUnlockState.EMPTY;
        PlayerUnlockState cached = SERVER_STATES.get(uuid);
        if (cached != null) {
            return cached;
        }
        boolean online = isOnline(server, uuid);
        if (!online) {
            // Per-tick callers (an item entity next to a fake player) ask again and again: remember the verified
            // disk answer, or its absence, for a short while instead of re-reading and re-signing the file.
            long now = System.currentTimeMillis();
            OfflineLookup remembered = OFFLINE_LOOKUPS.get(uuid);
            if (remembered != null && now < remembered.expiresAtMs()) return remembered.state();
            PlayerUnlockState looked = loadSignedCacheEntry(getCacheFile(), "", uuid);
            PlayerUnlockState answer = looked != null ? looked : PlayerUnlockState.EMPTY;
            if (OFFLINE_LOOKUPS.size() >= OFFLINE_LOOKUP_MAX) OFFLINE_LOOKUPS.clear();
            OFFLINE_LOOKUPS.put(uuid, new OfflineLookup(answer, now + OFFLINE_LOOKUP_TTL_MS));
            return answer;
        }
        PlayerUnlockState disk = loadSignedCacheEntry(getCacheFile(), "", uuid);
        if (disk != null) {
            PlayerUnlockState raced = SERVER_STATES.putIfAbsent(uuid, disk);
            return raced != null ? raced : disk;
        }
        // Remember the miss so per-tick callers do not re-read the cache file; the async API refresh replaces it.
        SERVER_STATES.putIfAbsent(uuid, PlayerUnlockState.EMPTY);
        return PlayerUnlockState.EMPTY;
    }

    private static PlayerUnlockState getServerState(Player player) {
        return getServerState(player.getUUID(), Services.PLATFORM.getServer(player));
    }

    private static boolean isOnline(MinecraftServer server, UUID uuid) {
        try {
            return server != null && server.getPlayerList() != null && server.getPlayerList().getPlayer(uuid) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Drops a player's in-memory server state when they leave the server. */
    public static void onServerPlayerLeave(UUID uuid) {
        if (uuid != null) {
            SERVER_STATES.remove(uuid);
            OFFLINE_LOOKUPS.remove(uuid);
            com.kingodogo.buildscape.network.RequestUnlocksRefreshPacket.onPlayerLeave(uuid);
            AWAITING_CLIENT_REPORT.remove(uuid);
            API_RETRY_SCHEDULED.remove(uuid);
            // Fetches and retries still in flight for this connection now see a stale token and do nothing.
            FETCH_GENERATIONS.end(uuid);
        }
    }

    /**
     * True when the server holds no record of its own for the player: nothing from the API or its signed cache,
     * only the remembered miss or an earlier client report. A rewards-API answer from this session is always a record.
     */
    static boolean lacksServerRecord(PlayerUnlockState state) {
        if (state == null) return true;
        if (state.isApiVerified()) return false;
        return state == PlayerUnlockState.EMPTY || state.isClientReported();
    }

    /** A client report fills in only where the server has no record of its own; API and cache state always win. */
    static PlayerUnlockState mergeClientReport(PlayerUnlockState current, PlayerUnlockState reported) {
        return lacksServerRecord(current) ? reported : current;
    }

    /**
     * Applies the unlocks a client reported from its local cache, if this server asked for them (API unreachable
     * and no record of its own). The state is unverified, never grants DEV access, is not written to the server
     * cache, and is replaced by the next successful API fetch.
     */
    public static void acceptClientReport(ServerPlayer player, Collection<String> unlocks) {
        if (player == null) return;
        UUID uuid = player.getUUID();
        if (!AWAITING_CLIENT_REPORT.remove(uuid)) return;
        PlayerUnlockState reported = PlayerUnlockState.fromClientReport(unlocks, System.currentTimeMillis());
        PlayerUnlockState applied = SERVER_STATES.compute(uuid, (key, current) -> mergeClientReport(current, reported));
        if (applied != reported) return;
        BuildscapeCommon.LOGGER.info("Rewards API unreachable: using {} unverified client-reported unlock(s) for {}",
                applied.getUnlocks().size(), uuid);
        sendState(player, applied, false, false);
    }

    private static void sendState(ServerPlayer player, PlayerUnlockState state, boolean fromApi, boolean requestReport) {
        PacketFactory.sendToPlayer(player, new SyncPlayerUnlocksPacket(
                state.getUnlocks(),
                state.getDevUnlocks(),
                state.isDev() || RewardRegistry.isCoreDev(player.getUUID()),
                fromApi,
                requestReport
        ));
    }

    /**
     * Retries the API later while the player has no verified state, one retry every API_RETRY_DELAY_MINUTES at most;
     * retries stop once a fetch verifies the player (answer or refusal) or the player leaves. Only a player with no
     * server record of its own (no signed disk cache) is asked for its client cache, so a disk record is never
     * replaced by a client report. {@code token} is the failed fetch's; nothing happens when it is stale, and a
     * delayed retry runs only if it is still the player's pending retry and its token is still current, so retries
     * from an earlier connection or an older fetch never stack. {@code done} marks the fetch finished once handled.
     */
    private static void onApiFetchFailed(MinecraftServer server, UUID uuid, long token, Runnable done) {
        if (server == null || !server.isRunning()) {
            done.run();
            return;
        }
        server.execute(() -> {
            try {
                scheduleRetryAfterFailure(server, uuid, token);
            } finally {
                done.run();
            }
        });
    }

    private static void scheduleRetryAfterFailure(MinecraftServer server, UUID uuid, long token) {
        if (!FETCH_GENERATIONS.isCurrent(uuid, token)) return;
        ServerPlayer live = server.getPlayerList().getPlayer(uuid);
        if (live == null) return;
        PlayerUnlockState current = getServerState(uuid, server);
        if (current.isApiVerified()) return;
        if (lacksServerRecord(current)) {
            AWAITING_CLIENT_REPORT.add(uuid);
            sendState(live, current, false, true);
        }
        // This fetch's retry replaces any older pending one, which then finds itself stale and does nothing.
        API_RETRY_SCHEDULED.put(uuid, token);
        CompletableFuture.delayedExecutor(API_RETRY_DELAY_MINUTES, TimeUnit.MINUTES).execute(() -> {
            if (!server.isRunning()) {
                API_RETRY_SCHEDULED.remove(uuid, token);
                return;
            }
            server.execute(() -> {
                if (!API_RETRY_SCHEDULED.remove(uuid, token)) return;
                if (!FETCH_GENERATIONS.isCurrent(uuid, token)) return;
                ServerPlayer again = server.getPlayerList().getPlayer(uuid);
                PlayerUnlockState latest = SERVER_STATES.get(uuid);
                if (again != null && (latest == null || !latest.isApiVerified())) {
                    refreshServerPlayerAsync(again, false);
                }
            });
        });
    }

    /**
     * The state after an explicit API refusal: an API-verified state is kept as it is (returned unchanged); any other
     * state becomes {@link PlayerUnlockState#refusedByApi refused}. A core dev keeps the offline DEV fallback the
     * state had before the refusal.
     */
    static PlayerUnlockState applyRefusal(PlayerUnlockState current, boolean coreDev) {
        if (current.isApiVerified()) return current;
        return current.refusedByApi(coreDev && current.usesCoreDevFallback());
    }

    /**
     * The API answered for the player with its own refusal (ok:false or its own error code), or the request was
     * refused locally (INSECURE_URL, INVALID_REQUEST): verified state with no normal unlocks, so normal rewards are
     * gated. A player who already has a verified state this session keeps it. DEV fields stay as they were, so DEV
     * gating does not change. {@code done} marks the fetch finished once handled.
     */
    private static void onApiRefused(MinecraftServer server, UUID uuid, long token, String errorCode, Runnable done) {
        if (server == null || !server.isRunning()) {
            done.run();
            return;
        }
        server.execute(() -> {
            try {
                if (!FETCH_GENERATIONS.isCurrent(uuid, token)) return;
                ServerPlayer live = server.getPlayerList().getPlayer(uuid);
                if (live == null) return;
                PlayerUnlockState current = getServerState(uuid, server);
                PlayerUnlockState refused = applyRefusal(current, RewardRegistry.isCoreDev(uuid));
                if (refused == current) return;
                SERVER_STATES.put(uuid, refused);
                AWAITING_CLIENT_REPORT.remove(uuid);
                BuildscapeCommon.LOGGER.debug(
                        "Rewards API refused the unlocks request for {} ({}); normal rewards stay locked",
                        uuid, errorCode);
                sendState(live, refused, true, false);
            } finally {
                done.run();
            }
        });
    }

    public static void refreshServerPlayerAsync(ServerPlayer player) {
        refreshServerPlayerAsync(player, true);
    }

    public static void refreshServerPlayerAsync(ServerPlayer player, boolean sendInitialCache) {
        if (player == null) return;
        UUID uuid = player.getUUID();
        String username = Services.PLATFORM.getPlayerProfileName(player);
        MinecraftServer server = Services.PLATFORM.getServer(player);

        // Immediately push the state this server honours on join (empty included) so the client never shows
        // unlocks from an earlier session that this server would refuse.
        if (sendInitialCache) {
            sendState(player, getServerState(uuid, server), false, false);
        }

        // The token ties every callback below to this fetch; a result for a player who has since left, or who
        // reconnected (a join always starts a new fetch), is ignored. A refresh or retry while a fetch is still in
        // flight starts nothing, so repeated refresh requests cannot keep making the running fetch's answer stale.
        // The fetch counts as in flight until its result has been applied on the server thread.
        // With the API switched off in the config nothing is sent: the disk cache and the outage rules apply.
        if (!RewardApiClient.isApiEnabled()) return;
        long token = sendInitialCache ? FETCH_GENERATIONS.begin(uuid) : FETCH_GENERATIONS.beginIfIdle(uuid);
        if (token == FetchGenerations.NONE) return;
        Runnable done = () -> FETCH_GENERATIONS.finish(uuid, token);
        RewardApiClient.getInstance().fetchUnlocks(uuid, username).thenAccept(result -> {
            if (!FETCH_GENERATIONS.isCurrent(uuid, token)) {
                done.run();
                return;
            }
            if (result != null && !result.ok() && !result.outage()) {
                // The API's own refusal is an answer, not an outage: no normal unlocks, and the player is gated.
                onApiRefused(server, uuid, token, result.errorCode(), done);
                return;
            }
            if (result == null || !result.ok()) {
                onApiFetchFailed(server, uuid, token, done);
                return;
            }
            if (result.catalog() != null && RewardRegistry.applyRemoteCatalog(result.catalog())) {
                invalidateCreativeTabsCache();
            }
            noteRemoteStateVersionForLocalUser(uuid, result.stateVersion(), Services.PLATFORM::isClient,
                    Services.PLATFORM::hasCurrentUser, Services.PLATFORM::getCurrentUserUuid);
            boolean isDev = result.isDev() || RewardRegistry.isCoreDev(uuid);
            PlayerUnlockState updated = PlayerUnlockState.fromApi(
                    result.unlocks(),
                    result.devUnlocks(),
                    isDev,
                    System.currentTimeMillis()
            );
            saveSignedCacheEntry(getCacheFile(), "", uuid, updated);

            if (server != null && server.isRunning()) {
                server.execute(() -> {
                    try {
                        // Only keep the state in memory while the player is still here; a fetch that completes
                        // after they left must not re-add state that onServerPlayerLeave already dropped.
                        if (!FETCH_GENERATIONS.isCurrent(uuid, token)) return;
                        ServerPlayer live = server.getPlayerList().getPlayer(uuid);
                        if (live != null) {
                            storeVerifiedServerState(uuid, updated);
                            sendState(live, updated, true, false);
                        }
                    } finally {
                        done.run();
                    }
                });
            } else {
                done.run();
            }
        }).whenComplete((ignored, ex) -> {
            if (ex != null) done.run();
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
        return playerCanUse(player, def);
    }

    /**
     * Items stored in blocks are not menu slots, so the block applies the locked-reward pickup guard before handing
     * one back. Returns true, after telling the player, when the item must stay where it is.
     */
    public static boolean refuseLockedRetrieval(Player player, ItemStack stored) {
        if (canCraftItem(player, stored)) return false;
        if (player instanceof ServerPlayer serverPlayer) {
            com.kingodogo.buildscape.event.ModCommonEvents.sendLockedRewardActionBar(serverPlayer, stored);
        }
        return true;
    }

    /**
     * Click guard for the per-version AbstractContainerMenu mixins: slot classes that override mayPickup never
     * reach the Slot mixin. Slots backed by the player's own inventory are left alone.
     */
    public static boolean shouldCancelLockedClick(Player player,
            net.minecraft.world.inventory.AbstractContainerMenu menu, int slotIndex, String clickTypeName) {
        if (player == null || menu == null || clickTypeName == null) {
            return false;
        }
        if ("PICKUP_ALL".equals(clickTypeName)) {
            ItemStack carried = menu.getCarried();
            if (carried.isEmpty()) return false;
            boolean hasExternalMatch = false;
            for (net.minecraft.world.inventory.Slot s : menu.slots) {
                if (s != null && s.container != player.getInventory() && s.hasItem()
                        && s.getItem().getItem() == carried.getItem()) {
                    hasExternalMatch = true;
                    break;
                }
            }
            return hasExternalMatch && refuseLockedRetrieval(player, carried);
        }
        boolean takesFromSlot = switch (clickTypeName) {
            case "QUICK_MOVE", "PICKUP", "SWAP", "THROW", "CLONE" -> true;
            default -> false;
        };
        if (!takesFromSlot || slotIndex < 0 || slotIndex >= menu.slots.size()) {
            return false;
        }
        net.minecraft.world.inventory.Slot slot = menu.slots.get(slotIndex);
        if (slot == null || slot.container == player.getInventory() || !slot.hasItem()) return false;
        return refuseLockedRetrieval(player, slot.getItem());
    }

    /**
     * DEV rewards need DEV access. A normal reward is refused only when the rewards API has positively answered for
     * this player without it: on the server, while the API is down, unreachable or has not answered yet, a live
     * connected player is not blocked; on the client, the shown state already includes this account's own cached
     * unlocks. Fake players, automation and offline UUIDs are never verified, so they need the unlock itself.
     */
    private static boolean playerCanUse(Player player, RewardDefinition def) {
        Level level = Services.PLATFORM.getEntityLevel(player);
        boolean clientSide = level != null && level.isClientSide();
        PlayerUnlockState state = clientSide ? clientState : getServerState(player);
        if (def.devOnly()) {
            return state.hasDevUnlock(def.unlockId(), player.getUUID());
        }
        return allowsNormalReward(state, def.unlockId(), clientSide, () -> isConnectedPlayer(player));
    }

    /**
     * The normal-reward rule: allowed when the state has the unlock; otherwise, on the server only, allowed while the
     * state is not API-verified (outage or no answer yet) and the player is a real connected player.
     */
    static boolean allowsNormalReward(PlayerUnlockState state, String unlockId, boolean clientSide,
                                      java.util.function.BooleanSupplier connectedPlayer) {
        if (state.hasUnlock(unlockId)) return true;
        return !clientSide && !state.isApiVerified() && connectedPlayer.getAsBoolean();
    }

    /**
     * True for a real player connected to this server: the very ServerPlayer the player list holds for the UUID,
     * with server state tracked for it. Fake players (deployers and other automation) are not in the player list.
     */
    private static boolean isConnectedPlayer(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        UUID uuid = serverPlayer.getUUID();
        if (uuid == null) return false;
        MinecraftServer server = Services.PLATFORM.getServer(serverPlayer);
        try {
            Object listed = server != null && server.getPlayerList() != null
                    ? server.getPlayerList().getPlayer(uuid) : null;
            return isConnectedDecision(serverPlayer, listed, SERVER_STATES.containsKey(uuid));
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * The connected-player decision: {@code player} must be the very object the server's player list holds for its
     * UUID ({@code listed}) and have server state tracked. A fake player, an offline UUID or a stale player object
     * fails it.
     */
    static boolean isConnectedDecision(Object player, Object listed, boolean tracked) {
        return player != null && tracked && listed == player;
    }

    public static boolean canHoldOrPlaceDevItem(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        RewardDefinition def = RewardRegistry.getByItemStack(stack);
        if (def == null) {
            return true;
        }
        if (player == null) {
            return false;
        }
        return playerCanUse(player, def);
    }

    public static boolean canPlaceDevBlock(Player player, net.minecraft.world.level.block.Block block) {
        if (block == null) return true;
        RewardDefinition def = RewardRegistry.getByBlock(block);
        if (def == null) {
            return true;
        }
        if (player == null) {
            return false;
        }
        return playerCanUse(player, def);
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

    private static Path getClientCacheFile() {
        return getCacheFile().resolveSibling(CLIENT_CACHE_FILE_NAME);
    }

    /** {@code sigPrefix} separates the client cache's checksums from the server cache's (empty for the server). */
    static PlayerUnlockState loadSignedCacheEntry(Path file, String sigPrefix, UUID uuid) {
        synchronized (CACHE_LOCK) {
            try {
                // Before reading: the first call may re-sign legacy entries on disk.
                byte[] hmacKey = getCacheKey(file.resolveSibling(CACHE_FILE_NAME));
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

                String expectedSig = computeSignature(hmacKey, sigPrefix + key, unlocks, devUnlocks, isDev, updatedAt);
                if (!signatureMatches(sig, expectedSig)) {
                    // Legacy (4.1.x) signatures were accepted once, by the migration pass in getCacheKey.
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

    static void saveSignedCacheEntry(Path file, String sigPrefix, UUID uuid, PlayerUnlockState state) {
        synchronized (CACHE_LOCK) {
            try {
                // Before reading: a first-call migration after the read would be overwritten with stale signatures.
                byte[] hmacKey = getCacheKey(file.resolveSibling(CACHE_FILE_NAME));
                // Entries signed with an unsaved key would be rejected after a restart; leave the file as it is.
                if (!cacheKeyPersisted) return;
                Files.createDirectories(file.getParent());
                JsonObject root = new JsonObject();
                if (Files.exists(file)) {
                    try {
                        JsonElement existing = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                        if (existing.isJsonObject()) {
                            root = existing.getAsJsonObject();
                        }
                    } catch (Exception parseEx) {
                        try {
                            Path backup = file.resolveSibling(file.getFileName() + ".corrupted." + System.currentTimeMillis());
                            Files.copy(file, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        } catch (Exception ignored) {
                        }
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
                entry.addProperty("sig", computeSignature(hmacKey, sigPrefix + key, unlocks, devUnlocks, state.isDev(), state.getUpdatedAt()));
                root.add(key, entry);

                com.kingodogo.buildscape.core.io.AtomicFiles.write(file, GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
                if (sigPrefix.isEmpty()) OFFLINE_LOOKUPS.remove(uuid);
            } catch (Exception e) {
                BuildscapeCommon.LOGGER.debug("Failed to write DGA unlocks cache: {}", e.getMessage());
            }
        }
    }

    /**
     * Per-install random key, generated on first use and stored next to the cache file. A missing or corrupt
     * key file is regenerated (older cache entries then fail the checksum and are ignored). While the key cannot
     * be read or saved a temporary one is returned, {@link #cacheKeyPersisted} stays false and the next call retries.
     */
    private static byte[] getCacheKey(Path serverCacheFile) {
        synchronized (CACHE_LOCK) {
            if (cacheKeyPersisted) return cacheKey;
            Path keyFile = serverCacheFile.resolveSibling(CACHE_KEY_FILE_NAME);
            byte[] stored = null;
            boolean unreadable = false;
            try {
                if (Files.exists(keyFile)) {
                    byte[] decoded = Base64.getDecoder().decode(Files.readString(keyFile, StandardCharsets.UTF_8).trim());
                    if (decoded.length == 32) stored = decoded;
                }
            } catch (IllegalArgumentException | java.nio.charset.CharacterCodingException corrupt) {
                BuildscapeCommon.LOGGER.debug("Replacing a corrupt DGA unlocks cache key: {}", corrupt.getMessage());
            } catch (Exception e) {
                // The file may hold a good key, so it must not be replaced.
                unreadable = true;
                BuildscapeCommon.LOGGER.debug("Failed to read DGA unlocks cache key: {}", e.getMessage());
            }
            if (stored != null) {
                cacheKey = stored;
            } else {
                if (cacheKey == null) {
                    byte[] generated = new byte[32];
                    new SecureRandom().nextBytes(generated);
                    cacheKey = generated;
                }
                if (unreadable) return cacheKey;
                try {
                    keyWriter.write(keyFile, Base64.getEncoder().encodeToString(cacheKey).getBytes(StandardCharsets.UTF_8));
                } catch (Exception e) {
                    BuildscapeCommon.LOGGER.debug("Failed to write DGA unlocks cache key: {}", e.getMessage());
                    return cacheKey;
                }
            }
            cacheKeyPersisted = true;
            migrateLegacyServerCacheOnce(serverCacheFile, serverCacheFile.resolveSibling(CACHE_MIGRATED_FILE_NAME));
            return cacheKey;
        }
    }

    /** Test hook: forget the loaded key, as a restart would. */
    static void forgetCacheKey() {
        cacheKeyPersisted = false;
        cacheKey = null;
    }

    /**
     * The single pass that accepts 4.1.x static-key signatures: it re-signs every such entry of the server cache
     * with the per-install key and then writes a marker, so a legacy-signed entry added later is never honoured.
     * Called with {@link #CACHE_LOCK} held and {@link #cacheKey} already set.
     */
    private static void migrateLegacyServerCacheOnce(Path file, Path marker) {
        try {
            if (Files.exists(marker)) return;
            if (Files.exists(file)) {
                JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                if (parsed.isJsonObject()) {
                    int resigned = migrateLegacyEntries(parsed.getAsJsonObject(), cacheKey, LEGACY_CACHE_HMAC_KEY);
                    if (resigned > 0) {
                        com.kingodogo.buildscape.core.io.AtomicFiles.write(file, GSON.toJson(parsed).getBytes(StandardCharsets.UTF_8));
                        BuildscapeCommon.LOGGER.info("Re-signed {} DGA unlocks cache entries from an older Buildscape version with this install's key", resigned);
                    }
                }
            }
            Files.createDirectories(marker.getParent());
            Files.writeString(marker, "Legacy cache signatures were re-signed once and are no longer accepted.\n", StandardCharsets.UTF_8);
        } catch (Exception e) {
            BuildscapeCommon.LOGGER.debug("Failed to re-sign legacy DGA unlocks cache entries: {}", e.getMessage());
        }
    }

    /**
     * Re-signs, in place, each server cache entry whose signature is valid under {@code legacyKey} but not under
     * {@code currentKey}. Entries that match neither key are left alone (they fail their checksum when read).
     * Returns how many entries were re-signed.
     */
    static int migrateLegacyEntries(JsonObject root, byte[] currentKey, byte[] legacyKey) throws Exception {
        int resigned = 0;
        for (Map.Entry<String, JsonElement> item : root.entrySet()) {
            if (!item.getValue().isJsonObject()) continue;
            try {
                if (resignLegacyEntry(item.getKey(), item.getValue().getAsJsonObject(), currentKey, legacyKey)) {
                    resigned++;
                }
            } catch (RuntimeException ignored) {
                continue; // A malformed record must not stop the migration of the valid ones.
            }
        }
        return resigned;
    }

    private static boolean resignLegacyEntry(String key, JsonObject entry, byte[] currentKey, byte[] legacyKey)
            throws Exception {
        List<String> unlocks = readStringArray(entry, "unlocks");
        List<String> devUnlocks = readStringArray(entry, "devUnlocks");
        boolean isDev = entry.has("isDev") && entry.get("isDev").getAsBoolean();
        long updatedAt = entry.has("updatedAt") ? entry.get("updatedAt").getAsLong() : 0L;
        String sig = entry.has("sig") && entry.get("sig").isJsonPrimitive() ? entry.get("sig").getAsString() : "";
        String current = computeSignature(currentKey, key, unlocks, devUnlocks, isDev, updatedAt);
        if (signatureMatches(sig, current)) return false;
        if (!signatureMatches(sig, computeSignature(legacyKey, key, unlocks, devUnlocks, isDev, updatedAt))) return false;
        entry.addProperty("sig", current);
        return true;
    }

    static boolean signatureMatches(String sig, String expected) {
        return MessageDigest.isEqual(sig.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }

    static String computeSignature(byte[] hmacKey, String uuid, List<String> unlocks, List<String> devUnlocks,
                                           boolean isDev, long updatedAt) throws Exception {
        String payload = uuid + "|" + String.join(",", unlocks) + "|" + String.join(",", devUnlocks) + "|" + isDev + "|" + updatedAt;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
        byte[] bytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b));
        }
        return sb.toString();
    }

    static List<String> readStringArray(JsonObject obj, String key) {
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
