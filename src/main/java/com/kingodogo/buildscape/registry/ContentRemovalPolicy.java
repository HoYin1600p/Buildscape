package com.kingodogo.buildscape.registry;

import java.util.List;

/** Cluster removal manifests. Keep these tables synchronized with sync/removals*.json. */
public final class ContentRemovalPolicy {
    public record Removal(String id, String kind, String vanillaEquivalent) {
        public boolean block() { return kind.contains("block"); }
        public boolean item() { return kind.contains("item"); }
    }

    private ContentRemovalPolicy() {}

    public static final List<Removal> MINECRAFT_1211 = List.of(
            new Removal("buildscape:bamboo_block", "block+item", "minecraft:bamboo_block"),
            new Removal("buildscape:bamboo_button", "block+item", "minecraft:bamboo_button"),
            new Removal("buildscape:bamboo_chest_raft", "item", "minecraft:bamboo_chest_raft"),
            new Removal("buildscape:bamboo_door", "block+item", "minecraft:bamboo_door"),
            new Removal("buildscape:bamboo_fence", "block+item", "minecraft:bamboo_fence"),
            new Removal("buildscape:bamboo_fence_gate", "block+item", "minecraft:bamboo_fence_gate"),
            new Removal("buildscape:bamboo_hanging_sign", "block+item", "minecraft:bamboo_hanging_sign"),
            new Removal("buildscape:bamboo_mosaic", "block+item", "minecraft:bamboo_mosaic"),
            new Removal("buildscape:bamboo_mosaic_slab", "block+item", "minecraft:bamboo_mosaic_slab"),
            new Removal("buildscape:bamboo_mosaic_stairs", "block+item", "minecraft:bamboo_mosaic_stairs"),
            new Removal("buildscape:bamboo_planks", "block+item", "minecraft:bamboo_planks"),
            new Removal("buildscape:bamboo_pressure_plate", "block+item", "minecraft:bamboo_pressure_plate"),
            new Removal("buildscape:bamboo_raft", "item", "minecraft:bamboo_raft"),
            new Removal("buildscape:bamboo_sign", "block+item", "minecraft:bamboo_sign"),
            new Removal("buildscape:bamboo_slab", "block+item", "minecraft:bamboo_slab"),
            new Removal("buildscape:bamboo_stairs", "block+item", "minecraft:bamboo_stairs"),
            new Removal("buildscape:bamboo_trapdoor", "block+item", "minecraft:bamboo_trapdoor"),
            new Removal("buildscape:bamboo_wall_hanging_sign", "block", "minecraft:bamboo_wall_hanging_sign"),
            new Removal("buildscape:bamboo_wall_sign", "block", "minecraft:bamboo_wall_sign"),
            new Removal("buildscape:cherry_boat", "item", "minecraft:cherry_boat"),
            new Removal("buildscape:cherry_button", "block+item", "minecraft:cherry_button"),
            new Removal("buildscape:cherry_chest_boat", "item", "minecraft:cherry_chest_boat"),
            new Removal("buildscape:cherry_door", "block+item", "minecraft:cherry_door"),
            new Removal("buildscape:cherry_fence", "block+item", "minecraft:cherry_fence"),
            new Removal("buildscape:cherry_fence_gate", "block+item", "minecraft:cherry_fence_gate"),
            new Removal("buildscape:cherry_hanging_sign", "block+item", "minecraft:cherry_hanging_sign"),
            new Removal("buildscape:cherry_leaves", "block+item", "minecraft:cherry_leaves"),
            new Removal("buildscape:cherry_log", "block+item", "minecraft:cherry_log"),
            new Removal("buildscape:cherry_planks", "block+item", "minecraft:cherry_planks"),
            new Removal("buildscape:cherry_pressure_plate", "block+item", "minecraft:cherry_pressure_plate"),
            new Removal("buildscape:cherry_sapling", "block+item", "minecraft:cherry_sapling"),
            new Removal("buildscape:cherry_sign", "block+item", "minecraft:cherry_sign"),
            new Removal("buildscape:cherry_slab", "block+item", "minecraft:cherry_slab"),
            new Removal("buildscape:cherry_stairs", "block+item", "minecraft:cherry_stairs"),
            new Removal("buildscape:cherry_trapdoor", "block+item", "minecraft:cherry_trapdoor"),
            new Removal("buildscape:cherry_wall_hanging_sign", "block", "minecraft:cherry_wall_hanging_sign"),
            new Removal("buildscape:cherry_wall_sign", "block", "minecraft:cherry_wall_sign"),
            new Removal("buildscape:cherry_wood", "block+item", "minecraft:cherry_wood"),
            new Removal("buildscape:chiseled_copper", "block+item", "minecraft:chiseled_copper"),
            new Removal("buildscape:chiseled_tuff", "block+item", "minecraft:chiseled_tuff"),
            new Removal("buildscape:chiseled_tuff_bricks", "block+item", "minecraft:chiseled_tuff_bricks"),
            new Removal("buildscape:copper_bulb", "block+item", "minecraft:copper_bulb"),
            new Removal("buildscape:copper_door", "block+item", "minecraft:copper_door"),
            new Removal("buildscape:copper_grate", "block+item", "minecraft:copper_grate"),
            new Removal("buildscape:copper_rod", "block+item", "minecraft:lightning_rod"),
            new Removal("buildscape:copper_trapdoor", "block+item", "minecraft:copper_trapdoor"),
            new Removal("buildscape:decorated_pot", "block+item", "minecraft:decorated_pot"),
            new Removal("buildscape:exposed_chiseled_copper", "block+item", "minecraft:exposed_chiseled_copper"),
            new Removal("buildscape:exposed_copper_bulb", "block+item", "minecraft:exposed_copper_bulb"),
            new Removal("buildscape:exposed_copper_door", "block+item", "minecraft:exposed_copper_door"),
            new Removal("buildscape:exposed_copper_grate", "block+item", "minecraft:exposed_copper_grate"),
            new Removal("buildscape:exposed_copper_trapdoor", "block+item", "minecraft:exposed_copper_trapdoor"),
            new Removal("buildscape:mangrove_boat", "item", "minecraft:mangrove_boat"),
            new Removal("buildscape:mangrove_button", "block+item", "minecraft:mangrove_button"),
            new Removal("buildscape:mangrove_chest_boat", "item", "minecraft:mangrove_chest_boat"),
            new Removal("buildscape:mangrove_door", "block+item", "minecraft:mangrove_door"),
            new Removal("buildscape:mangrove_fence", "block+item", "minecraft:mangrove_fence"),
            new Removal("buildscape:mangrove_fence_gate", "block+item", "minecraft:mangrove_fence_gate"),
            new Removal("buildscape:mangrove_hanging_sign", "block+item", "minecraft:mangrove_hanging_sign"),
            new Removal("buildscape:mangrove_leaves", "block+item", "minecraft:mangrove_leaves"),
            new Removal("buildscape:mangrove_log", "block+item", "minecraft:mangrove_log"),
            new Removal("buildscape:mangrove_planks", "block+item", "minecraft:mangrove_planks"),
            new Removal("buildscape:mangrove_pressure_plate", "block+item", "minecraft:mangrove_pressure_plate"),
            new Removal("buildscape:mangrove_propagule", "block+item", "minecraft:mangrove_propagule"),
            new Removal("buildscape:mangrove_roots", "block+item", "minecraft:mangrove_roots"),
            new Removal("buildscape:mangrove_sign", "block+item", "minecraft:mangrove_sign"),
            new Removal("buildscape:mangrove_slab", "block+item", "minecraft:mangrove_slab"),
            new Removal("buildscape:mangrove_stairs", "block+item", "minecraft:mangrove_stairs"),
            new Removal("buildscape:mangrove_trapdoor", "block+item", "minecraft:mangrove_trapdoor"),
            new Removal("buildscape:mangrove_wall_hanging_sign", "block", "minecraft:mangrove_wall_hanging_sign"),
            new Removal("buildscape:mangrove_wall_sign", "block", "minecraft:mangrove_wall_sign"),
            new Removal("buildscape:mangrove_wood", "block+item", "minecraft:mangrove_wood"),
            new Removal("buildscape:mud", "block+item", "minecraft:mud"),
            new Removal("buildscape:mud_brick_slab", "block+item", "minecraft:mud_brick_slab"),
            new Removal("buildscape:mud_brick_stairs", "block+item", "minecraft:mud_brick_stairs"),
            new Removal("buildscape:mud_brick_wall", "block+item", "minecraft:mud_brick_wall"),
            new Removal("buildscape:mud_bricks", "block+item", "minecraft:mud_bricks"),
            new Removal("buildscape:muddy_mangrove_roots", "block+item", "minecraft:muddy_mangrove_roots"),
            new Removal("buildscape:ochre_froglight", "block+item", "minecraft:ochre_froglight"),
            new Removal("buildscape:packed_mud", "block+item", "minecraft:packed_mud"),
            new Removal("buildscape:oxidized_chiseled_copper", "block+item", "minecraft:oxidized_chiseled_copper"),
            new Removal("buildscape:oxidized_copper_bulb", "block+item", "minecraft:oxidized_copper_bulb"),
            new Removal("buildscape:oxidized_copper_door", "block+item", "minecraft:oxidized_copper_door"),
            new Removal("buildscape:oxidized_copper_grate", "block+item", "minecraft:oxidized_copper_grate"),
            new Removal("buildscape:oxidized_copper_trapdoor", "block+item", "minecraft:oxidized_copper_trapdoor"),
            new Removal("buildscape:pearlescent_froglight", "block+item", "minecraft:pearlescent_froglight"),
            new Removal("buildscape:pink_petal", "block+item", "minecraft:pink_petals"),
            new Removal("buildscape:polished_tuff", "block+item", "minecraft:polished_tuff"),
            new Removal("buildscape:polished_tuff_slab", "block+item", "minecraft:polished_tuff_slab"),
            new Removal("buildscape:polished_tuff_stairs", "block+item", "minecraft:polished_tuff_stairs"),
            new Removal("buildscape:polished_tuff_wall", "block+item", "minecraft:polished_tuff_wall"),
            new Removal("buildscape:potted_cherry_sapling", "block", "minecraft:potted_cherry_sapling"),
            new Removal("buildscape:potted_mangrove_propagule", "block", "minecraft:potted_mangrove_propagule"),
            new Removal("buildscape:sculk", "block+item", "minecraft:sculk"),
            new Removal("buildscape:sculk_catalyst", "block+item", "minecraft:sculk_catalyst"),
            new Removal("buildscape:sculk_sensor", "block+item", "minecraft:sculk_sensor"),
            new Removal("buildscape:sculk_shrieker", "block+item", "minecraft:sculk_shrieker"),
            new Removal("buildscape:sculk_vein", "block+item", "minecraft:sculk_vein"),
            new Removal("buildscape:stripped_bamboo_block", "block+item", "minecraft:stripped_bamboo_block"),
            new Removal("buildscape:stripped_cherry_log", "block+item", "minecraft:stripped_cherry_log"),
            new Removal("buildscape:stripped_cherry_wood", "block+item", "minecraft:stripped_cherry_wood"),
            new Removal("buildscape:stripped_mangrove_log", "block+item", "minecraft:stripped_mangrove_log"),
            new Removal("buildscape:stripped_mangrove_wood", "block+item", "minecraft:stripped_mangrove_wood"),
            new Removal("buildscape:tuff_brick_slab", "block+item", "minecraft:tuff_brick_slab"),
            new Removal("buildscape:tuff_brick_stairs", "block+item", "minecraft:tuff_brick_stairs"),
            new Removal("buildscape:tuff_brick_wall", "block+item", "minecraft:tuff_brick_wall"),
            new Removal("buildscape:tuff_bricks", "block+item", "minecraft:tuff_bricks"),
            new Removal("buildscape:tuff_slab", "block+item", "minecraft:tuff_slab"),
            new Removal("buildscape:tuff_stairs", "block+item", "minecraft:tuff_stairs"),
            new Removal("buildscape:tuff_wall", "block+item", "minecraft:tuff_wall"),
            new Removal("buildscape:verdant_froglight", "block+item", "minecraft:verdant_froglight"),
            new Removal("buildscape:waxed_chiseled_copper", "block+item", "minecraft:waxed_chiseled_copper"),
            new Removal("buildscape:waxed_copper_bulb", "block+item", "minecraft:waxed_copper_bulb"),
            new Removal("buildscape:waxed_copper_door", "block+item", "minecraft:waxed_copper_door"),
            new Removal("buildscape:waxed_copper_grate", "block+item", "minecraft:waxed_copper_grate"),
            new Removal("buildscape:waxed_copper_trapdoor", "block+item", "minecraft:waxed_copper_trapdoor"),
            new Removal("buildscape:waxed_exposed_chiseled_copper", "block+item", "minecraft:waxed_exposed_chiseled_copper"),
            new Removal("buildscape:waxed_exposed_copper_bulb", "block+item", "minecraft:waxed_exposed_copper_bulb"),
            new Removal("buildscape:waxed_exposed_copper_door", "block+item", "minecraft:waxed_exposed_copper_door"),
            new Removal("buildscape:waxed_exposed_copper_grate", "block+item", "minecraft:waxed_exposed_copper_grate"),
            new Removal("buildscape:waxed_exposed_copper_trapdoor", "block+item", "minecraft:waxed_exposed_copper_trapdoor"),
            new Removal("buildscape:waxed_oxidized_chiseled_copper", "block+item", "minecraft:waxed_oxidized_chiseled_copper"),
            new Removal("buildscape:waxed_oxidized_copper_bulb", "block+item", "minecraft:waxed_oxidized_copper_bulb"),
            new Removal("buildscape:waxed_oxidized_copper_door", "block+item", "minecraft:waxed_oxidized_copper_door"),
            new Removal("buildscape:waxed_oxidized_copper_grate", "block+item", "minecraft:waxed_oxidized_copper_grate"),
            new Removal("buildscape:waxed_oxidized_copper_trapdoor", "block+item", "minecraft:waxed_oxidized_copper_trapdoor"),
            new Removal("buildscape:waxed_weathered_chiseled_copper", "block+item", "minecraft:waxed_weathered_chiseled_copper"),
            new Removal("buildscape:waxed_weathered_copper_bulb", "block+item", "minecraft:waxed_weathered_copper_bulb"),
            new Removal("buildscape:waxed_weathered_copper_door", "block+item", "minecraft:waxed_weathered_copper_door"),
            new Removal("buildscape:waxed_weathered_copper_grate", "block+item", "minecraft:waxed_weathered_copper_grate"),
            new Removal("buildscape:waxed_weathered_copper_trapdoor", "block+item", "minecraft:waxed_weathered_copper_trapdoor"),
            new Removal("buildscape:weathered_chiseled_copper", "block+item", "minecraft:weathered_chiseled_copper"),
            new Removal("buildscape:weathered_copper_bulb", "block+item", "minecraft:weathered_copper_bulb"),
            new Removal("buildscape:weathered_copper_door", "block+item", "minecraft:weathered_copper_door"),
            new Removal("buildscape:weathered_copper_grate", "block+item", "minecraft:weathered_copper_grate"),
            new Removal("buildscape:weathered_copper_trapdoor", "block+item", "minecraft:weathered_copper_trapdoor")
    );

