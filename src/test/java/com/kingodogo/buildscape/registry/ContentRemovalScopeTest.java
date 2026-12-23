package com.kingodogo.buildscape.registry;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Removal tables per Minecraft version and the saved-ID aliases derived from them. */
class ContentRemovalScopeTest {
    private static Set<String> ids(List<ContentRemovalPolicy.Removal> removals) {
        return removals.stream().map(ContentRemovalPolicy.Removal::id).collect(Collectors.toSet());
    }

    @Test
    void minecraft1201KeepsTheBlocksWhoseVanillaTwinArrivedIn121() {
        var twins = ContentRemovalPolicy.MINECRAFT_121_RELEASE_TWINS;
        assertEquals(53, twins.size());
        assertTrue(ids(ContentRemovalPolicy.MINECRAFT_1211).containsAll(twins));
        assertEquals(ContentRemovalPolicy.MINECRAFT_1211.stream().filter(removal -> !twins.contains(removal.id())).toList(),
                ContentRemovalPolicy.removals("minecraft1204"));
        assertEquals(ContentRemovalPolicy.MINECRAFT_1204.stream()
                        .filter(removal -> !"buildscape:decorated_pot".equals(removal.id())).toList(),
                ContentRemovalPolicy.removals("minecraft1201"));
        assertTrue(ids(ContentRemovalPolicy.removals("minecraft1204")).contains("buildscape:decorated_pot"));
        assertTrue(VanillaReplacementAliases.forCluster("minecraft1201").stream()
                .noneMatch(alias -> "buildscape:decorated_pot".equals(alias.source())));
        for (String id : List.of("buildscape:tuff_bricks", "buildscape:copper_bulb", "buildscape:waxed_oxidized_copper_door",
                "buildscape:chiseled_copper", "buildscape:polished_tuff_wall")) {
            assertTrue(twins.contains(id), id);
        }
        // Vanilla 1.20.1 already has the 1.19/1.20 content, so those duplicates stay retired on 1.20.x.
        for (String id : List.of("buildscape:cherry_log", "buildscape:bamboo_block", "buildscape:sculk",
                "buildscape:pink_petal", "buildscape:mangrove_boat")) {
            assertTrue(ids(ContentRemovalPolicy.removals("minecraft1201")).contains(id), id);
        }
        var aliases = VanillaReplacementAliases.forCluster("minecraft1201");
        assertTrue(aliases.stream().noneMatch(alias -> twins.contains(alias.source())));
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:mangrove_boat", "minecraft:boat", false, false, true)));
    }

    @Test
    void onlyTheRunningClusterUsesTheDeclaredScope() {
        // Each version cluster maps to its own removal table and alias scope.
        assertEquals("minecraft1182", ContentRemovalPolicy.removalScope("minecraft1182"));
        assertSame(ContentRemovalPolicy.MINECRAFT_1182, ContentRemovalPolicy.removals("minecraft1182"));
        assertSame(ContentRemovalPolicy.MINECRAFT_1201, ContentRemovalPolicy.removals("minecraft1201"));
        assertSame(ContentRemovalPolicy.MINECRAFT_262, ContentRemovalPolicy.removals("minecraft262"));
        assertSame(ContentRemovalPolicy.MINECRAFT_263, ContentRemovalPolicy.removals("minecraft263"));
        assertSame(ContentRemovalPolicy.MINECRAFT_1211, ContentRemovalPolicy.removals("minecraft1211"));
        assertSame(ContentRemovalPolicy.MINECRAFT_1214, ContentRemovalPolicy.removals("minecraft1214"));
        assertSame(ContentRemovalPolicy.MINECRAFT_264, ContentRemovalPolicy.removals("minecraft264"));
        assertSame(VanillaReplacementAliases.ALL, VanillaReplacementAliases.forCluster("minecraft262"));
    }

    @Test
    void mudBlocksAreRetiredFrom120Onwards() {
        for (String path : List.of("mud", "packed_mud", "mud_bricks", "mud_brick_slab", "mud_brick_stairs",
                "mud_brick_wall")) {
            for (String cluster : List.of("minecraft1201", "minecraft1204", "minecraft1211", "minecraft1214")) {
                assertTrue(ContentRemovalPolicy.removals(cluster).contains(new ContentRemovalPolicy.Removal(
                        "buildscape:" + path, "block+item", "minecraft:" + path)), cluster + " " + path);
            }
        }
    }

