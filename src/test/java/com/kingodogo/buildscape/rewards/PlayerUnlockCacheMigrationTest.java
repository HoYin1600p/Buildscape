package com.kingodogo.buildscape.rewards;

import com.google.gson.JsonObject;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager.PlayerUnlockState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** 4.1.x static-key cache entries must be re-signed before the first read or write touches the cache. */
class PlayerUnlockCacheMigrationTest {

    private static final byte[] LEGACY_KEY =
            "buildscape:rewards_unlocks:v1:integrity".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path dir;

    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();

    @BeforeEach
    @AfterEach
    void forgetKey() {
        PlayerUnlockManager.forgetCacheKey();
    }

    private Path writeLegacyCache() throws Exception {
        JsonObject root = new JsonObject();
        JsonObject malformed = new JsonObject();
        malformed.addProperty("updatedAt", "not a number");
        root.add("malformed", malformed);
        root.add(first.toString(), legacyEntry(first));
        root.add(second.toString(), legacyEntry(second));
        Path file = dir.resolve("rewards_unlocks_cache.json");
        Files.writeString(file, root.toString(), StandardCharsets.UTF_8);
        return file;
    }

    private static JsonObject legacyEntry(UUID uuid) throws Exception {
        JsonObject entry = new JsonObject();
        com.google.gson.JsonArray unlocks = new com.google.gson.JsonArray();
        unlocks.add("decor_test_1");
        entry.add("unlocks", unlocks);
        entry.addProperty("updatedAt", 42L);
        entry.addProperty("sig", PlayerUnlockManager.computeSignature(LEGACY_KEY, uuid.toString(),
                List.of("decor_test_1"), List.of(), false, 42L));
        return entry;
    }

    private static void assertKept(Path file, UUID uuid) {
        PlayerUnlockState state = PlayerUnlockManager.loadSignedCacheEntry(file, "", uuid);
        assertNotNull(state);
        assertEquals(Set.of("decor_test_1"), state.getUnlocks());
    }

    @Test
    void legacyEntriesSurviveTheFirstLoad() throws Exception {
        Path file = writeLegacyCache();

        assertKept(file, first);
        PlayerUnlockManager.forgetCacheKey();
        assertKept(file, second);
    }

    @Test
    void legacyEntriesSurviveTheFirstSaveOfANewPlayer() throws Exception {
        Path file = writeLegacyCache();
        UUID newcomer = UUID.randomUUID();

        PlayerUnlockManager.saveSignedCacheEntry(file, "", newcomer,
                new PlayerUnlockState(Set.of("decor_test_1"), Set.of(), false, 43L));
        PlayerUnlockManager.forgetCacheKey();

        assertKept(file, first);
        assertKept(file, second);
        assertKept(file, newcomer);
    }

    @Test
    void migrationLeavesNoTemporaryFiles() throws Exception {
        Path file = writeLegacyCache();

        assertKept(file, first);

        try (var files = Files.list(dir)) {
            assertEquals(0, files.filter(p -> p.toString().endsWith(".tmp")).count());
        }
    }
}