    /**
     * minecraft1211 removals whose vanilla twin first shipped in the Minecraft 1.21 release. Vanilla 1.20.1
     * has none of them, and 1.20.3-1.20.6 register them only behind the experimental update_1_21 feature.
     */
    public static final java.util.Set<String> MINECRAFT_121_RELEASE_TWINS;

    static {
        var twins = new java.util.LinkedHashSet<String>();
        for (String waxed : new String[]{"", "waxed_"}) {
            for (String stage : new String[]{"", "exposed_", "weathered_", "oxidized_"}) {
                for (String family : new String[]{"chiseled_copper", "copper_bulb", "copper_door", "copper_grate", "copper_trapdoor"}) {
                    twins.add("buildscape:" + waxed + stage + family);
                }
            }
        }
        for (String tuff : new String[]{"chiseled_tuff", "chiseled_tuff_bricks", "polished_tuff", "polished_tuff_slab",
                "polished_tuff_stairs", "polished_tuff_wall", "tuff_bricks", "tuff_brick_slab", "tuff_brick_stairs",
                "tuff_brick_wall", "tuff_slab", "tuff_stairs", "tuff_wall"}) {
            twins.add("buildscape:" + tuff);
        }
        MINECRAFT_121_RELEASE_TWINS = java.util.Collections.unmodifiableSet(twins);
    }

