package com.kingodogo.buildscape.registry;

import java.util.List;

/** Saved identifiers replaced by vanilla content, selected by VersionCluster. */
public final class VanillaReplacementAliases {
    public record Alias(String source, String target, boolean block, boolean item, boolean entity) {
        public Alias(String source, String target, boolean block, boolean item) {
            this(source, target, block, item, false);
        }
    }

    private VanillaReplacementAliases() {}

    public static List<Alias> forCluster(String cluster) {
        if ("minecraft1182".equals(cluster)) {
            return ContentRemovalPolicy.MINECRAFT_1182.stream()
                    .map(removal -> new Alias(removal.id(), removal.vanillaEquivalent(), removal.block(), removal.item()))
                    .toList();
        }
        java.util.List<Alias> base;
        if ("minecraft262".equals(cluster)) {
            base = ALL;
        } else if ("minecraft263".equals(cluster)) {
            base = MINECRAFT_263;
        } else if ("minecraft264".equals(cluster)) {
            base = MINECRAFT_264;
        } else {
            var list = new java.util.ArrayList<>(ContentRemovalPolicy.removals(cluster).stream()
                    .filter(removal -> removal.vanillaEquivalent() != null)
                    .map(removal -> new Alias(removal.id(), removal.vanillaEquivalent(),
                            removal.block(), removal.item()))
                    .toList());
            // 1.21.1 uses one boat entity type with wood variants; separate boat types arrived later.
            list.add(new Alias("buildscape:mangrove_boat", "minecraft:boat", false, false, true));
            base = list;
        }
        var autoAliases = ContentRemovalPolicy.getAutoRemovedAliases();
        if (autoAliases.isEmpty()) {
            return List.copyOf(base);
        }
        var aliases = new java.util.ArrayList<>(base);
        var seen = new java.util.HashSet<String>();
        for (var alias : base) {
            seen.add(alias.source());
        }
        autoAliases.forEach((source, target) -> {
            if (target != null && seen.add(source)) {
                aliases.add(new Alias(source, target, true, true));
            }
        });
        return List.copyOf(aliases);
    }

