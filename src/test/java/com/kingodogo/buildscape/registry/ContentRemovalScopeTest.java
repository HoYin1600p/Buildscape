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
                ContentRemovalPolicy.removals("minecraft1201"));
        for (String id : List.of("buildscape:tuff_bricks", "buildscape:copper_bulb", "buildscape:waxed_oxidized_copper_door",
                "buildscape:chiseled_copper", "buildscape:polished_tuff_wall")) {
            assertTrue(twins.contains(id), id);
        }
        // Vanilla 1.20.1 already has the 1.19/1.20 content, so those duplicates stay retired on 1.20.x.
        for (String id : List.of("buildscape:cherry_log", "buildscape:bamboo_block", "buildscape:sculk",
                "buildscape:pink_petal", "buildscape:decorated_pot", "buildscape:mangrove_boat")) {
            assertTrue(ids(ContentRemovalPolicy.removals("minecraft1201")).contains(id), id);
        }
        var aliases = VanillaReplacementAliases.forCluster("minecraft1201");
        assertTrue(aliases.stream().noneMatch(alias -> twins.contains(alias.source())));
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:mangrove_boat", "minecraft:boat", false, false, true)));
    }

    @Test
    void otherClustersKeepTheirOwnTable() {
        assertEquals("minecraft1182", ContentRemovalPolicy.removalScope("minecraft1182"));
        assertEquals("minecraft262", ContentRemovalPolicy.removalScope("minecraft262"));
        assertEquals("minecraft263", ContentRemovalPolicy.removalScope("minecraft263"));
        assertSame(ContentRemovalPolicy.MINECRAFT_1211, ContentRemovalPolicy.removals("minecraft1211"));
        assertSame(VanillaReplacementAliases.ALL, VanillaReplacementAliases.forCluster("minecraft262"));
    }

    @Test
    void copperRodIsRetiredInFavourOfTheLightningRodOnEveryCluster() {
        for (String cluster : List.of("minecraft1182", "minecraft1201", "minecraft1211", "minecraft262", "minecraft263")) {
            assertTrue(ids(ContentRemovalPolicy.removals(cluster)).contains("buildscape:copper_rod"), cluster);
            assertTrue(VanillaReplacementAliases.forCluster(cluster).contains(new VanillaReplacementAliases.Alias(
                    "buildscape:copper_rod", "minecraft:lightning_rod", true, true)), cluster);
        }
        assertTrue(ContentRemovalPolicy.removes("minecraft1182", "copper_rod"));
        // The rest of the rod family and the other 4.1.3 content stay on 1.18.2/1.19.2.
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
                "buildscape:poplar_boat", "minecraft:poplar_boat", false, true)));
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:white_cushion", "minecraft:white_cushion", false, true)));
        assertTrue(aliases.contains(new VanillaReplacementAliases.Alias(
                "buildscape:potted_poplar_sapling", "minecraft:potted_poplar_sapling", true, false)));
        assertFalse(sources.contains("buildscape:potted_red_bush"));
    }
}