    /** 1.20.x shares minecraft1211 but keeps the blocks whose vanilla twin it lacks outside the experiment. */
    public static final List<Removal> MINECRAFT_1204 = MINECRAFT_1211.stream()
            .filter(removal -> !MINECRAFT_121_RELEASE_TWINS.contains(removal.id()))
            .toList();

    /** 1.20.1 also keeps the decorated pot, which is retired from 1.20.4. */
    public static final List<Removal> MINECRAFT_1201 = MINECRAFT_1204.stream()
            .filter(removal -> !"buildscape:decorated_pot".equals(removal.id()))
            .toList();

    /** 1.21.4 adds vanilla twins for the Pale Garden, resin and eyeblossom content. */
    public static final List<Removal> MINECRAFT_1214;

    static {
        var list1214 = new java.util.ArrayList<>(MINECRAFT_1211);
        String[] paleGardenRemovals = {
                "chiseled_resin_bricks", "closed_eyeblossom", "creaking_heart", "open_eyeblossom",
                "pale_hanging_moss", "pale_moss_block", "pale_moss_carpet", "pale_oak_button", "pale_oak_door",
                "pale_oak_fence", "pale_oak_fence_gate", "pale_oak_leaves", "pale_oak_log", "pale_oak_planks",
                "pale_oak_pressure_plate", "pale_oak_sapling", "pale_oak_slab", "pale_oak_stairs",
                "pale_oak_trapdoor", "pale_oak_wood", "potted_closed_eyeblossom", "potted_open_eyeblossom",
                "potted_pale_oak_sapling", "resin_block", "resin_brick_slab", "resin_brick_stairs",
                "resin_brick_wall", "resin_bricks", "resin_clump", "stripped_pale_oak_log", "stripped_pale_oak_wood"
        };
        for (String id : paleGardenRemovals) {
            String kind = id.startsWith("potted_") ? "block" : "block+item";
            list1214.add(new Removal("buildscape:" + id, kind, "minecraft:" + id));
        }
        MINECRAFT_1214 = List.copyOf(list1214);
    }