    public static final List<Alias> ALL = List.of(
            new Alias("buildscape:copper_trapdoor", "minecraft:copper_trapdoor", true, true),
            new Alias("buildscape:copper_door", "minecraft:copper_door", true, true),
            new Alias("buildscape:copper_grate", "minecraft:copper_grate", true, true),
            new Alias("buildscape:copper_bulb", "minecraft:copper_bulb", true, true),
            new Alias("buildscape:chiseled_copper", "minecraft:chiseled_copper", true, true),
            new Alias("buildscape:copper_rod", "minecraft:lightning_rod", true, true),
            new Alias("buildscape:copper_lantern", "minecraft:copper_lantern", true, true),
            new Alias("buildscape:copper_bars", "minecraft:copper_bars", true, true),
            new Alias("buildscape:copper_chain", "minecraft:copper_chain", true, true),
            new Alias("buildscape:exposed_copper_trapdoor", "minecraft:exposed_copper_trapdoor", true, true),
            new Alias("buildscape:exposed_copper_door", "minecraft:exposed_copper_door", true, true),
            new Alias("buildscape:exposed_copper_grate", "minecraft:exposed_copper_grate", true, true),
            new Alias("buildscape:exposed_copper_bulb", "minecraft:exposed_copper_bulb", true, true),
            new Alias("buildscape:exposed_chiseled_copper", "minecraft:exposed_chiseled_copper", true, true),
            new Alias("buildscape:exposed_copper_rod", "minecraft:exposed_lightning_rod", true, true),
            new Alias("buildscape:exposed_copper_lantern", "minecraft:exposed_copper_lantern", true, true),
            new Alias("buildscape:exposed_copper_bars", "minecraft:exposed_copper_bars", true, true),
            new Alias("buildscape:exposed_copper_chain", "minecraft:exposed_copper_chain", true, true),
            new Alias("buildscape:weathered_copper_trapdoor", "minecraft:weathered_copper_trapdoor", true, true),
            new Alias("buildscape:weathered_copper_door", "minecraft:weathered_copper_door", true, true),
            new Alias("buildscape:weathered_copper_grate", "minecraft:weathered_copper_grate", true, true),
            new Alias("buildscape:weathered_copper_bulb", "minecraft:weathered_copper_bulb", true, true),
            new Alias("buildscape:weathered_chiseled_copper", "minecraft:weathered_chiseled_copper", true, true),
            new Alias("buildscape:weathered_copper_rod", "minecraft:weathered_lightning_rod", true, true),
            new Alias("buildscape:weathered_copper_lantern", "minecraft:weathered_copper_lantern", true, true),
            new Alias("buildscape:weathered_copper_bars", "minecraft:weathered_copper_bars", true, true),
            new Alias("buildscape:weathered_copper_chain", "minecraft:weathered_copper_chain", true, true),
            new Alias("buildscape:oxidized_copper_trapdoor", "minecraft:oxidized_copper_trapdoor", true, true),
            new Alias("buildscape:oxidized_copper_door", "minecraft:oxidized_copper_door", true, true),
            new Alias("buildscape:oxidized_copper_grate", "minecraft:oxidized_copper_grate", true, true),
            new Alias("buildscape:oxidized_copper_bulb", "minecraft:oxidized_copper_bulb", true, true),
            new Alias("buildscape:oxidized_chiseled_copper", "minecraft:oxidized_chiseled_copper", true, true),
            new Alias("buildscape:oxidized_copper_rod", "minecraft:oxidized_lightning_rod", true, true),
            new Alias("buildscape:oxidized_copper_lantern", "minecraft:oxidized_copper_lantern", true, true),
            new Alias("buildscape:oxidized_copper_bars", "minecraft:oxidized_copper_bars", true, true),
            new Alias("buildscape:oxidized_copper_chain", "minecraft:oxidized_copper_chain", true, true),
            new Alias("buildscape:waxed_copper_trapdoor", "minecraft:waxed_copper_trapdoor", true, true),
            new Alias("buildscape:waxed_copper_door", "minecraft:waxed_copper_door", true, true),
            new Alias("buildscape:waxed_copper_grate", "minecraft:waxed_copper_grate", true, true),
            new Alias("buildscape:waxed_copper_bulb", "minecraft:waxed_copper_bulb", true, true),
            new Alias("buildscape:waxed_chiseled_copper", "minecraft:waxed_chiseled_copper", true, true),
            new Alias("buildscape:waxed_copper_rod", "minecraft:waxed_lightning_rod", true, true),
            new Alias("buildscape:waxed_copper_lantern", "minecraft:waxed_copper_lantern", true, true),
            new Alias("buildscape:waxed_copper_bars", "minecraft:waxed_copper_bars", true, true),
            new Alias("buildscape:waxed_exposed_copper_trapdoor", "minecraft:waxed_exposed_copper_trapdoor", true, true),
            new Alias("buildscape:waxed_exposed_copper_door", "minecraft:waxed_exposed_copper_door", true, true),
            new Alias("buildscape:waxed_exposed_copper_grate", "minecraft:waxed_exposed_copper_grate", true, true),
            new Alias("buildscape:waxed_exposed_copper_bulb", "minecraft:waxed_exposed_copper_bulb", true, true),
            new Alias("buildscape:waxed_exposed_chiseled_copper", "minecraft:waxed_exposed_chiseled_copper", true, true),
            new Alias("buildscape:waxed_exposed_copper_rod", "minecraft:waxed_exposed_lightning_rod", true, true),
            new Alias("buildscape:waxed_exposed_copper_lantern", "minecraft:waxed_exposed_copper_lantern", true, true),
            new Alias("buildscape:waxed_exposed_copper_bars", "minecraft:waxed_exposed_copper_bars", true, true),
            new Alias("buildscape:waxed_weathered_copper_trapdoor", "minecraft:waxed_weathered_copper_trapdoor", true, true),
            new Alias("buildscape:waxed_weathered_copper_door", "minecraft:waxed_weathered_copper_door", true, true),
            new Alias("buildscape:waxed_weathered_copper_grate", "minecraft:waxed_weathered_copper_grate", true, true),
            new Alias("buildscape:waxed_weathered_copper_bulb", "minecraft:waxed_weathered_copper_bulb", true, true),
            new Alias("buildscape:waxed_weathered_chiseled_copper", "minecraft:waxed_weathered_chiseled_copper", true, true),
            new Alias("buildscape:waxed_weathered_copper_rod", "minecraft:waxed_weathered_lightning_rod", true, true),
            new Alias("buildscape:waxed_weathered_copper_lantern", "minecraft:waxed_weathered_copper_lantern", true, true),
            new Alias("buildscape:waxed_weathered_copper_bars", "minecraft:waxed_weathered_copper_bars", true, true),
            new Alias("buildscape:waxed_oxidized_copper_trapdoor", "minecraft:waxed_oxidized_copper_trapdoor", true, true),
            new Alias("buildscape:waxed_oxidized_copper_door", "minecraft:waxed_oxidized_copper_door", true, true),
            new Alias("buildscape:waxed_oxidized_copper_grate", "minecraft:waxed_oxidized_copper_grate", true, true),
            new Alias("buildscape:waxed_oxidized_copper_bulb", "minecraft:waxed_oxidized_copper_bulb", true, true),
            new Alias("buildscape:waxed_oxidized_chiseled_copper", "minecraft:waxed_oxidized_chiseled_copper", true, true),
            new Alias("buildscape:waxed_oxidized_copper_rod", "minecraft:waxed_oxidized_lightning_rod", true, true),
            new Alias("buildscape:waxed_oxidized_copper_lantern", "minecraft:waxed_oxidized_copper_lantern", true, true),
            new Alias("buildscape:waxed_oxidized_copper_bars", "minecraft:waxed_oxidized_copper_bars", true, true),
            new Alias("buildscape:copper_torch", "minecraft:copper_torch", true, true),
            new Alias("buildscape:copper_wall_torch", "minecraft:copper_wall_torch", true, false),
            new Alias("buildscape:copper_nugget", "minecraft:copper_nugget", false, true),
            new Alias("buildscape:pearlescent_froglight", "minecraft:pearlescent_froglight", true, true),
            new Alias("buildscape:verdant_froglight", "minecraft:verdant_froglight", true, true),
            new Alias("buildscape:ochre_froglight", "minecraft:ochre_froglight", true, true),
            new Alias("buildscape:decorated_pot", "minecraft:decorated_pot", true, true),
            new Alias("buildscape:mangrove_button", "minecraft:mangrove_button", true, true),
            new Alias("buildscape:mangrove_door", "minecraft:mangrove_door", true, true),
            new Alias("buildscape:mangrove_fence", "minecraft:mangrove_fence", true, true),
            new Alias("buildscape:mangrove_fence_gate", "minecraft:mangrove_fence_gate", true, true),
            new Alias("buildscape:mangrove_pressure_plate", "minecraft:mangrove_pressure_plate", true, true),
            new Alias("buildscape:mangrove_shelf", "minecraft:mangrove_shelf", true, true),
            new Alias("buildscape:mangrove_sign", "minecraft:mangrove_sign", true, true),
            new Alias("buildscape:mangrove_slab", "minecraft:mangrove_slab", true, true),
            new Alias("buildscape:mangrove_stairs", "minecraft:mangrove_stairs", true, true),
            new Alias("buildscape:mangrove_trapdoor", "minecraft:mangrove_trapdoor", true, true),
            new Alias("buildscape:mangrove_wall_sign", "minecraft:mangrove_wall_sign", true, false),
            new Alias("buildscape:cherry_button", "minecraft:cherry_button", true, true),
            new Alias("buildscape:cherry_door", "minecraft:cherry_door", true, true),
            new Alias("buildscape:cherry_fence", "minecraft:cherry_fence", true, true),
            new Alias("buildscape:cherry_fence_gate", "minecraft:cherry_fence_gate", true, true),
            new Alias("buildscape:cherry_pressure_plate", "minecraft:cherry_pressure_plate", true, true),
            new Alias("buildscape:cherry_shelf", "minecraft:cherry_shelf", true, true),
            new Alias("buildscape:cherry_slab", "minecraft:cherry_slab", true, true),
            new Alias("buildscape:cherry_stairs", "minecraft:cherry_stairs", true, true),
            new Alias("buildscape:cherry_trapdoor", "minecraft:cherry_trapdoor", true, true),
            new Alias("buildscape:pale_oak_button", "minecraft:pale_oak_button", true, true),
            new Alias("buildscape:pale_oak_door", "minecraft:pale_oak_door", true, true),
            new Alias("buildscape:pale_oak_fence", "minecraft:pale_oak_fence", true, true),
            new Alias("buildscape:pale_oak_fence_gate", "minecraft:pale_oak_fence_gate", true, true),
            new Alias("buildscape:pale_oak_pressure_plate", "minecraft:pale_oak_pressure_plate", true, true),
            new Alias("buildscape:pale_oak_shelf", "minecraft:pale_oak_shelf", true, true),
            new Alias("buildscape:pale_oak_slab", "minecraft:pale_oak_slab", true, true),
            new Alias("buildscape:pale_oak_stairs", "minecraft:pale_oak_stairs", true, true),
            new Alias("buildscape:pale_oak_trapdoor", "minecraft:pale_oak_trapdoor", true, true),
            new Alias("buildscape:bamboo_door", "minecraft:bamboo_door", true, true),
            new Alias("buildscape:bamboo_trapdoor", "minecraft:bamboo_trapdoor", true, true),
            new Alias("buildscape:bamboo_sign", "minecraft:bamboo_sign", true, true),
            new Alias("buildscape:bamboo_wall_sign", "minecraft:bamboo_wall_sign", true, false),
            new Alias("buildscape:bamboo_shelf", "minecraft:bamboo_shelf", true, true),
            new Alias("buildscape:bush", "minecraft:bush", true, true),
            new Alias("buildscape:dry_grass", "minecraft:short_dry_grass", true, true),
            new Alias("buildscape:tall_dry_grass", "minecraft:tall_dry_grass", true, true),
            new Alias("buildscape:firefly_bush", "minecraft:firefly_bush", true, true),
            new Alias("buildscape:wildflowers", "minecraft:wildflowers", true, true),
            new Alias("buildscape:pink_petal", "minecraft:pink_petals", true, true),
            new Alias("buildscape:open_eyeblossom", "minecraft:open_eyeblossom", true, true),
            new Alias("buildscape:closed_eyeblossom", "minecraft:closed_eyeblossom", true, true),
            new Alias("buildscape:leaf_litter", "minecraft:leaf_litter", true, true),
            new Alias("buildscape:cactus_flower", "minecraft:cactus_flower", true, true),
            new Alias("buildscape:golden_dandelion", "minecraft:golden_dandelion", true, true),
            new Alias("buildscape:potted_open_eyeblossom", "minecraft:potted_open_eyeblossom", true, false),
            new Alias("buildscape:potted_closed_eyeblossom", "minecraft:potted_closed_eyeblossom", true, false),
            new Alias("buildscape:potted_golden_dandelion", "minecraft:potted_golden_dandelion", true, false),
            new Alias("buildscape:chiseled_cinnabar", "minecraft:chiseled_cinnabar", true, true),
            new Alias("buildscape:chiseled_sulfur", "minecraft:chiseled_sulfur", true, true),
            new Alias("buildscape:chiseled_tuff", "minecraft:chiseled_tuff", true, true),
            new Alias("buildscape:chiseled_tuff_bricks", "minecraft:chiseled_tuff_bricks", true, true),
            new Alias("buildscape:cinnabar", "minecraft:cinnabar", true, true),
            new Alias("buildscape:cinnabar_bricks", "minecraft:cinnabar_bricks", true, true),
            new Alias("buildscape:cinnabar_bricks_slab", "minecraft:cinnabar_brick_slab", true, true),
            new Alias("buildscape:cinnabar_bricks_stairs", "minecraft:cinnabar_brick_stairs", true, true),
            new Alias("buildscape:cinnabar_bricks_wall", "minecraft:cinnabar_brick_wall", true, true),
            new Alias("buildscape:cinnabar_slab", "minecraft:cinnabar_slab", true, true),
            new Alias("buildscape:cinnabar_stairs", "minecraft:cinnabar_stairs", true, true),
            new Alias("buildscape:cinnabar_wall", "minecraft:cinnabar_wall", true, true),
            new Alias("buildscape:polished_cinnabar", "minecraft:polished_cinnabar", true, true),
            new Alias("buildscape:polished_cinnabar_slab", "minecraft:polished_cinnabar_slab", true, true),
            new Alias("buildscape:polished_cinnabar_stairs", "minecraft:polished_cinnabar_stairs", true, true),
            new Alias("buildscape:polished_cinnabar_wall", "minecraft:polished_cinnabar_wall", true, true),
            new Alias("buildscape:polished_sulfur", "minecraft:polished_sulfur", true, true),
            new Alias("buildscape:polished_sulfur_slab", "minecraft:polished_sulfur_slab", true, true),
            new Alias("buildscape:polished_sulfur_stairs", "minecraft:polished_sulfur_stairs", true, true),
            new Alias("buildscape:polished_sulfur_wall", "minecraft:polished_sulfur_wall", true, true),
            new Alias("buildscape:polished_tuff", "minecraft:polished_tuff", true, true),
            new Alias("buildscape:polished_tuff_slab", "minecraft:polished_tuff_slab", true, true),
            new Alias("buildscape:polished_tuff_stairs", "minecraft:polished_tuff_stairs", true, true),
            new Alias("buildscape:polished_tuff_wall", "minecraft:polished_tuff_wall", true, true),
            new Alias("buildscape:potent_sulfur", "minecraft:potent_sulfur", true, true),
            new Alias("buildscape:sulfur", "minecraft:sulfur", true, true),
            new Alias("buildscape:sulfur_bricks", "minecraft:sulfur_bricks", true, true),
            new Alias("buildscape:sulfur_bricks_slab", "minecraft:sulfur_brick_slab", true, true),
            new Alias("buildscape:sulfur_bricks_stairs", "minecraft:sulfur_brick_stairs", true, true),
            new Alias("buildscape:sulfur_bricks_wall", "minecraft:sulfur_brick_wall", true, true),
            new Alias("buildscape:sulfur_slab", "minecraft:sulfur_slab", true, true),
            new Alias("buildscape:sulfur_spike", "minecraft:sulfur_spike", true, true),
            new Alias("buildscape:sulfur_stairs", "minecraft:sulfur_stairs", true, true),
            new Alias("buildscape:sulfur_wall", "minecraft:sulfur_wall", true, true),
            new Alias("buildscape:tuff_brick_slab", "minecraft:tuff_brick_slab", true, true),
            new Alias("buildscape:tuff_brick_stairs", "minecraft:tuff_brick_stairs", true, true),
            new Alias("buildscape:tuff_brick_wall", "minecraft:tuff_brick_wall", true, true),
            new Alias("buildscape:tuff_bricks", "minecraft:tuff_bricks", true, true),
            new Alias("buildscape:tuff_slab", "minecraft:tuff_slab", true, true),
            new Alias("buildscape:tuff_stairs", "minecraft:tuff_stairs", true, true),
            new Alias("buildscape:tuff_wall", "minecraft:tuff_wall", true, true),
            new Alias("buildscape:sculk", "minecraft:sculk", true, true),
            new Alias("buildscape:sculk_catalyst", "minecraft:sculk_catalyst", true, true),
            new Alias("buildscape:sculk_sensor", "minecraft:sculk_sensor", true, true),
            new Alias("buildscape:sculk_shrieker", "minecraft:sculk_shrieker", true, true),
            new Alias("buildscape:sculk_vein", "minecraft:sculk_vein", true, true),
            new Alias("buildscape:mangrove_leaves", "minecraft:mangrove_leaves", true, true),
            new Alias("buildscape:mangrove_log", "minecraft:mangrove_log", true, true),
            new Alias("buildscape:mangrove_planks", "minecraft:mangrove_planks", true, true),
            new Alias("buildscape:mangrove_propagule", "minecraft:mangrove_propagule", true, true),
            new Alias("buildscape:mangrove_roots", "minecraft:mangrove_roots", true, true),
            new Alias("buildscape:mangrove_wood", "minecraft:mangrove_wood", true, true),
            new Alias("buildscape:muddy_mangrove_roots", "minecraft:muddy_mangrove_roots", true, true),
            new Alias("buildscape:potted_mangrove_propagule", "minecraft:potted_mangrove_propagule", true, false),
            new Alias("buildscape:stripped_mangrove_log", "minecraft:stripped_mangrove_log", true, true),
            new Alias("buildscape:stripped_mangrove_wood", "minecraft:stripped_mangrove_wood", true, true),
            new Alias("buildscape:cherry_leaves", "minecraft:cherry_leaves", true, true),
            new Alias("buildscape:cherry_log", "minecraft:cherry_log", true, true),
            new Alias("buildscape:cherry_planks", "minecraft:cherry_planks", true, true),
            new Alias("buildscape:cherry_sapling", "minecraft:cherry_sapling", true, true),
            new Alias("buildscape:cherry_wood", "minecraft:cherry_wood", true, true),
            new Alias("buildscape:potted_cherry_sapling", "minecraft:potted_cherry_sapling", true, false),
            new Alias("buildscape:stripped_cherry_log", "minecraft:stripped_cherry_log", true, true),
            new Alias("buildscape:stripped_cherry_wood", "minecraft:stripped_cherry_wood", true, true),
            new Alias("buildscape:pale_oak_leaves", "minecraft:pale_oak_leaves", true, true),
            new Alias("buildscape:pale_oak_log", "minecraft:pale_oak_log", true, true),
            new Alias("buildscape:pale_oak_planks", "minecraft:pale_oak_planks", true, true),
            new Alias("buildscape:pale_oak_sapling", "minecraft:pale_oak_sapling", true, true),
            new Alias("buildscape:pale_oak_wood", "minecraft:pale_oak_wood", true, true),
            new Alias("buildscape:potted_pale_oak_sapling", "minecraft:potted_pale_oak_sapling", true, false),
            new Alias("buildscape:stripped_pale_oak_log", "minecraft:stripped_pale_oak_log", true, true),
            new Alias("buildscape:stripped_pale_oak_wood", "minecraft:stripped_pale_oak_wood", true, true),
            new Alias("buildscape:bamboo_block", "minecraft:bamboo_block", true, true),
            new Alias("buildscape:stripped_bamboo_block", "minecraft:stripped_bamboo_block", true, true),
            new Alias("buildscape:copper_chest", "minecraft:copper_chest", true, true),
            new Alias("buildscape:exposed_copper_chest", "minecraft:exposed_copper_chest", true, true),
            new Alias("buildscape:weathered_copper_chest", "minecraft:weathered_copper_chest", true, true),
            new Alias("buildscape:oxidized_copper_chest", "minecraft:oxidized_copper_chest", true, true),
            new Alias("buildscape:waxed_copper_chest", "minecraft:waxed_copper_chest", true, true),
            new Alias("buildscape:waxed_exposed_copper_chest", "minecraft:waxed_exposed_copper_chest", true, true),
            new Alias("buildscape:waxed_weathered_copper_chest", "minecraft:waxed_weathered_copper_chest", true, true),
            new Alias("buildscape:waxed_oxidized_copper_chest", "minecraft:waxed_oxidized_copper_chest", true, true),
            new Alias("buildscape:mangrove_boat", "minecraft:mangrove_boat", false, true, true),
            new Alias("buildscape:acacia_shelf", "minecraft:acacia_shelf", true, true),
            new Alias("buildscape:birch_shelf", "minecraft:birch_shelf", true, true),
            new Alias("buildscape:crimson_shelf", "minecraft:crimson_shelf", true, true),
            new Alias("buildscape:dark_oak_shelf", "minecraft:dark_oak_shelf", true, true),
            new Alias("buildscape:jungle_shelf", "minecraft:jungle_shelf", true, true),
            new Alias("buildscape:oak_shelf", "minecraft:oak_shelf", true, true),
            new Alias("buildscape:spruce_shelf", "minecraft:spruce_shelf", true, true),
            new Alias("buildscape:warped_shelf", "minecraft:warped_shelf", true, true),
            new Alias("buildscape:creaking_heart", "minecraft:creaking_heart", true, true),
            new Alias("buildscape:resin_clump", "minecraft:resin_clump", true, true),
            new Alias("buildscape:resin_block", "minecraft:resin_block", true, true),
            new Alias("buildscape:resin_bricks", "minecraft:resin_bricks", true, true),
            new Alias("buildscape:resin_brick_slab", "minecraft:resin_brick_slab", true, true),
            new Alias("buildscape:resin_brick_stairs", "minecraft:resin_brick_stairs", true, true),
            new Alias("buildscape:resin_brick_wall", "minecraft:resin_brick_wall", true, true),
            new Alias("buildscape:chiseled_resin_bricks", "minecraft:chiseled_resin_bricks", true, true),
            new Alias("buildscape:mud", "minecraft:mud", true, true),
            new Alias("buildscape:packed_mud", "minecraft:packed_mud", true, true),
            new Alias("buildscape:mud_bricks", "minecraft:mud_bricks", true, true),
            new Alias("buildscape:mud_brick_stairs", "minecraft:mud_brick_stairs", true, true),
            new Alias("buildscape:mud_brick_slab", "minecraft:mud_brick_slab", true, true),
            new Alias("buildscape:mud_brick_wall", "minecraft:mud_brick_wall", true, true),
            new Alias("buildscape:pale_moss_carpet", "minecraft:pale_moss_carpet", true, true),
            new Alias("buildscape:pale_hanging_moss", "minecraft:pale_hanging_moss", true, true),
            new Alias("buildscape:pale_moss_block", "minecraft:pale_moss_block", true, true)
    );

