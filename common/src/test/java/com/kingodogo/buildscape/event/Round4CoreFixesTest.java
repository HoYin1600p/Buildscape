package com.kingodogo.buildscape.event;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.adapter.client.DynamicTextureCompat;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.recipe.framework.compiler.AliasResolver;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure-Java regression tests for Round 4 core fixes on 26.4. */
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
class Round4CoreFixesTest {

    @Test
    @SuppressWarnings("unchecked")
    void pillarIdManagerTombstonesPreventIdCollision() throws Exception {
        PillarIdManager.resetWorldCache();
        try {
            PillarIdManager manager = PillarIdManager.get();
            Field activeField = PillarIdManager.class.getDeclaredField("pillarData");
            Field removedFramesField = PillarIdManager.class.getDeclaredField("removedFrames");
            Field removedPillarsField = PillarIdManager.class.getDeclaredField("removedPillars");
            activeField.setAccessible(true);
            removedFramesField.setAccessible(true);
            removedPillarsField.setAccessible(true);

            Map<String, PillarIdManager.PillarData> active =
                    (Map<String, PillarIdManager.PillarData>) activeField.get(manager);
            Map<String, PillarIdManager.PillarData> removedFrames =
                    (Map<String, PillarIdManager.PillarData>) removedFramesField.get(manager);
            Map<String, PillarIdManager.PillarData> removedPillars =
                    (Map<String, PillarIdManager.PillarData>) removedPillarsField.get(manager);

            String activeId = "S-P1";
            String frameTombstoneId = "S-P2";
            String pillarTombstoneId = "S-P3";
            active.put(activeId, new PillarIdManager.PillarData(activeId, "minecraft:overworld", BlockPos.ZERO));
            removedFrames.put(frameTombstoneId, new PillarIdManager.PillarData(frameTombstoneId, "minecraft:overworld", BlockPos.ZERO));
            removedPillars.put(pillarTombstoneId, new PillarIdManager.PillarData(pillarTombstoneId, "minecraft:overworld", BlockPos.ZERO));

            assertTrue(manager.isIdTaken(activeId), "Active pillar ID must be marked taken");
            assertTrue(manager.isIdTaken(frameTombstoneId), "Removed frame tombstone ID must be marked taken");
            assertTrue(manager.isIdTaken(pillarTombstoneId), "Removed pillar tombstone ID must be marked taken");
            assertFalse(manager.isIdTaken("S-P999"), "Unused pillar ID must not be marked taken");

            for (int i = 0; i < 64; i++) {
                String generated = manager.generatePillarId("S-P");
                assertFalse(manager.isIdTaken(generated), "Generated ID collided with active or tombstoned ID: " + generated);
            }
        } finally {
            PillarIdManager.resetWorldCache();
        }
    }

    @Test
    void lootTablesContainNoLegacyConditionsOrFunctionsKeys() throws IOException {
        Path versionsDir = findVersionsDir();
        Path standaloneDataDir = findStandaloneDataDir();
        assertTrue(versionsDir != null || standaloneDataDir != null,
                "Could not locate versions/ or standalone common/src/main/resources/data from " + Path.of("").toAbsolutePath());

        List<String> violations = new ArrayList<>();
        if (versionsDir != null) {
            Path sharedLootDir = resolveSharedLootDir(versionsDir);
            int checkedVersions = 0;
            for (String version : List.of("26.3", "26.4")) {
                Path versionRoot = versionsDir.resolve(version);
                if (!Files.isDirectory(versionRoot) || !Files.exists(versionRoot.resolve(".git"))) {
                    continue;
                }
                Path versionDataDir = versionRoot.resolve("common/src/main/resources/data");
                assertTrue(Files.isDirectory(versionDataDir),
                        "Initialized module " + version + " is missing expected data directory: " + versionDataDir);
                checkedVersions++;
                Map<String, Path> merged = new java.util.LinkedHashMap<>();
                if (sharedLootDir != null && Files.isDirectory(sharedLootDir)) {
                    collectLootTables(sharedLootDir, "data/buildscape/loot_table/", true, merged);
                }
                collectLootTables(versionDataDir, "", false, merged);
                assertTrue(!merged.isEmpty(), "Expected at least one merged loot_table JSON for " + version);
                for (Map.Entry<String, Path> entry : merged.entrySet()) {
                    try (Reader reader = Files.newBufferedReader(entry.getValue(), StandardCharsets.UTF_8)) {
                        JsonElement root = JsonParser.parseReader(reader);
                        collectLegacyLootKeys(root, version + ":" + entry.getKey(), "$", violations);
                    }
                }
            }
            assertTrue(checkedVersions > 0, "Expected 26.4 loot_table directory to exist under " + versionsDir);
        } else {
            Map<String, Path> merged = new java.util.LinkedHashMap<>();
            Path versionRoot = standaloneDataDir.getParent() == null ? null
                    : standaloneDataDir.getParent().getParent() == null ? null
                    : standaloneDataDir.getParent().getParent().getParent() == null ? null
                    : standaloneDataDir.getParent().getParent().getParent().getParent() == null ? null
                    : standaloneDataDir.getParent().getParent().getParent().getParent().getParent();
            Path sharedLootDir = versionRoot == null ? null
                    : versionRoot.resolve("shared/src/main/resources/data/buildscape/loot_table");
            if (sharedLootDir != null && Files.isDirectory(sharedLootDir)) {
                collectLootTables(sharedLootDir, "data/buildscape/loot_table/", true, merged);
            }
            collectLootTables(standaloneDataDir, "", false, merged);
            assertTrue(!merged.isEmpty(), "Expected at least one loot_table JSON under " + standaloneDataDir);
            for (Map.Entry<String, Path> entry : merged.entrySet()) {
                try (Reader reader = Files.newBufferedReader(entry.getValue(), StandardCharsets.UTF_8)) {
                    JsonElement root = JsonParser.parseReader(reader);
                    collectLegacyLootKeys(root, "standalone:" + entry.getKey(), "$", violations);
                }
            }
        }
        assertTrue(violations.isEmpty(), "Legacy loot table keys found:\n" + String.join("\n", violations));
    }