    public static final List<Removal> MINECRAFT_262 = List.of(
            new Removal("buildscape:copper_trapdoor", "block+item", "minecraft:copper_trapdoor"),
            new Removal("buildscape:copper_door", "block+item", "minecraft:copper_door"),
            new Removal("buildscape:copper_grate", "block+item", "minecraft:copper_grate"),
            new Removal("buildscape:copper_bulb", "block+item", "minecraft:copper_bulb"),
            new Removal("buildscape:chiseled_copper", "block+item", "minecraft:chiseled_copper"),
            new Removal("buildscape:copper_rod", "block+item", "minecraft:lightning_rod"),
            new Removal("buildscape:copper_lantern", "block+item", "minecraft:copper_lantern"),
            new Removal("buildscape:copper_bars", "block+item", "minecraft:copper_bars"),
            new Removal("buildscape:copper_chain", "block+item", "minecraft:copper_chain"),
            new Removal("buildscape:exposed_copper_trapdoor", "block+item", "minecraft:exposed_copper_trapdoor"),
            new Removal("buildscape:exposed_copper_door", "block+item", "minecraft:exposed_copper_door"),
            new Removal("buildscape:exposed_copper_grate", "block+item", "minecraft:exposed_copper_grate"),
            new Removal("buildscape:exposed_copper_bulb", "block+item", "minecraft:exposed_copper_bulb"),
            new Removal("buildscape:exposed_chiseled_copper", "block+item", "minecraft:exposed_chiseled_copper"),
            new Removal("buildscape:exposed_copper_rod", "block+item", "minecraft:exposed_lightning_rod"),
            new Removal("buildscape:exposed_copper_lantern", "block+item", "minecraft:exposed_copper_lantern"),
            new Removal("buildscape:exposed_copper_bars", "block+item", "minecraft:exposed_copper_bars"),
            new Removal("buildscape:exposed_copper_chain", "block+item", "minecraft:exposed_copper_chain"),
            new Removal("buildscape:weathered_copper_trapdoor", "block+item", "minecraft:weathered_copper_trapdoor"),
            new Removal("buildscape:weathered_copper_door", "block+item", "minecraft:weathered_copper_door"),
            new Removal("buildscape:weathered_copper_grate", "block+item", "minecraft:weathered_copper_grate"),
            new Removal("buildscape:weathered_copper_bulb", "block+item", "minecraft:weathered_copper_bulb"),
            new Removal("buildscape:weathered_chiseled_copper", "block+item", "minecraft:weathered_chiseled_copper"),
            new Removal("buildscape:weathered_copper_rod", "block+item", "minecraft:weathered_lightning_rod"),
            new Removal("buildscape:weathered_copper_lantern", "block+item", "minecraft:weathered_copper_lantern"),
            new Removal("buildscape:weathered_copper_bars", "block+item", "minecraft:weathered_copper_bars"),
            new Removal("buildscape:weathered_copper_chain", "block+item", "minecraft:weathered_copper_chain"),
            new Removal("buildscape:oxidized_copper_trapdoor", "block+item", "minecraft:oxidized_copper_trapdoor"),
            new Removal("buildscape:oxidized_copper_door", "block+item", "minecraft:oxidized_copper_door"),
            new Removal("buildscape:oxidized_copper_grate", "block+item", "minecraft:oxidized_copper_grate"),
            new Removal("buildscape:oxidized_copper_bulb", "block+item", "minecraft:oxidized_copper_bulb"),
            new Removal("buildscape:oxidized_chiseled_copper", "block+item", "minecraft:oxidized_chiseled_copper"),
            new Removal("buildscape:oxidized_copper_rod", "block+item", "minecraft:oxidized_lightning_rod"),
            new Removal("buildscape:oxidized_copper_lantern", "block+item", "minecraft:oxidized_copper_lantern"),
            new Removal("buildscape:oxidized_copper_bars", "block+item", "minecraft:oxidized_copper_bars"),
            new Removal("buildscape:oxidized_copper_chain", "block+item", "minecraft:oxidized_copper_chain"),
            new Removal("buildscape:waxed_copper_trapdoor", "block+item", "minecraft:waxed_copper_trapdoor"),
            new Removal("buildscape:waxed_copper_door", "block+item", "minecraft:waxed_copper_door"),
            new Removal("buildscape:waxed_copper_grate", "block+item", "minecraft:waxed_copper_grate"),
            new Removal("buildscape:waxed_copper_bulb", "block+item", "minecraft:waxed_copper_bulb"),
            new Removal("buildscape:waxed_chiseled_copper", "block+item", "minecraft:waxed_chiseled_copper"),
            new Removal("buildscape:waxed_copper_rod", "block+item", "minecraft:waxed_lightning_rod"),
            new Removal("buildscape:waxed_copper_lantern", "block+item", "minecraft:waxed_copper_lantern"),
            new Removal("buildscape:waxed_copper_bars", "block+item", "minecraft:waxed_copper_bars"),
            new Removal("buildscape:waxed_exposed_copper_trapdoor", "block+item", "minecraft:waxed_exposed_copper_trapdoor"),
            new Removal("buildscape:waxed_exposed_copper_door", "block+item", "minecraft:waxed_exposed_copper_door"),
            new Removal("buildscape:waxed_exposed_copper_grate", "block+item", "minecraft:waxed_exposed_copper_grate"),
            new Removal("buildscape:waxed_exposed_copper_bulb", "block+item", "minecraft:waxed_exposed_copper_bulb"),
            new Removal("buildscape:waxed_exposed_chiseled_copper", "block+item", "minecraft:waxed_exposed_chiseled_copper"),
            new Removal("buildscape:waxed_exposed_copper_rod", "block+item", "minecraft:waxed_exposed_lightning_rod"),
            new Removal("buildscape:waxed_exposed_copper_lantern", "block+item", "minecraft:waxed_exposed_copper_lantern"),
            new Removal("buildscape:waxed_exposed_copper_bars", "block+item", "minecraft:waxed_exposed_copper_bars"),
            new Removal("buildscape:waxed_weathered_copper_trapdoor", "block+item", "minecraft:waxed_weathered_copper_trapdoor"),
            new Removal("buildscape:waxed_weathered_copper_door", "block+item", "minecraft:waxed_weathered_copper_door"),
            new Removal("buildscape:waxed_weathered_copper_grate", "block+item", "minecraft:waxed_weathered_copper_grate"),
            new Removal("buildscape:waxed_weathered_copper_bulb", "block+item", "minecraft:waxed_weathered_copper_bulb"),
            new Removal("buildscape:waxed_weathered_chiseled_copper", "block+item", "minecraft:waxed_weathered_chiseled_copper"),
            new Removal("buildscape:waxed_weathered_copper_rod", "block+item", "minecraft:waxed_weathered_lightning_rod"),
            new Removal("buildscape:waxed_weathered_copper_lantern", "block+item", "minecraft:waxed_weathered_copper_lantern"),
            new Removal("buildscape:waxed_weathered_copper_bars", "block+item", "minecraft:waxed_weathered_copper_bars"),
            new Removal("buildscape:waxed_oxidized_copper_trapdoor", "block+item", "minecraft:waxed_oxidized_copper_trapdoor"),
            new Removal("buildscape:waxed_oxidized_copper_door", "block+item", "minecraft:waxed_oxidized_copper_door"),
            new Removal("buildscape:waxed_oxidized_copper_grate", "block+item", "minecraft:waxed_oxidized_copper_grate"),
            new Removal("buildscape:waxed_oxidized_copper_bulb", "block+item", "minecraft:waxed_oxidized_copper_bulb"),
            new Removal("buildscape:waxed_oxidized_chiseled_copper", "block+item", "minecraft:waxed_oxidized_chiseled_copper"),
            new Removal("buildscape:waxed_oxidized_copper_rod", "block+item", "minecraft:waxed_oxidized_lightning_rod"),
            new Removal("buildscape:waxed_oxidized_copper_lantern", "block+item", "minecraft:waxed_oxidized_copper_lantern"),
            new Removal("buildscape:waxed_oxidized_copper_bars", "block+item", "minecraft:waxed_oxidized_copper_bars"),
            new Removal("buildscape:copper_torch", "block+item", "minecraft:copper_torch"),
            new Removal("buildscape:copper_wall_torch", "block", "minecraft:copper_wall_torch"),
            new Removal("buildscape:copper_nugget", "item", "minecraft:copper_nugget"),
            new Removal("buildscape:pearlescent_froglight", "block+item", "minecraft:pearlescent_froglight"),
            new Removal("buildscape:verdant_froglight", "block+item", "minecraft:verdant_froglight"),
            new Removal("buildscape:ochre_froglight", "block+item", "minecraft:ochre_froglight"),
            new Removal("buildscape:decorated_pot", "block+item", "minecraft:decorated_pot"),
            new Removal("buildscape:mangrove_button", "block+item", "minecraft:mangrove_button"),
            new Removal("buildscape:mangrove_door", "block+item", "minecraft:mangrove_door"),
            new Removal("buildscape:mangrove_fence", "block+item", "minecraft:mangrove_fence"),
            new Removal("buildscape:mangrove_fence_gate", "block+item", "minecraft:mangrove_fence_gate"),
            new Removal("buildscape:mangrove_pressure_plate", "block+item", "minecraft:mangrove_pressure_plate"),
            new Removal("buildscape:mangrove_shelf", "block+item", "minecraft:mangrove_shelf"),
            new Removal("buildscape:mangrove_sign", "block+item", "minecraft:mangrove_sign"),
            new Removal("buildscape:mangrove_slab", "block+item", "minecraft:mangrove_slab"),
            new Removal("buildscape:mangrove_stairs", "block+item", "minecraft:mangrove_stairs"),
            new Removal("buildscape:mangrove_trapdoor", "block+item", "minecraft:mangrove_trapdoor"),
            new Removal("buildscape:mangrove_wall_sign", "block", "minecraft:mangrove_wall_sign"),
            new Removal("buildscape:cherry_button", "block+item", "minecraft:cherry_button"),
            new Removal("buildscape:cherry_door", "block+item", "minecraft:cherry_door"),
            new Removal("buildscape:cherry_fence", "block+item", "minecraft:cherry_fence"),
            new Removal("buildscape:cherry_fence_gate", "block+item", "minecraft:cherry_fence_gate"),
            new Removal("buildscape:cherry_pressure_plate", "block+item", "minecraft:cherry_pressure_plate"),
            new Removal("buildscape:cherry_shelf", "block+item", "minecraft:cherry_shelf"),
            new Removal("buildscape:cherry_slab", "block+item", "minecraft:cherry_slab"),
            new Removal("buildscape:cherry_stairs", "block+item", "minecraft:cherry_stairs"),
            new Removal("buildscape:cherry_trapdoor", "block+item", "minecraft:cherry_trapdoor"),
            new Removal("buildscape:pale_oak_button", "block+item", "minecraft:pale_oak_button"),
            new Removal("buildscape:pale_oak_door", "block+item", "minecraft:pale_oak_door"),
            new Removal("buildscape:pale_oak_fence", "block+item", "minecraft:pale_oak_fence"),
            new Removal("buildscape:pale_oak_fence_gate", "block+item", "minecraft:pale_oak_fence_gate"),
            new Removal("buildscape:pale_oak_pressure_plate", "block+item", "minecraft:pale_oak_pressure_plate"),
            new Removal("buildscape:pale_oak_shelf", "block+item", "minecraft:pale_oak_shelf"),
            new Removal("buildscape:pale_oak_slab", "block+item", "minecraft:pale_oak_slab"),
            new Removal("buildscape:pale_oak_stairs", "block+item", "minecraft:pale_oak_stairs"),
            new Removal("buildscape:pale_oak_trapdoor", "block+item", "minecraft:pale_oak_trapdoor"),
            new Removal("buildscape:bamboo_door", "block+item", "minecraft:bamboo_door"),
            new Removal("buildscape:bamboo_trapdoor", "block+item", "minecraft:bamboo_trapdoor"),
            new Removal("buildscape:bamboo_sign", "block+item", "minecraft:bamboo_sign"),
            new Removal("buildscape:bamboo_wall_sign", "block", "minecraft:bamboo_wall_sign"),
            new Removal("buildscape:bamboo_shelf", "block+item", "minecraft:bamboo_shelf"),
            new Removal("buildscape:bush", "block+item", "minecraft:bush"),
            new Removal("buildscape:dry_grass", "block+item", "minecraft:short_dry_grass"),
            new Removal("buildscape:tall_dry_grass", "block+item", "minecraft:tall_dry_grass"),
            new Removal("buildscape:firefly_bush", "block+item", "minecraft:firefly_bush"),
            new Removal("buildscape:wildflowers", "block+item", "minecraft:wildflowers"),
            new Removal("buildscape:pink_petal", "block+item", "minecraft:pink_petals"),
            new Removal("buildscape:open_eyeblossom", "block+item", "minecraft:open_eyeblossom"),
            new Removal("buildscape:closed_eyeblossom", "block+item", "minecraft:closed_eyeblossom"),
            new Removal("buildscape:leaf_litter", "block+item", "minecraft:leaf_litter"),
            new Removal("buildscape:cactus_flower", "block+item", "minecraft:cactus_flower"),
            new Removal("buildscape:golden_dandelion", "block+item", "minecraft:golden_dandelion"),
            new Removal("buildscape:potted_open_eyeblossom", "block", "minecraft:potted_open_eyeblossom"),
            new Removal("buildscape:potted_closed_eyeblossom", "block", "minecraft:potted_closed_eyeblossom"),
            new Removal("buildscape:potted_golden_dandelion", "block", "minecraft:potted_golden_dandelion"),
            new Removal("buildscape:chiseled_cinnabar", "block+item", "minecraft:chiseled_cinnabar"),
            new Removal("buildscape:chiseled_sulfur", "block+item", "minecraft:chiseled_sulfur"),
            new Removal("buildscape:chiseled_tuff", "block+item", "minecraft:chiseled_tuff"),
            new Removal("buildscape:chiseled_tuff_bricks", "block+item", "minecraft:chiseled_tuff_bricks"),
            new Removal("buildscape:cinnabar", "block+item", "minecraft:cinnabar"),
            new Removal("buildscape:cinnabar_bricks", "block+item", "minecraft:cinnabar_bricks"),
            new Removal("buildscape:cinnabar_bricks_slab", "block+item", "minecraft:cinnabar_brick_slab"),
            new Removal("buildscape:cinnabar_bricks_stairs", "block+item", "minecraft:cinnabar_brick_stairs"),
            new Removal("buildscape:cinnabar_bricks_wall", "block+item", "minecraft:cinnabar_brick_wall"),
            new Removal("buildscape:cinnabar_slab", "block+item", "minecraft:cinnabar_slab"),
            new Removal("buildscape:cinnabar_stairs", "block+item", "minecraft:cinnabar_stairs"),
            new Removal("buildscape:cinnabar_wall", "block+item", "minecraft:cinnabar_wall"),
            new Removal("buildscape:polished_cinnabar", "block+item", "minecraft:polished_cinnabar"),
            new Removal("buildscape:polished_cinnabar_slab", "block+item", "minecraft:polished_cinnabar_slab"),
            new Removal("buildscape:polished_cinnabar_stairs", "block+item", "minecraft:polished_cinnabar_stairs"),
            new Removal("buildscape:polished_cinnabar_wall", "block+item", "minecraft:polished_cinnabar_wall"),
            new Removal("buildscape:polished_sulfur", "block+item", "minecraft:polished_sulfur"),
            new Removal("buildscape:polished_sulfur_slab", "block+item", "minecraft:polished_sulfur_slab"),
            new Removal("buildscape:polished_sulfur_stairs", "block+item", "minecraft:polished_sulfur_stairs"),
            new Removal("buildscape:polished_sulfur_wall", "block+item", "minecraft:polished_sulfur_wall"),
            new Removal("buildscape:polished_tuff", "block+item", "minecraft:polished_tuff"),
            new Removal("buildscape:polished_tuff_slab", "block+item", "minecraft:polished_tuff_slab"),
            new Removal("buildscape:polished_tuff_stairs", "block+item", "minecraft:polished_tuff_stairs"),
            new Removal("buildscape:polished_tuff_wall", "block+item", "minecraft:polished_tuff_wall"),
            new Removal("buildscape:potent_sulfur", "block+item", "minecraft:potent_sulfur"),
            new Removal("buildscape:sulfur", "block+item", "minecraft:sulfur"),
            new Removal("buildscape:sulfur_bricks", "block+item", "minecraft:sulfur_bricks"),
            new Removal("buildscape:sulfur_bricks_slab", "block+item", "minecraft:sulfur_brick_slab"),
            new Removal("buildscape:sulfur_bricks_stairs", "block+item", "minecraft:sulfur_brick_stairs"),
            new Removal("buildscape:sulfur_bricks_wall", "block+item", "minecraft:sulfur_brick_wall"),
            new Removal("buildscape:sulfur_slab", "block+item", "minecraft:sulfur_slab"),
            new Removal("buildscape:sulfur_spike", "block+item", "minecraft:sulfur_spike"),
            new Removal("buildscape:sulfur_stairs", "block+item", "minecraft:sulfur_stairs"),
            new Removal("buildscape:sulfur_wall", "block+item", "minecraft:sulfur_wall"),
            new Removal("buildscape:tuff_brick_slab", "block+item", "minecraft:tuff_brick_slab"),
            new Removal("buildscape:tuff_brick_stairs", "block+item", "minecraft:tuff_brick_stairs"),
            new Removal("buildscape:tuff_brick_wall", "block+item", "minecraft:tuff_brick_wall"),
            new Removal("buildscape:tuff_bricks", "block+item", "minecraft:tuff_bricks"),
            new Removal("buildscape:tuff_slab", "block+item", "minecraft:tuff_slab"),
            new Removal("buildscape:tuff_stairs", "block+item", "minecraft:tuff_stairs"),
            new Removal("buildscape:tuff_wall", "block+item", "minecraft:tuff_wall"),
            new Removal("buildscape:sculk", "block+item", "minecraft:sculk"),
            new Removal("buildscape:sculk_catalyst", "block+item", "minecraft:sculk_catalyst"),
            new Removal("buildscape:sculk_sensor", "block+item", "minecraft:sculk_sensor"),
            new Removal("buildscape:sculk_shrieker", "block+item", "minecraft:sculk_shrieker"),
            new Removal("buildscape:sculk_vein", "block+item", "minecraft:sculk_vein"),
            new Removal("buildscape:mangrove_leaves", "block+item", "minecraft:mangrove_leaves"),
            new Removal("buildscape:mangrove_log", "block+item", "minecraft:mangrove_log"),
            new Removal("buildscape:mangrove_planks", "block+item", "minecraft:mangrove_planks"),
            new Removal("buildscape:mangrove_propagule", "block+item", "minecraft:mangrove_propagule"),
            new Removal("buildscape:mangrove_roots", "block+item", "minecraft:mangrove_roots"),
            new Removal("buildscape:mangrove_wood", "block+item", "minecraft:mangrove_wood"),
            new Removal("buildscape:muddy_mangrove_roots", "block+item", "minecraft:muddy_mangrove_roots"),
            new Removal("buildscape:potted_mangrove_propagule", "block", "minecraft:potted_mangrove_propagule"),
            new Removal("buildscape:stripped_mangrove_log", "block+item", "minecraft:stripped_mangrove_log"),
            new Removal("buildscape:stripped_mangrove_wood", "block+item", "minecraft:stripped_mangrove_wood"),
            new Removal("buildscape:cherry_leaves", "block+item", "minecraft:cherry_leaves"),
            new Removal("buildscape:cherry_log", "block+item", "minecraft:cherry_log"),
            new Removal("buildscape:cherry_planks", "block+item", "minecraft:cherry_planks"),
            new Removal("buildscape:cherry_sapling", "block+item", "minecraft:cherry_sapling"),
            new Removal("buildscape:cherry_wood", "block+item", "minecraft:cherry_wood"),
            new Removal("buildscape:potted_cherry_sapling", "block", "minecraft:potted_cherry_sapling"),
            new Removal("buildscape:stripped_cherry_log", "block+item", "minecraft:stripped_cherry_log"),
            new Removal("buildscape:stripped_cherry_wood", "block+item", "minecraft:stripped_cherry_wood"),
            new Removal("buildscape:pale_oak_leaves", "block+item", "minecraft:pale_oak_leaves"),
            new Removal("buildscape:pale_oak_log", "block+item", "minecraft:pale_oak_log"),
            new Removal("buildscape:pale_oak_planks", "block+item", "minecraft:pale_oak_planks"),
            new Removal("buildscape:pale_oak_sapling", "block+item", "minecraft:pale_oak_sapling"),
            new Removal("buildscape:pale_oak_wood", "block+item", "minecraft:pale_oak_wood"),
            new Removal("buildscape:potted_pale_oak_sapling", "block", "minecraft:potted_pale_oak_sapling"),
            new Removal("buildscape:stripped_pale_oak_log", "block+item", "minecraft:stripped_pale_oak_log"),
            new Removal("buildscape:stripped_pale_oak_wood", "block+item", "minecraft:stripped_pale_oak_wood"),
            new Removal("buildscape:bamboo_block", "block+item", "minecraft:bamboo_block"),
            new Removal("buildscape:stripped_bamboo_block", "block+item", "minecraft:stripped_bamboo_block"),
            new Removal("buildscape:copper_chest", "block+item", "minecraft:copper_chest"),
            new Removal("buildscape:exposed_copper_chest", "block+item", "minecraft:exposed_copper_chest"),
            new Removal("buildscape:weathered_copper_chest", "block+item", "minecraft:weathered_copper_chest"),
            new Removal("buildscape:oxidized_copper_chest", "block+item", "minecraft:oxidized_copper_chest"),
            new Removal("buildscape:waxed_copper_chest", "block+item", "minecraft:waxed_copper_chest"),
            new Removal("buildscape:waxed_exposed_copper_chest", "block+item", "minecraft:waxed_exposed_copper_chest"),
            new Removal("buildscape:waxed_weathered_copper_chest", "block+item", "minecraft:waxed_weathered_copper_chest"),
            new Removal("buildscape:waxed_oxidized_copper_chest", "block+item", "minecraft:waxed_oxidized_copper_chest"),
            new Removal("buildscape:mangrove_boat", "item", "minecraft:mangrove_boat"),
            new Removal("buildscape:acacia_shelf", "block+item", "minecraft:acacia_shelf"),
            new Removal("buildscape:birch_shelf", "block+item", "minecraft:birch_shelf"),
            new Removal("buildscape:crimson_shelf", "block+item", "minecraft:crimson_shelf"),
            new Removal("buildscape:dark_oak_shelf", "block+item", "minecraft:dark_oak_shelf"),
            new Removal("buildscape:jungle_shelf", "block+item", "minecraft:jungle_shelf"),
            new Removal("buildscape:oak_shelf", "block+item", "minecraft:oak_shelf"),
            new Removal("buildscape:spruce_shelf", "block+item", "minecraft:spruce_shelf"),
            new Removal("buildscape:warped_shelf", "block+item", "minecraft:warped_shelf"),
            new Removal("buildscape:creaking_heart", "block+item", "minecraft:creaking_heart"),
            new Removal("buildscape:resin_clump", "block+item", "minecraft:resin_clump"),
            new Removal("buildscape:resin_block", "block+item", "minecraft:resin_block"),
            new Removal("buildscape:resin_bricks", "block+item", "minecraft:resin_bricks"),
            new Removal("buildscape:resin_brick_slab", "block+item", "minecraft:resin_brick_slab"),
            new Removal("buildscape:resin_brick_stairs", "block+item", "minecraft:resin_brick_stairs"),
            new Removal("buildscape:resin_brick_wall", "block+item", "minecraft:resin_brick_wall"),
            new Removal("buildscape:chiseled_resin_bricks", "block+item", "minecraft:chiseled_resin_bricks"),
            new Removal("buildscape:mud", "block+item", "minecraft:mud"),
            new Removal("buildscape:packed_mud", "block+item", "minecraft:packed_mud"),
            new Removal("buildscape:mud_bricks", "block+item", "minecraft:mud_bricks"),
            new Removal("buildscape:mud_brick_stairs", "block+item", "minecraft:mud_brick_stairs"),
            new Removal("buildscape:mud_brick_slab", "block+item", "minecraft:mud_brick_slab"),
            new Removal("buildscape:mud_brick_wall", "block+item", "minecraft:mud_brick_wall"),
            new Removal("buildscape:pale_moss_carpet", "block+item", "minecraft:pale_moss_carpet"),
            new Removal("buildscape:pale_hanging_moss", "block+item", "minecraft:pale_hanging_moss"),
            new Removal("buildscape:pale_moss_block", "block+item", "minecraft:pale_moss_block")
    );