    /** The 26.2 aliases plus the content 26.3 retired in favour of its own vanilla additions. */
    public static final List<Alias> MINECRAFT_263;

    static {
        var aliases = new java.util.ArrayList<>(ALL);
        var retiredBefore = ContentRemovalPolicy.MINECRAFT_262.stream().map(ContentRemovalPolicy.Removal::id)
                .collect(java.util.stream.Collectors.toSet());
        for (var removal : ContentRemovalPolicy.MINECRAFT_263) {
            if (retiredBefore.contains(removal.id()) || removal.vanillaEquivalent() == null) continue;
            // Vanilla 26.3 cushions are entities placed by an item; only the item has a vanilla twin.
            boolean block = removal.block() && !removal.id().endsWith("_cushion");
            boolean entity = removal.id().equals("buildscape:poplar_boat");
            aliases.add(new Alias(removal.id(), removal.vanillaEquivalent(), block, removal.item(), entity));
        }
        // Saved cushion entities become vanilla cushion entities; there is no retired block or item of this name.
        aliases.add(new Alias("buildscape:cushion", "minecraft:cushion", false, false, true));
        MINECRAFT_263 = List.copyOf(aliases);
    }

    /** The 26.3 aliases plus the content 26.4 retired in favour of its own vanilla additions. */
    public static final List<Alias> MINECRAFT_264;

    static {
        var aliases = new java.util.ArrayList<>(MINECRAFT_263);
        var retiredBefore = ContentRemovalPolicy.MINECRAFT_263.stream().map(ContentRemovalPolicy.Removal::id)
                .collect(java.util.stream.Collectors.toSet());
        for (var removal : ContentRemovalPolicy.MINECRAFT_264) {
            if (retiredBefore.contains(removal.id()) || removal.vanillaEquivalent() == null) continue;
            aliases.add(new Alias(removal.id(), removal.vanillaEquivalent(), removal.block(), removal.item()));
        }
        MINECRAFT_264 = List.copyOf(aliases);
    }
}