    @Test
    void minecraft1214AddsTheVanilla1214Blocks() {
        var older = ids(ContentRemovalPolicy.MINECRAFT_1211);
        var newer = ids(ContentRemovalPolicy.MINECRAFT_1214);
        assertEquals(newer.size(), ContentRemovalPolicy.MINECRAFT_1214.size(), "Duplicate removal");
        assertEquals(older.size() + 31, newer.size());
        for (String path : List.of("pale_oak_planks", "closed_eyeblossom", "resin_bricks", "creaking_heart")) {
            assertTrue(newer.contains("buildscape:" + path), path);
            assertFalse(older.contains("buildscape:" + path), path);
        }
        assertTrue(ContentRemovalPolicy.MINECRAFT_1214.stream()
                .filter(removal -> removal.id().startsWith("buildscape:potted_pale_oak")
                        || removal.id().endsWith("_eyeblossom") && removal.id().contains("potted_"))
                .allMatch(removal -> removal.block() && !removal.item()));
    }

    @Test
    void minecraft264AddsItsOwnRemovalsAndKeepsBuildscapeOriginals() {
        var older = ids(ContentRemovalPolicy.MINECRAFT_263);
        var newer = ids(ContentRemovalPolicy.MINECRAFT_264);
        assertEquals(newer.size(), ContentRemovalPolicy.MINECRAFT_264.size(), "Duplicate removal");
        assertEquals(older.size() + 14, newer.size());
        var aliases = VanillaReplacementAliases.forCluster("minecraft264");
        var sources = new HashSet<String>();
        for (var alias : aliases) assertTrue(sources.add(alias.source()), "Duplicate alias: " + alias.source());

        for (String shape : List.of("slab", "stairs", "wall")) {
            for (String family : List.of("snow_brick", "packed_ice_brick")) {
                String source = "buildscape:" + family + "s_" + shape;
                assertTrue(newer.contains(source), source);
                assertFalse(older.contains(source), source);
                assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                        source, "minecraft:" + family + "_" + shape, true, true)), source);
            }
        }
        for (String path : List.of("calcite_slab", "calcite_stairs", "calcite_wall", "chiseled_packed_ice",
                "ice_crystal", "icicle", "packed_ice_bricks", "snow_bricks")) {
            assertTrue(newer.contains("buildscape:" + path), path);
            assertFalse(older.contains("buildscape:" + path), path);
            assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                    "buildscape:" + path, "minecraft:" + path, true, true)), path);
        }
        for (String path : List.of("calcite_pillar", "polished_packed_ice", "packed_ice_tiles", "packed_ice_pillar",
                "chiseled_packed_ice_bricks", "icicle_block", "packed_icicle_block", "icicle_cauldron")) {
            assertFalse(newer.contains("buildscape:" + path), path);
        }
    }

    @Test
    void poplarBoatEntityIsAliasedFrom263() {
        for (String cluster : List.of("minecraft263", "minecraft264")) {
            assertTrue(VanillaReplacementAliases.forCluster(cluster).contains(new VanillaReplacementAliases.Alias(
                    "buildscape:poplar_boat", "minecraft:poplar_boat", false, true, true)), cluster);
        }
    }

    @Test
    void copperRodIsRetiredInFavourOfTheLightningRodOnEveryCluster() {
        for (String cluster : List.of("minecraft1182", "minecraft1192", "minecraft1201", "minecraft1204",
                "minecraft1211", "minecraft1214", "minecraft262", "minecraft263", "minecraft264")) {
            assertTrue(ids(ContentRemovalPolicy.removals(cluster)).contains("buildscape:copper_rod"), cluster);
            assertTrue(VanillaReplacementAliases.forCluster(cluster).contains(new VanillaReplacementAliases.Alias(
                    "buildscape:copper_rod", "minecraft:lightning_rod", true, true)), cluster);
        }
        assertTrue(ContentRemovalPolicy.removes("minecraft1182", "copper_rod"));
        // The rest of the rod family and the other 4.1.3 content stay on 1.18.2.
        for (String path : List.of("waxed_copper_rod", "exposed_copper_rod", "waxed_oxidized_copper_rod", "cherry_log")) {
            assertFalse(ContentRemovalPolicy.removes("minecraft1182", path), path);
        }
    }

    @Test
    void buildscapeOriginalBlocksStayRegisteredOn26x() {
        for (String id : List.of("buildscape:sculk_pillar", "buildscape:sculk_slab", "buildscape:sculk_stairs",
                "buildscape:sculk_wall", "buildscape:sculk_vertical_slab", "buildscape:snowy_leaves")) {
            assertFalse(ids(ContentRemovalPolicy.MINECRAFT_262).contains(id), id);
            assertFalse(ids(ContentRemovalPolicy.MINECRAFT_263).contains(id), id);
        }
        assertTrue(ContentRemovalPolicy.MINECRAFT_262.stream().allMatch(removal -> removal.vanillaEquivalent() != null));
    }

    @Test
    void minecraft263AliasesCoverItsOwnRemovals() {
        var aliases = VanillaReplacementAliases.forCluster("minecraft263");
        assertEquals(VanillaReplacementAliases.ALL, aliases.subList(0, VanillaReplacementAliases.ALL.size()));
        var sources = new HashSet<String>();
        for (var alias : aliases) assertTrue(sources.add(alias.source()), "Duplicate alias: " + alias.source());

        var retiredIn262 = ids(ContentRemovalPolicy.MINECRAFT_262);
        for (var removal : ContentRemovalPolicy.MINECRAFT_263) {
            if (retiredIn262.contains(removal.id())) continue;
            boolean aliased = sources.contains(removal.id());
            assertEquals(removal.vanillaEquivalent() != null, aliased, removal.id());
        }
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:red_bush", "minecraft:red_shrub", true, true)));
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:poplar_boat", "minecraft:poplar_boat", false, true, true)));
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:white_cushion", "minecraft:white_cushion", false, true)));
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:potted_poplar_sapling", "minecraft:potted_poplar_sapling", true, false)));
        assertFalse(sources.contains("buildscape:potted_red_bush"));
        assertFalse(ids(ContentRemovalPolicy.MINECRAFT_263).contains("buildscape:potted_red_bush"));
    }

    @Test
    void savedCushionEntitiesBecomeVanillaCushionsFrom263() {
        for (String cluster : List.of("minecraft263", "minecraft264")) {
            assertTrue(VanillaReplacementAliases.forCluster(cluster).contains(new VanillaReplacementAliases.Alias(
                    "buildscape:cushion", "minecraft:cushion", false, false, true)), cluster);
        }
    }

    @Test
    void minecraft1192RetiresThe35Vanilla119BlocksAndKeeps1182Untouched() {
        var retired = ids(ContentRemovalPolicy.MINECRAFT_1192);
        assertEquals(36, ContentRemovalPolicy.MINECRAFT_1192.size());
        assertEquals(36, retired.size(), "Duplicate removal");
        assertEquals(1, ContentRemovalPolicy.MINECRAFT_1182.size());
        assertTrue(ContentRemovalPolicy.MINECRAFT_1192.containsAll(ContentRemovalPolicy.MINECRAFT_1182));
        assertSame(ContentRemovalPolicy.MINECRAFT_1192, ContentRemovalPolicy.removals("minecraft1192"));
        assertTrue(retired.contains("buildscape:sculk_sensor"));
        assertFalse(ids(ContentRemovalPolicy.MINECRAFT_1182).contains("buildscape:sculk_sensor"));
        for (String path : List.of("calcite_pillar", "mangrove_shelf", "mud_stairs")) {
            assertFalse(retired.contains("buildscape:" + path), path);
            assertFalse(ContentRemovalPolicy.removes("minecraft1192", path), path);
        }
        assertTrue(VanillaReplacementAliases.forCluster("minecraft1192").contains(new VanillaReplacementAliases.Alias(
                "buildscape:mangrove_boat", "minecraft:boat", false, false, true)));
    }
}