    public static final List<Removal> MINECRAFT_263;

    static {
        List<Removal> list263 = new java.util.ArrayList<>(MINECRAFT_262);
        String[] poplarRemovals = {
                "poplar_log", "stripped_poplar_log", "poplar_wood", "stripped_poplar_wood",
                "poplar_planks", "poplar_slab", "poplar_stairs", "poplar_fence", "poplar_fence_gate",
                "poplar_door", "poplar_trapdoor", "poplar_button", "poplar_pressure_plate",
                "poplar_sapling", "potted_poplar_sapling", "poplar_shelf", "poplar_boat",
                "orange_poplar_leaves", "red_poplar_leaves", "yellow_poplar_leaves",
                "red_bush", "straw_bed"
        };
        for (String id : poplarRemovals) {
            String kind = id.startsWith("potted_") ? "block" : (id.endsWith("_boat") ? "item" : "block+item");
            // Vanilla 26.3 names the red bush "red_shrub" and has no potted form, so potted_red_bush stays.
            String twin = switch (id) {
                case "red_bush" -> "minecraft:red_shrub";
                default -> "minecraft:" + id;
            };
            list263.add(new Removal("buildscape:" + id, kind, twin));
        }
        String[] colors = {
                "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
        };
        for (String c : colors) {
            list263.add(new Removal("buildscape:" + c + "_concrete_slab", "block+item", "minecraft:" + c + "_concrete_slab"));
            list263.add(new Removal("buildscape:" + c + "_concrete_stairs", "block+item", "minecraft:" + c + "_concrete_stairs"));
            list263.add(new Removal("buildscape:" + c + "_wool_slab", "block+item", "minecraft:" + c + "_wool_slab"));
            list263.add(new Removal("buildscape:" + c + "_wool_stairs", "block+item", "minecraft:" + c + "_wool_stairs"));
            list263.add(new Removal("buildscape:" + c + "_cushion", "block+item", "minecraft:" + c + "_cushion"));
        }
        MINECRAFT_263 = List.copyOf(list263);
    }

