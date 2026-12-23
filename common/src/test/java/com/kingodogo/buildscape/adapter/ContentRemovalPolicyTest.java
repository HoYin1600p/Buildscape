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
        for (String cluster : List.of("minecraft1201", "minecraft1211", "minecraft1214", "minecraft262", "minecraft263",
                "minecraft264")) {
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

    private static final List<String> VANILLA_1214_BLOCKS = List.of(
            "pale_oak_planks", "pale_oak_log", "pale_oak_wood", "stripped_pale_oak_log", "stripped_pale_oak_wood",
            "pale_oak_sapling", "potted_pale_oak_sapling", "pale_oak_leaves", "pale_oak_button", "pale_oak_door",
            "pale_oak_fence", "pale_oak_fence_gate", "pale_oak_pressure_plate", "pale_oak_slab", "pale_oak_stairs",
            "pale_oak_trapdoor", "pale_moss_block", "pale_moss_carpet", "pale_hanging_moss", "creaking_heart",
            "resin_clump", "resin_block", "resin_bricks", "resin_brick_slab", "resin_brick_stairs",
            "resin_brick_wall", "chiseled_resin_bricks", "open_eyeblossom", "closed_eyeblossom",
            "potted_open_eyeblossom", "potted_closed_eyeblossom");

    private static final List<String> MUD_BLOCKS = List.of(
            "mud", "packed_mud", "mud_bricks", "mud_brick_slab", "mud_brick_stairs", "mud_brick_wall");

    @Test
    void the1214ScopeRetiresTheVanilla1214AndMudBlocks() {
        assertEquals("minecraft1214", new BlockFactory().removalScope());
        assertEquals("minecraft1214", ContentRemovalPolicy.removalScope("minecraft1211"));
        assertEquals(31, VANILLA_1214_BLOCKS.size());
        var retired = new ArrayList<>(VANILLA_1214_BLOCKS);
        retired.addAll(MUD_BLOCKS);
        for (String path : retired) {
            assertTrue(ContentRemovalPolicy.removals("minecraft1214").stream()
                    .anyMatch(removal -> removal.block() && removal.id().equals("buildscape:" + path)), path);
            assertTrue(ContentRemovalPolicy.removes("minecraft1211", path), path);
        }
    }

    @Test
    void contentWithoutA1214TwinRemainsAvailable() {
        for (String path : List.of("pale_oak_vertical_slab", "calcite_pillar", "oak_shelf", "wildflowers",
                "bush", "oxidized_copper_rod", "copper_lantern", "copper_chest")) {
            assertFalse(ContentRemovalPolicy.removes("minecraft1211", path), path);
        }
        for (String path : List.of("oak_shelf", "wildflowers", "bush")) {
            assertTrue(ContentRemovalPolicy.removals("minecraft262").stream()
                    .anyMatch(removal -> removal.id().equals("buildscape:" + path)), path);
        }
        assertTrue(ContentRemovalPolicy.removes("minecraft1211", "copper_rod"));
        assertTrue(ContentRemovalPolicy.removes("minecraft1211", "buildscape:pink_petal"));
        assertTrue(ContentRemovalPolicy.removes("minecraft1182", "copper_rod"));
    }

    @Test
    void copperRodIsRetiredInFavourOfTheLightningRodOnEveryCluster() {
        for (String cluster : List.of("minecraft1182", "minecraft1201", "minecraft1211", "minecraft1214", "minecraft262",
                "minecraft263", "minecraft264")) {
            assertTrue(ContentRemovalPolicy.removals(cluster).stream()
                    .anyMatch(removal -> removal.id().equals("buildscape:copper_rod")), cluster);
        }
        assertTrue(ContentRemovalPolicy.removals("minecraft1211").stream()
                .noneMatch(removal -> removal.id().equals("buildscape:waxed_copper_rod")));
    }
}
