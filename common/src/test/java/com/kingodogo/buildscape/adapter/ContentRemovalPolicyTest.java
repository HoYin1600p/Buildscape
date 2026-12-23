package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.registry.ContentRemovalPolicy;
import com.kingodogo.buildscape.registry.VanillaReplacementAliases;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Prevents a later vanilla release's removal policy from leaking into 1.20.x and 1.21.1. */
class ContentRemovalPolicyTest {
    @org.junit.jupiter.api.BeforeEach
    void clearAutoAliases() {
        ContentRemovalPolicy.clearAutoRemovedAliasesForTest();
    }

    private static final Set<String> KINDS = Set.of("block", "item", "block+item");

    @Test
    void everyRemovalTableIsWellFormedAndFreeOfDuplicates() {
        for (String cluster : List.of("minecraft1201", "minecraft1211", "minecraft262", "minecraft263")) {
            var removals = ContentRemovalPolicy.removals(cluster);
            assertFalse(removals.isEmpty(), cluster);
            var ids = new HashSet<String>();
            for (var removal : removals) {
                assertTrue(removal.id().startsWith("buildscape:"), cluster + " " + removal);
                assertTrue(KINDS.contains(removal.kind()), cluster + " " + removal);
                assertTrue(removal.vanillaEquivalent() == null || removal.vanillaEquivalent().startsWith("minecraft:"),
                        cluster + " " + removal);
                assertTrue(ids.add(removal.id()), "Duplicate removal ID in " + cluster + ": " + removal.id());
            }
        }
        assertEquals(ContentRemovalPolicy.MINECRAFT_1182, ContentRemovalPolicy.removals("minecraft1182"));
    }

    @Test
    void clusterTablesDeriveFromEachOtherAsDocumented() {
        // 1.20.4-1.20.6 keep only the blocks whose vanilla twin they lack outside the update_1_21 experiment.
        var expected1204 = new ArrayList<>(ContentRemovalPolicy.MINECRAFT_1211);
        expected1204.removeIf(removal -> ContentRemovalPolicy.MINECRAFT_121_RELEASE_TWINS.contains(removal.id()));
        assertEquals(expected1204, ContentRemovalPolicy.removals("minecraft1204"));
        // 1.20.1 also keeps the decorated pot.
        var expected1201 = new ArrayList<>(expected1204);
        expected1201.removeIf(removal -> removal.id().equals("buildscape:decorated_pot"));
        assertEquals(expected1201, ContentRemovalPolicy.removals("minecraft1201"));
        assertTrue(ContentRemovalPolicy.MINECRAFT_1211.size() > ContentRemovalPolicy.removals("minecraft1201").size());
        // 26.3 only adds to the 26.2 table.
        assertEquals(ContentRemovalPolicy.MINECRAFT_262,
                ContentRemovalPolicy.MINECRAFT_263.subList(0, ContentRemovalPolicy.MINECRAFT_262.size()));
        assertTrue(ContentRemovalPolicy.MINECRAFT_263.size() > ContentRemovalPolicy.MINECRAFT_262.size());
    }

    @Test
    void replacementAliasesCoverExactlyTheVanillaReplacements() {
        var expected = new ArrayList<>(ContentRemovalPolicy.MINECRAFT_1211.stream()
                .filter(removal -> removal.vanillaEquivalent() != null)
                .map(removal -> new VanillaReplacementAliases.Alias(
                        removal.id(), removal.vanillaEquivalent(), removal.block(), removal.item()))
                .toList());
        expected.add(new VanillaReplacementAliases.Alias("buildscape:mangrove_boat", "minecraft:boat", false, false, true));
        assertEquals(expected, VanillaReplacementAliases.forCluster("minecraft1211"));
        assertSame(VanillaReplacementAliases.ALL, VanillaReplacementAliases.forCluster("minecraft262"));
        assertEquals(1, VanillaReplacementAliases.forCluster("minecraft1182").size());
    }

    @Test
    void contentAddedAfter1211RemainsAvailable() {
        for (String path : List.of("pale_oak_planks", "closed_eyeblossom", "bush",
                "oxidized_copper_rod", "copper_lantern", "copper_chest", "oak_shelf")) {
            assertFalse(ContentRemovalPolicy.removes("minecraft1211", path), path);
            assertTrue(ContentRemovalPolicy.removals("minecraft262").stream()
                    .anyMatch(removal -> removal.id().equals("buildscape:" + path)), path);
        }
        assertTrue(ContentRemovalPolicy.removes("minecraft1211", "copper_rod"));
        assertTrue(ContentRemovalPolicy.removes("minecraft1211", "buildscape:pink_petal"));
        assertTrue(ContentRemovalPolicy.removes("minecraft1182", "copper_rod"));
    }

    @Test
    void decoratedPotIsRetainedOn1201SoFilledPotsKeepTheirBlockEntity() {
        assertEquals("minecraft1201", new BlockFactory().removalScope());
        // The test platform reports vanilla's decorated pot, so auto-detection must not retire ours either.
        assertFalse(ContentRemovalPolicy.removes("minecraft1211", "decorated_pot"));
        // An alias would swap the block for the vanilla pot, which drops a filled pot's StoredItem.
        assertTrue(VanillaReplacementAliases.forCluster("minecraft1201").stream()
                .noneMatch(alias -> alias.source().equals("buildscape:decorated_pot")));
        assertTrue(ContentRemovalPolicy.removes("minecraft1204", "decorated_pot"));
    }

    @Test
    void mudBlocksAreExplicitlyRetiredInFavourOfVanillaMud() {
        for (String cluster : List.of("minecraft1201", "minecraft1211")) {
            for (String path : List.of("mud", "packed_mud", "mud_bricks",
                    "mud_brick_slab", "mud_brick_stairs", "mud_brick_wall")) {
                assertTrue(ContentRemovalPolicy.removals(cluster).stream()
                        .anyMatch(removal -> removal.id().equals("buildscape:" + path)), cluster + " " + path);
            }
        }
    }

    @Test
    void copperRodIsRetiredInFavourOfTheLightningRodOnEveryCluster() {
        for (String cluster : List.of("minecraft1182", "minecraft1201", "minecraft1211", "minecraft262")) {
            assertTrue(ContentRemovalPolicy.removals(cluster).stream()
                    .anyMatch(removal -> removal.id().equals("buildscape:copper_rod")), cluster);
        }
        assertTrue(ContentRemovalPolicy.removals("minecraft1211").stream()
                .noneMatch(removal -> removal.id().equals("buildscape:waxed_copper_rod")));
    }
}