    public static final List<Removal> MINECRAFT_264;

    static {
        var list264 = new java.util.ArrayList<>(MINECRAFT_263);
        // Vanilla 26.4 names the brick shapes in the singular.
        for (String family : new String[]{"snow_brick", "packed_ice_brick"}) {
            for (String shape : new String[]{"_slab", "_stairs", "_wall"}) {
                list264.add(new Removal("buildscape:" + family + "s" + shape, "block+item", "minecraft:" + family + shape));
            }
        }
        for (String id : new String[]{"calcite_slab", "calcite_stairs", "calcite_wall", "chiseled_packed_ice",
                "ice_crystal", "icicle", "packed_ice_bricks", "snow_bricks"}) {
            list264.add(new Removal("buildscape:" + id, "block+item", "minecraft:" + id));
        }
        MINECRAFT_264 = List.copyOf(list264);
    }

    /**
     * Implemented by a version's block factory when that version applies a different removal table than its
     * version cluster (for example, 1.20.x shares minecraft1211 and uses minecraft1201).
     */
    public interface ScopedRemovals {
        String removalScope();
    }

    /** The removal table that applies to a version cluster on the running Minecraft version. */
    public static String removalScope(String cluster) {
        try {
            var factory = com.kingodogo.buildscape.platform.Services.BLOCK_FACTORY;
            // Only the running version's own cluster is rescoped; asking about another cluster returns its table.
            return factory instanceof ScopedRemovals scoped && factory.versionCluster().equals(cluster)
                    ? scoped.removalScope() : cluster;
        } catch (Throwable ignored) {
            return cluster;
        }
    }

