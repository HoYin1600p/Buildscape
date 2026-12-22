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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Pure-Java regression tests for Round 4 core fixes on 26.4. */
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
class Round4CoreFixesTest {

    private static final Set<String> LEGACY_LOOT_KEYS = Set.of("conditions", "functions", "modifiers", "function");
    private static final Set<String> LEGACY_CONDITION_IDS = Set.of(
            "minecraft:survives_explosion", "minecraft:block_state_property", "minecraft:copy_nbt");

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
            Path sharedVanillaLootDir = versionsDir.resolveSibling("shared/src/main/resources/data/minecraft/loot_table");
            int checkedVersions = 0;
            for (String version : List.of("26.3", "26.4")) {
                Path versionRoot = versionsDir.resolve(version);
                if (!isCheckedOut(versionRoot)) {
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
                if (Files.isDirectory(sharedVanillaLootDir)) {
                    collectLootTables(sharedVanillaLootDir, "data/minecraft/loot_table/", false, merged);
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
            Path sharedVanillaLootDir = versionRoot == null ? null
                    : versionRoot.resolve("shared/src/main/resources/data/minecraft/loot_table");
            if (sharedVanillaLootDir != null && Files.isDirectory(sharedVanillaLootDir)) {
                collectLootTables(sharedVanillaLootDir, "data/minecraft/loot_table/", false, merged);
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
    void slabAndStairLootTablesCheckExplosionsOnlyOnce() throws IOException {
        Path versionsDir = requireVersionsDir();
        List<Path> dataDirs = new ArrayList<>();
        dataDirs.add(versionsDir.resolveSibling("shared/src/main/resources/data"));
        for (String version : List.of("26.3", "26.4")) {
            Path versionRoot = versionsDir.resolve(version);
            if (isCheckedOut(versionRoot)) {
                dataDirs.add(versionRoot.resolve("common/src/main/resources/data"));
            }
        }

        List<String> violations = new ArrayList<>();
        int checked = 0;
        for (Path dataDir : dataDirs) {
            assertTrue(Files.isDirectory(dataDir), "Missing data directory: " + dataDir);
            for (Path file : jsonFiles(dataDir)) {
                String rel = dataDir.relativize(file).toString().replace('\\', '/');
                if (!rel.contains("/loot_table/") || !(rel.endsWith("_slab.json") || rel.endsWith("_stairs.json"))) {
                    continue;
                }
                checked++;
                JsonObject table = readJson(file);
                if (!table.has("pools")) {
                    continue;
                }
                for (JsonElement element : table.getAsJsonArray("pools")) {
                    JsonObject pool = element.getAsJsonObject();
                    boolean poolGate = mentions(pool.get("condition"), "minecraft:survives_explosion")
                            || mentions(pool.get("conditions"), "minecraft:survives_explosion");
                    boolean decay = mentions(pool.get("entries"), "minecraft:explosion_decay")
                            || mentions(pool.get("functions"), "minecraft:explosion_decay")
                            || mentions(pool.get("modifier"), "minecraft:explosion_decay");
                    if (poolGate && decay) {
                        violations.add(versionsDir.getParent().relativize(file).toString());
                    }
                }
            }
        }
        assertTrue(checked > 0, "Expected slab and stair loot tables");
        assertTrue(violations.isEmpty(), violations.size() + " loot tables apply explosion loss twice:\n"
                + String.join("\n", violations.subList(0, Math.min(20, violations.size()))));
    }

    @Test
    void needsStoneToolTagOmitsBlocksThatDropWithoutStoneTools() throws IOException {
        Path versionsDir = requireVersionsDir();
        String tag = "data/minecraft/tags/block/needs_stone_tool.json";
        List<Path> files = new ArrayList<>();
        files.add(versionsDir.resolveSibling("shared/src/main/resources").resolve(tag));
        if (isCheckedOut(versionsDir.resolve("26.4"))) {
            files.add(versionsDir.resolve("26.4/common/src/main/resources").resolve(tag));
        }
        for (Path file : files) {
            assertTrue(Files.isRegularFile(file), "Missing tag: " + file);
            Set<String> ids = tagIds(readJson(file));
            for (String forbidden : List.of("minecraft:mangrove_slab", "minecraft:mangrove_stairs",
                    "minecraft:mangrove_wall_sign", "minecraft:copper_chain", "minecraft:copper_bars",
                    "minecraft:copper_chest", "buildscape:dirt_slab", "buildscape:hay_bale_slab",
                    "buildscape:black_sandstone_slab")) {
                assertFalse(ids.contains(forbidden), forbidden + " must not require a stone tool in " + file);
            }
        }
    }

    @Test
    void mobChainsIncludeVanillaCopperChainAsOptional() throws IOException {
        Path file = requireVersionsDir()
                .resolveSibling("shared/src/main/resources/data/buildscape/tags/block/mob_chains.json");
        boolean optionalCopperChain = false;
        for (JsonElement value : readJson(file).getAsJsonArray("values")) {
            if (value.isJsonObject()
                    && "minecraft:copper_chain".equals(value.getAsJsonObject().get("id").getAsString())) {
                optionalCopperChain = !value.getAsJsonObject().get("required").getAsBoolean();
            }
        }
        assertTrue(optionalCopperChain, "mob_chains must list minecraft:copper_chain with required=false");
    }

    @Test
    void snowyOakLeavesAcceptEveryTaggedHoe() throws IOException {
        Path versionsDir = requireVersionsDir();
        String table = "data/buildscape/loot_table/blocks/snowy_oak_leaves.json";
        List<Path> files = new ArrayList<>();
        files.add(versionsDir.resolveSibling("shared/src/main/resources").resolve(table));
        for (String version : List.of("26.3", "26.4")) {
            Path override = versionsDir.resolve(version).resolve("common/src/main/resources").resolve(table);
            if (Files.isRegularFile(override)) {
                files.add(override);
            }
        }
        for (Path file : files) {
            assertTrue(mentions(readJson(file), "#minecraft:hoes"), "Expected #minecraft:hoes in " + file);
        }
    }

    @Test
    void modernNeoForgeModulesShipCompostableDataMaps() throws IOException {
        Path versionsDir = requireVersionsDir();
        List<String> violations = new ArrayList<>();
        for (String version : List.of("1.21.1", "1.21.4", "26.2")) {
            Path versionRoot = versionsDir.resolve(version);
            if (!isCheckedOut(versionRoot)) {
                continue;
            }
            Path file = versionRoot.resolve(
                    "neoforge/src/main/resources/data/neoforge/data_maps/item/compostables.json");
            if (!Files.isRegularFile(file)) {
                violations.add(version + ": missing compostables.json");
                continue;
            }
            JsonElement values = readJson(file).get("values");
            if (values == null || !values.isJsonObject() || values.getAsJsonObject().entrySet().isEmpty()) {
                violations.add(version + ": compostables.json has no values entries");
            }
        }
        assertTrue(violations.isEmpty(), String.join("\n", violations));
    }

    @Test
    void hollowLogCommonClassesDoNotReferenceClientRendering() throws IOException {
        Path versionsDir = requireVersionsDir();
        for (String name : List.of("HollowLogDisplayHandler", "HollowLogRenderConfig")) {
            String source = "com/kingodogo/buildscape/block/hollow/" + name + ".java";
            Path shared = versionsDir.resolveSibling("shared/src/main/java").resolve(source);
            assertTrue(Files.isRegularFile(shared), "Missing source: " + shared);
            List<Path> files = new ArrayList<>(moduleFiles(versionsDir, "src/main/java/" + source));
            files.add(shared);
            for (Path file : files) {
                String code = Files.readString(file, StandardCharsets.UTF_8)
                        .replaceAll("(?s)/\\*.*?\\*/", "")
                        .replaceAll("//.*", "");
                assertFalse(code.contains("PoseStack"), "PoseStack referenced by " + file);
                assertFalse(code.contains("HollowLogDisplayClient"), "HollowLogDisplayClient referenced by " + file);
            }
        }
    }

    @Test
    void soundOverridesKeepEverySharedSubtitle() throws IOException {
        Path versionsDir = requireVersionsDir();
        String sounds = "assets/buildscape/sounds.json";
        JsonObject shared = readJson(versionsDir.resolveSibling("shared/src/main/resources").resolve(sounds));
        List<String> violations = new ArrayList<>();
        for (Path override : moduleFiles(versionsDir, "src/main/resources/" + sounds)) {
            JsonObject events = readJson(override);
            for (Map.Entry<String, JsonElement> entry : shared.entrySet()) {
                JsonElement subtitle = entry.getValue().getAsJsonObject().get("subtitle");
                if (subtitle == null) {
                    continue;
                }
                JsonObject event = events.getAsJsonObject(entry.getKey());
                if (event == null || !subtitle.equals(event.get("subtitle"))) {
                    violations.add(versionsDir.relativize(override) + ": " + entry.getKey());
                }
            }
        }
        assertTrue(violations.isEmpty(), violations.size() + " sound events lose their shared subtitle:\n"
                + String.join("\n", violations.subList(0, Math.min(20, violations.size()))));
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

    private static Path requireVersionsDir() {
        Path versionsDir = findVersionsDir();
        assumeTrue(versionsDir != null, "Multi-version checkout not available");
        return versionsDir;
    }

    private static boolean isCheckedOut(Path versionRoot) {
        return Files.exists(versionRoot.resolve(".git")) || Files.exists(versionRoot.resolve("common"));
    }

    /** Every checked-out version module's copy of the given module-relative file. */
    private static List<Path> moduleFiles(Path versionsDir, String relative) throws IOException {
        List<Path> found = new ArrayList<>();
        try (Stream<Path> versions = Files.list(versionsDir)) {
            for (Path versionRoot : versions.filter(Round4CoreFixesTest::isCheckedOut).sorted().toList()) {
                for (String module : List.of("common", "fabric", "forge", "neoforge")) {
                    Path file = versionRoot.resolve(module).resolve(relative);
                    if (Files.isRegularFile(file)) {
                        found.add(file);
                    }
                }
            }
        }
        return found;
    }

    private static List<Path> jsonFiles(Path root) throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }
    }

    private static JsonObject readJson(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static Set<String> tagIds(JsonObject tag) {
        Set<String> ids = new HashSet<>();
        for (JsonElement value : tag.getAsJsonArray("values")) {
            ids.add(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
        }
        return ids;
    }

    private static boolean mentions(JsonElement element, String text) {
        if (element == null || element.isJsonNull()) {
            return false;
        }
        if (element.isJsonObject()) {
            return element.getAsJsonObject().entrySet().stream().anyMatch(e -> mentions(e.getValue(), text));
        }
        if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                if (mentions(item, text)) {
                    return true;
                }
            }
            return false;
        }
        return text.equals(element.getAsString());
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
                if (LEGACY_LOOT_KEYS.contains(key)) {
                    violations.add(file + " -> " + path + "." + key);
                } else if ("condition".equals(key) && entry.getValue().isJsonPrimitive()
                        && LEGACY_CONDITION_IDS.contains(entry.getValue().getAsString())) {
                    violations.add(file + " -> " + path + "." + key + " = " + entry.getValue().getAsString());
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