    @Test
    void dynamicTextureCompatReleaseSemanticsPreventPrematureEviction() {
        assertFalse(DynamicTextureCompat.shouldReleaseOnClose(false, false), "Unattached wrapper must not release");
        assertFalse(DynamicTextureCompat.shouldReleaseOnClose(true, false), "Attached but unuploaded wrapper must not release");
        assertFalse(DynamicTextureCompat.shouldReleaseOnClose(false, true), "Detached wrapper must not release");
        assertTrue(DynamicTextureCompat.shouldReleaseOnClose(true, true), "Live registered wrapper must release on close");

        assertFalse(DynamicTextureCompat.shouldReleaseIdOnFailedUpload(false, true),
                "Upload failing before registering must not release previous texture ID");
        assertFalse(DynamicTextureCompat.shouldReleaseIdOnFailedUpload(false, false),
                "Upload failing before registering has nothing to release");
        assertFalse(DynamicTextureCompat.shouldReleaseIdOnFailedUpload(true, true),
                "Failed replacement with a previous texture must keep the ID for restoration");
        assertTrue(DynamicTextureCompat.shouldReleaseIdOnFailedUpload(true, false),
                "Failed fresh upload that registered itself must release its ID");
    }

    @Test
    void aliasResolverNormalizesShortPrefixes() {
        AliasResolver resolver = new AliasResolver();
        assertEquals("minecraft:netherite_ingot", resolver.resolveString("MC:netherite_ingot"));
        assertEquals("buildscape:moss_layer", resolver.resolveString("BS:moss_layer"));
        assertEquals("#c:planks", resolver.resolveString("#F:planks"));
    }

    private static Path findVersionsDir() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("26.4/common/src/main/resources/data"))) {
                return current;
            }
            if (Files.isDirectory(current.resolve("versions/26.4/common/src/main/resources/data"))) {
                return current.resolve("versions");
            }
            current = current.getParent();
        }
        return null;
    }

    private static Path findStandaloneDataDir() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            Path candidate = current.resolve("common/src/main/resources/data");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            current = current.getParent();
        }
        return null;
    }

    private static Path resolveSharedLootDir(Path versionsDir) {
        Path repoRoot = versionsDir.getParent();
        if (repoRoot == null) {
            return null;
        }
        Path shared = repoRoot.resolve("shared/src/main/resources/data/buildscape/loot_table");
        return Files.isDirectory(shared) ? shared : null;
    }

    private static void collectLootTables(Path root, String keyPrefix, boolean excludeAshpen, Map<String, Path> out)
            throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            List<Path> jsonFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .toList();
            for (Path file : jsonFiles) {
                String rel = root.relativize(file).toString().replace('\\', '/');
                if (excludeAshpen && rel.startsWith("blocks/ashpen/")) {
                    continue;
                }
                if (!keyPrefix.isEmpty()) {
                    out.put(keyPrefix + rel, file);
                } else if (rel.contains("/loot_table/")) {
                    out.put("data/" + rel, file);
                }
            }
        }
    }

    private static void collectLegacyLootKeys(JsonElement element, String file, String path, List<String> violations) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                String key = entry.getKey();
                if ("conditions".equals(key) || "functions".equals(key)) {
                    violations.add(file + " -> " + path + "." + key);
                }
                collectLegacyLootKeys(entry.getValue(), file, path + "." + key, violations);
            }
        } else if (element.isJsonArray()) {
            int i = 0;
            for (JsonElement item : element.getAsJsonArray()) {
                collectLegacyLootKeys(item, file, path + "[" + i++ + "]", violations);
            }
        }
    }
}