    /**
     * 1.18.2 keeps the 4.1.3 content and only retires the base copper rod, a duplicate of the vanilla
     * lightning rod. Vanilla-name auto-detection does not apply to this table or to minecraft1192.
     */
    public static final List<Removal> MINECRAFT_1182 = List.of(
            new Removal("buildscape:copper_rod", "block+item", "minecraft:lightning_rod")
    );

    /** 1.19.2 shares minecraft1182 and also retires the content vanilla 1.19 ships. */
    public static final List<Removal> MINECRAFT_1192;

    static {
        var list1192 = new java.util.ArrayList<>(MINECRAFT_1182);
        for (String id : new String[]{
                "mangrove_log", "stripped_mangrove_log", "mangrove_wood", "stripped_mangrove_wood",
                "mangrove_leaves", "mangrove_roots", "muddy_mangrove_roots", "mangrove_propagule",
                "mangrove_planks", "mangrove_stairs", "mangrove_slab", "mangrove_fence", "mangrove_fence_gate",
                "mangrove_door", "mangrove_trapdoor", "mangrove_button", "mangrove_pressure_plate",
                "mangrove_sign", "potted_mangrove_propagule", "mangrove_wall_sign", "mangrove_boat",
                "mud", "packed_mud", "mud_bricks", "mud_brick_stairs", "mud_brick_slab", "mud_brick_wall",
                "sculk", "sculk_vein", "sculk_catalyst", "sculk_shrieker", "sculk_sensor",
                "ochre_froglight", "pearlescent_froglight", "verdant_froglight"}) {
            String kind = switch (id) {
                case "potted_mangrove_propagule", "mangrove_wall_sign" -> "block";
                case "mangrove_boat" -> "item";
                default -> "block+item";
            };
            list1192.add(new Removal("buildscape:" + id, kind, "minecraft:" + id));
        }
        MINECRAFT_1192 = List.copyOf(list1192);
    }

