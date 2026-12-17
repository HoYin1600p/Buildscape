package com.kingodogo.buildscape.client.screen;

import com.kingodogo.buildscape.cfgscreen.ConfigScreenDataManager;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildScapeConfigFilteringTest {
    @Test
    void searchMatchesIdentifiersNamesAndNamespacesCaseInsensitively() {
        assertTrue(ConfigScreenDataManager.matchesConfigSearch("minecraft:stone", "Stone", " STONE "));
        assertTrue(ConfigScreenDataManager.matchesConfigSearch("examplemod:polished_tile", "Polished Tile", "exampleMOD"));
        assertTrue(ConfigScreenDataManager.matchesConfigSearch("forge:storage_blocks/iron", "", "storage_blocks"));
        assertTrue(ConfigScreenDataManager.matchesConfigSearch("c:ingots/copper", null, ""));
        assertFalse(ConfigScreenDataManager.matchesConfigSearch("minecraft:dirt", "Dirt", "stone"));
    }

    @Test
    void namespaceDiscoveryIsSortedUniqueAndIgnoresMalformedIdentifiers() {
        assertEquals(
                Arrays.asList("c", "examplemod", "forge", "minecraft"),
                ConfigScreenDataManager.discoverNamespaces(Arrays.asList(
                        "minecraft:stone", "forge:ores/iron", "c:ingots/copper",
                        "examplemod:block", "forge:storage_blocks", "", "invalid", null)));
        assertEquals(Collections.emptyList(), ConfigScreenDataManager.discoverNamespaces(Collections.emptyList()));
    }
}
