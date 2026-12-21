package com.kingodogo.buildscape.rewards;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** URL allow-list, serverId validation and the one-time legacy cache signature migration. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class RewardApiSafetyTest {

    @Test
    void httpsIsAllowedForAnyRealHost() {
        assertTrue(RewardApiClient.isAllowedUrl("https://buildscape.kyroxova.workers.dev/unlocks?uuid=x"));
        assertTrue(RewardApiClient.isAllowedUrl("HTTPS://example.com"));
    }

    @Test
    void plainHttpIsAllowedOnlyForTheExactLoopbackHosts() {
        assertTrue(RewardApiClient.isAllowedUrl("http://localhost:8787/unlocks"));
        assertTrue(RewardApiClient.isAllowedUrl("http://127.0.0.1:8787"));
        assertTrue(RewardApiClient.isAllowedUrl("http://[::1]:8787/claim"));
        assertFalse(RewardApiClient.isAllowedUrl("http://localhost.example.com/unlocks"));
        assertFalse(RewardApiClient.isAllowedUrl("http://127.0.0.1.example.com/unlocks"));
        assertFalse(RewardApiClient.isAllowedUrl("http://localhostevil.com"));
        assertFalse(RewardApiClient.isAllowedUrl("http://example.com"));
    }

    @Test
    void userInfoOtherSchemesAndGarbageAreRefused() {
        assertFalse(RewardApiClient.isAllowedUrl("http://localhost@evil.example.com/"));
        assertFalse(RewardApiClient.isAllowedUrl("https://user:pw@example.com/"));
        assertFalse(RewardApiClient.isAllowedUrl("ftp://localhost/"));
        assertFalse(RewardApiClient.isAllowedUrl("https://"));
        assertFalse(RewardApiClient.isAllowedUrl("not a url"));
        assertFalse(RewardApiClient.isAllowedUrl(null));
    }

    @Test
    void serverIdMustLookLikeAPlainToken() {
        assertTrue(RewardApiClient.isValidServerId("3f9a1c2b7d4e5f60a1b2c3d4e5f60718"));
        assertTrue(RewardApiClient.isValidServerId("bs-challenge_1234.abcd:ef"));
        assertFalse(RewardApiClient.isValidServerId(null));
        assertFalse(RewardApiClient.isValidServerId(""));
        assertFalse(RewardApiClient.isValidServerId("short"));
        assertFalse(RewardApiClient.isValidServerId("has space in it 123"));
        assertFalse(RewardApiClient.isValidServerId("line\nbreak123456"));
        assertFalse(RewardApiClient.isValidServerId("a".repeat(129)));
        assertTrue(RewardApiClient.isValidServerId("a".repeat(128)));
    }

    private static final byte[] LEGACY = "buildscape:rewards_unlocks:v1:integrity".getBytes(StandardCharsets.UTF_8);
    private static final byte[] CURRENT = "per-install-key-per-install-key-".getBytes(StandardCharsets.UTF_8);

    private static JsonObject entry(byte[] key, String uuid, String unlock, boolean isDev) throws Exception {
        JsonObject entry = new JsonObject();
        JsonArray unlocks = new JsonArray();
        unlocks.add(unlock);
        entry.add("unlocks", unlocks);
        entry.add("devUnlocks", new JsonArray());
        entry.addProperty("isDev", isDev);
        entry.addProperty("updatedAt", 42L);
        entry.addProperty("sig", PlayerUnlockManager.computeSignature(key, uuid, List.of(unlock), List.of(), isDev, 42L));
        return entry;
    }

    @Test
    void legacySignedEntriesAreResignedOnceWithTheInstallKey() throws Exception {
        JsonObject root = new JsonObject();
        root.add("uuid-legacy", entry(LEGACY, "uuid-legacy", "decor_test_1", false));
        root.add("uuid-current", entry(CURRENT, "uuid-current", "decor_test_2", false));
        JsonObject forged = entry(CURRENT, "uuid-forged", "decor_test_3", true);
        forged.addProperty("sig", "00".repeat(32));
        root.add("uuid-forged", forged);

        assertEquals(1, PlayerUnlockManager.migrateLegacyEntries(root, CURRENT, LEGACY));

        String resigned = root.getAsJsonObject("uuid-legacy").get("sig").getAsString();
        assertEquals(PlayerUnlockManager.computeSignature(CURRENT, "uuid-legacy", List.of("decor_test_1"), List.of(), false, 42L), resigned);
        assertEquals("00".repeat(32), root.getAsJsonObject("uuid-forged").get("sig").getAsString(), "unsigned entries stay unsigned");

        // Running the pass again finds nothing left to migrate.
        assertEquals(0, PlayerUnlockManager.migrateLegacyEntries(root, CURRENT, LEGACY));
    }

    @Test
    void anEntryTamperedAfterLegacySigningIsNotMigrated() throws Exception {
        JsonObject root = new JsonObject();
        JsonObject tampered = entry(LEGACY, "uuid-t", "decor_test_1", false);
        tampered.addProperty("isDev", true);
        root.add("uuid-t", tampered);
        assertEquals(0, PlayerUnlockManager.migrateLegacyEntries(root, CURRENT, LEGACY));
    }
}