    public static List<Removal> removals(String cluster) {
        return switch (cluster) {
            case "minecraft1182" -> MINECRAFT_1182;
            case "minecraft1192" -> MINECRAFT_1192;
            case "minecraft1201" -> MINECRAFT_1201;
            case "minecraft1204" -> MINECRAFT_1204;
            case "minecraft1211" -> MINECRAFT_1211;
            case "minecraft1214" -> MINECRAFT_1214;
            case "minecraft262" -> MINECRAFT_262;
            case "minecraft263" -> MINECRAFT_263;
            case "minecraft264" -> MINECRAFT_264;
            default -> throw new IllegalArgumentException("Unknown VersionCluster: " + cluster);
        };
    }

    private static final java.util.Set<String> KEEP_CUSTOM_VANILLA_NAME_COLLISIONS = java.util.Set.of(
            "red_sand",
            "red_sandstone",
            "red_sandstone_stairs",
            "red_sandstone_slab",
            "red_sandstone_wall",
            "quartz_pillar",
            "calcite_pillar"
    );

    public static boolean removes(String cluster, String path) {
        String rawPath = path.contains(":") ? path.substring(path.indexOf(':') + 1) : path;
        if (KEEP_CUSTOM_VANILLA_NAME_COLLISIONS.contains(rawPath)) {
            return false;
        }
        String id = path.contains(":") ? path : "buildscape:" + path;
        String scope = removalScope(cluster);
        boolean listed = removals(scope).stream().anyMatch(removal -> removal.id().equals(id));
        // 1.18.2 and 1.19.2 retire only what their tables list.
        if (listed || "minecraft1182".equals(scope) || "minecraft1192".equals(scope)) {
            return listed;
        }
        // 1.20.3-1.20.6 register these vanilla twins even when the update_1_21 experiment is off.
        if (("minecraft1201".equals(scope) || "minecraft1204".equals(scope))
                && MINECRAFT_121_RELEASE_TWINS.contains(id)) {
            return false;
        }
        // 1.20.1 has a vanilla decorated pot, but Buildscape's stays until 1.20.4.
        if ("minecraft1201".equals(scope) && "buildscape:decorated_pot".equals(id)) {
            return false;
        }
        try {
            if (com.kingodogo.buildscape.platform.Services.PLATFORM != null
                    && com.kingodogo.buildscape.platform.Services.PLATFORM.hasVanillaRegistryEntry(rawPath)) {
                AUTO_REMOVED_ALIASES.putIfAbsent("buildscape:" + rawPath, "minecraft:" + rawPath);
                return true;
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final java.util.Map<String, String> AUTO_REMOVED_ALIASES = new java.util.concurrent.ConcurrentHashMap<>();

    public static String getAutoRemovedAlias(String id) {
        if (id == null) return null;
        String normalized = id.contains(":") ? id : "buildscape:" + id;
        return AUTO_REMOVED_ALIASES.get(normalized);
    }

    public static java.util.Map<String, String> getAutoRemovedAliases() {
        return java.util.Collections.unmodifiableMap(AUTO_REMOVED_ALIASES);
    }

    public static void clearAutoRemovedAliasesForTest() {
        AUTO_REMOVED_ALIASES.clear();
    }
}
