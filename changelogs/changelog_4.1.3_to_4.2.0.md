# Buildscape - 4.1.3 --> 4.2.0

**Full Changelog**: https://github.com/HoYin1600p/Buildscape/compare/4.1.3...4.2.0

## What's Changed

### Multi-Version Rewrite & Loader Support
- Rewrote Buildscape from a single-version `1.18.2` codebase into a unified multi-version release supporting **10 Minecraft versions (`1.18.2` through `26.4`)** across **Fabric, Forge, and NeoForge** (`1.18.2` and `1.19.2` on Fabric/Forge; `1.20.1`, `1.20.4`, `1.20.6`, `1.21.1`, `1.21.4`, `26.2`, and `26.3` on Fabric/Forge/NeoForge; `26.4` on Fabric) by @KyroXova & @HoYin1600p
- Standardized block, item, recipe, loot, creative-tab, and config behavior across all supported versions and loaders while keeping version-specific vanilla parity and backports aligned to each Minecraft release by @KyroXova & @HoYin1600p
- Added real copper doors, trapdoors, and grates as full interactive blocks on `1.20.1`, `1.20.4`, and `1.20.6` by @HoYin1600p
- Added `26.3` and `26.4` SDL3 key and clipboard controls across the Config Screen and in-game controls by @KyroXova

### Vertical Stairs, Overlays & New Building Families
- Added **503 Vertical Stairs** across wood, stone, concrete, wool, glass, and decorative families with 4-quadrant placement, translucent placement previews, template assets, and complete crafting recipes (including concrete, wool, and stripped ashpen) by @KyroXova
- Added **Snow & Moss Surface Overlays** (`moss_overlay`, `snow_overlay`, red/orange/yellow/pale moss overlays) with side-face placement, 1:1 placement preview, solid-support checks, vertical `DROP_Y` offset, a **Flush Overlays** toggle, and automatic adaptation onto bottom slabs, stairs, vertical stairs, cushions, and bulbs by @KyroXova & @HoYin1600p
- Added **Aurorite Crystal**, **Chiseled Blue Ice**, **Blue Ice Pillar Block**, **Peppermint** variants, **Triple Cake**, **Amethyst Walls**, and full **Ice / Packed Ice / Blue Ice** slabs, stairs, walls, pillars, and vertical slabs/stairs by @ItzDGA & @KyroXova
- Added **Bamboo and Sculk vertical variants** and ensured sculk blocks, sculk pillar, and snowy leaves are available in canonical creative order by @KyroXova
- Added **Sulfur** block family updates and Sniffer sniffing support for Ashenking pillar scrolls by @KyroXova & @HoYin1600p

### Light Bulbs, Glow Lights, Saws & String Lights
- Added **36 Light Bulb** blocks (**18 normal** + **18 inverted**) with all-direction placement, right-click and redstone power toggling, matching on/off light emission, translucent render layers, and 54 crafting and conversion recipes by @KyroXova
- Added **Colored Glow Lights**, **Glow String Light**, and **Multicolor Glow Lights** with dye recipes and dedicated off-state textures by @KyroXova & @HoYin1600p
- Added **String Light shape variants**, **Iron / Diamond / Netherite Saws** (using a unified 3-saw sprite sheet), **Shape Templates**, an in-world **Saw HUD preview**, crafting-grid template swapping and removal preserving tool durability, drops/tooltips, and JEI integration by @KyroXova
- Added a dedicated `DEFAULT` (`#060606`) string color for String Lights without affecting Ornament `BLACK` by @KyroXova

### Hollow Logs, Confetti, Biome Brush & World Rules
- Expanded **Hollow Logs** with miniature armor stands, spawn-egg entities with unified bounding-box scaling, ender and modded chest display with 45-degree rotation, multi-stage sea pickles and petals, full-block interior scaling, directional Wrench rotation, Sneak + Arrow Up/Down sizing, glass covers without fluid, fluid outflow/spilling, floating hologram overlays, and interior lighting by @KyroXova
- Added **Customizable Confetti** supporting up to 5 weighted RGB colors, square swatch tooltips, particle tinting, and Wandering Homemaker preset trades by @KyroXova
- Added **Biome Brush** persistent biome tint painting with chunk synchronization and farmland bonemeal growth by @KyroXova
- Added the `cushionEntities` world game rule and config toggle on pre-`26.3` versions (defaulting to entity cushions with physics and instant runtime switching without a world reload) by @KyroXova
- Added world rules for cake behavior, pipe limit (increased up to `1024`), Wandering Homemaker auto-respawn cooldown and post-trade despawn delay, and chain climbing by @KyroXova
- Added automatic Wandering Homemaker despawn after a configurable delay once all trades are exhausted by @KyroXova

### Config Screen, HUD & Tooltips
- Overhauled the Config Screen into modular tabs and panels with an inline rounded header search bar and dropdown results, paired light and dark themes, animated toggles, aligned inline presets, loader/version display, and safe custom background loading by @KyroXova
- Added a **`0%`-`100%` translucent placement preview opacity slider** with an eased opacity curve and half-pixel inset for vertical slabs and vertical stairs by @KyroXova
- Added **Wrench action-bar holograms**, theme-matched **Saw / Wrench / Pillar HUD panels**, and inline line-2 container tooltip previews (including Glass Jar stored items/liquids and Infinite Phoenix star explosions) by @KyroXova
- Renamed the pause-screen config button shortcut to `B` and preserved out-of-range particle settings until confirmed and the client's last-applied preset preference by @KyroXova
- Restored all **19 Creeper backgrounds** from `1.18.2` by @KyroXova

## Removed & Remapped to Vanilla

Where newer Minecraft releases add official vanilla equivalents, Buildscape drops its duplicate blocks/items and remaps existing worlds, chests, and player inventories cleanly to `minecraft:*`.

### `1.18.2` (1 entry)
- **Lightning Rod duplicate**: Dropped `buildscape:copper_rod` -> `minecraft:lightning_rod`, wiring `minecraft:lightning_rod` as stage 0 of the copper rod oxidation, waxing, and scraping chain by @HoYin1600p
- All newer vanilla building blocks (`1.19` through `26.4`), including `buildscape:sculk_sensor`, remain backported by Buildscape on `1.18.2`.

### `1.19.2` (36 entries)
Includes the `copper_rod` entry from `1.18.2`, plus `35` vanilla `1.19` twins:
- **Mangrove Woodset (21)**: `mangrove_log`, `stripped_mangrove_log`, `mangrove_wood`, `stripped_mangrove_wood`, `mangrove_leaves`, `mangrove_roots`, `muddy_mangrove_roots`, `mangrove_propagule`, `mangrove_planks`, `mangrove_stairs`, `mangrove_slab`, `mangrove_fence`, `mangrove_fence_gate`, `mangrove_door`, `mangrove_trapdoor`, `mangrove_button`, `mangrove_pressure_plate`, `mangrove_sign`, `mangrove_wall_sign`, `potted_mangrove_propagule`, `mangrove_boat` -> matching `minecraft:*` IDs
- **Mud (6)**: `mud`, `packed_mud`, `mud_bricks`, `mud_brick_stairs`, `mud_brick_slab`, `mud_brick_wall`
- **Sculk (5)**: `sculk`, `sculk_vein`, `sculk_catalyst`, `sculk_shrieker`, `sculk_sensor`
- **Froglights (3)**: `ochre_froglight`, `pearlescent_froglight`, `verdant_froglight`
- **Saved Data Migration**: Saved mangrove boats, mangrove signs and sculk catalysts migrate to their vanilla counterparts

### `1.20.1` (82 entries), `1.20.4` & `1.20.6` (83 entries)
- **Copper Rod (1)**: `copper_rod` -> `minecraft:lightning_rod`
- **Bamboo Woodset (20)**: `bamboo_block`, `stripped_bamboo_block`, `bamboo_planks`, `bamboo_mosaic`, `bamboo_mosaic_slab`, `bamboo_mosaic_stairs`, `bamboo_slab`, `bamboo_stairs`, `bamboo_door`, `bamboo_trapdoor`, `bamboo_button`, `bamboo_pressure_plate`, `bamboo_fence`, `bamboo_fence_gate`, `bamboo_sign`, `bamboo_wall_sign`, `bamboo_hanging_sign`, `bamboo_wall_hanging_sign`, `bamboo_raft`, `bamboo_chest_raft` (note: `bamboo_block`..`bamboo_chest_raft` across block+item, block, and item forms)
- **Cherry Woodset (22)**: `cherry_log`, `stripped_cherry_log`, `cherry_wood`, `stripped_cherry_wood`, `cherry_planks`, `cherry_slab`, `cherry_stairs`, `cherry_door`, `cherry_trapdoor`, `cherry_button`, `cherry_pressure_plate`, `cherry_fence`, `cherry_fence_gate`, `cherry_sign`, `cherry_wall_sign`, `cherry_hanging_sign`, `cherry_wall_hanging_sign`, `cherry_leaves`, `cherry_sapling`, `potted_cherry_sapling`, `cherry_boat`, `cherry_chest_boat`
- **Mangrove Woodset (24)**: `mangrove_log`, `stripped_mangrove_log`, `mangrove_wood`, `stripped_mangrove_wood`, `mangrove_planks`, `mangrove_slab`, `mangrove_stairs`, `mangrove_door`, `mangrove_trapdoor`, `mangrove_button`, `mangrove_pressure_plate`, `mangrove_fence`, `mangrove_fence_gate`, `mangrove_sign`, `mangrove_wall_sign`, `mangrove_hanging_sign`, `mangrove_wall_hanging_sign`, `mangrove_leaves`, `mangrove_propagule`, `potted_mangrove_propagule`, `mangrove_roots`, `muddy_mangrove_roots`, `mangrove_boat`, `mangrove_chest_boat`
- **Sculk (5)**: `sculk`, `sculk_catalyst`, `sculk_sensor`, `sculk_shrieker`, `sculk_vein`
- **Froglights (3)**: `ochre_froglight`, `pearlescent_froglight`, `verdant_froglight`
- **Decorated Pot & Flora (2)**: `decorated_pot` -> `minecraft:decorated_pot` (`1.20.4`/`1.20.6` only; `1.20.1` retains `buildscape:decorated_pot`), `pink_petal` -> `minecraft:pink_petals`
- **Mud (6)**: `mud`, `packed_mud`, `mud_bricks`, `mud_brick_slab`, `mud_brick_stairs`, `mud_brick_wall`
- **Retained `1.21` Backports (53 blocks/items kept on `1.20.x`)**: Buildscape keeps all 40 `1.21` copper blocks (`chiseled_copper`, `copper_bulb`, `copper_door`, `copper_grate`, `copper_trapdoor` across unweathered/exposed/weathered/oxidized and waxed stages) and all 13 `1.21` tuff blocks (`chiseled_tuff`, `chiseled_tuff_bricks`, `polished_tuff` + slab/stairs/wall, `tuff_bricks` + slab/stairs/wall, `tuff_slab`, `tuff_stairs`, `tuff_wall`) registered with full crafting and stonecutting recipes on `1.20.1`, `1.20.4`, and `1.20.6`.

### `1.21.1` (136 entries)
Includes all `83` entries from `1.20.4`/`1.20.6`, plus all `53` Minecraft `1.21` vanilla twins:
- **Copper Blocks across all 8 oxidation & waxed states (40)**: `chiseled_copper`, `copper_bulb`, `copper_door`, `copper_grate`, `copper_trapdoor` (`""`, `exposed_`, `weathered_`, `oxidized_`, and `waxed_` variants) -> matching `minecraft:*` IDs
- **Tuff Blocks (13)**: `chiseled_tuff`, `chiseled_tuff_bricks`, `polished_tuff`, `polished_tuff_slab`, `polished_tuff_stairs`, `polished_tuff_wall`, `tuff_bricks`, `tuff_brick_slab`, `tuff_brick_stairs`, `tuff_brick_wall`, `tuff_slab`, `tuff_stairs`, `tuff_wall` -> matching `minecraft:*` IDs

### `1.21.4` (167 entries)
Includes all `136` entries from `1.21.1`, plus `31` Pale Garden, resin and eyeblossom twins:
- **Pale Oak Woodset & Pale Moss**: `pale_oak_*` (logs, wood, planks, slab, stairs, door, trapdoor, fence, fence gate, button, pressure plate, leaves, sapling, potted sapling), `pale_moss_block`, `pale_moss_carpet`, `pale_hanging_moss`, `creaking_heart` -> matching `minecraft:*` IDs
- **Resin & Eyeblossoms**: `resin_clump`, `resin_block`, `resin_bricks`, `resin_brick_slab`, `resin_brick_stairs`, `resin_brick_wall`, `chiseled_resin_bricks`, `open_eyeblossom`, `closed_eyeblossom`, `potted_open_eyeblossom`, `potted_closed_eyeblossom` -> matching `minecraft:*` IDs

### `26.2` (231 entries)
- **Copper Family (all oxidation & waxed states)**: `copper_trapdoor`, `copper_door`, `copper_grate`, `copper_bulb`, `chiseled_copper`, `copper_rod` -> `*_lightning_rod`, `copper_lantern`, `copper_bars`, `copper_chain` (4 unweathered/weathered stages), `copper_chest` (8 stages), `copper_torch`, `copper_wall_torch`, and `copper_nugget` -> matching `minecraft:*` IDs
- **Woodsets & Hanging Shelves**: `mangrove_*`, `cherry_*`, `pale_oak_*`, `bamboo_*` (blocks, doors, trapdoors, fences, gates, buttons, pressure plates, slabs, stairs, signs, leaves, saplings/propagules, mangrove roots/boat, and shelves), plus all 8 vanilla wood shelves (`oak_shelf`, `spruce_shelf`, `birch_shelf`, `jungle_shelf`, `acacia_shelf`, `dark_oak_shelf`, `crimson_shelf`, `warped_shelf`) -> matching `minecraft:*` IDs
- **Pale Garden & Resin**: `creaking_heart`, `pale_moss_block`, `pale_moss_carpet`, `pale_hanging_moss`, `resin_clump`, `resin_block`, `resin_bricks`, `resin_brick_slab`, `resin_brick_stairs`, `resin_brick_wall`, `chiseled_resin_bricks` -> matching `minecraft:*` IDs
- **Flora & Foliage**: `bush`, `dry_grass` -> `minecraft:short_dry_grass`, `tall_dry_grass`, `firefly_bush`, `wildflowers`, `pink_petal` -> `minecraft:pink_petals`, `open_eyeblossom`, `closed_eyeblossom`, `potted_open_eyeblossom`, `potted_closed_eyeblossom`, `leaf_litter`, `cactus_flower`, `golden_dandelion`, `potted_golden_dandelion`
- **Cinnabar, Sulfur & Tuff**: `cinnabar`, `polished_cinnabar*`, `chiseled_cinnabar`, `cinnabar_bricks`, `cinnabar_bricks_slab` -> `cinnabar_brick_slab`, `cinnabar_bricks_stairs` -> `cinnabar_brick_stairs`, `cinnabar_bricks_wall` -> `cinnabar_brick_wall`, `sulfur`, `polished_sulfur*`, `chiseled_sulfur`, `sulfur_bricks`, `sulfur_bricks_slab` -> `sulfur_brick_slab`, `sulfur_bricks_stairs` -> `sulfur_brick_stairs`, `sulfur_bricks_wall` -> `sulfur_brick_wall`, `potent_sulfur`, `sulfur_spike`, and all 13 `tuff*` variants
- **Mud, Sculk, Froglights & Decorated Pot**: `mud`, `packed_mud`, `mud_bricks`, `mud_brick_stairs`, `mud_brick_slab`, `mud_brick_wall`, `sculk`, `sculk_catalyst`, `sculk_sensor`, `sculk_shrieker`, `sculk_vein`, `ochre_froglight`, `pearlescent_froglight`, `verdant_froglight`, and `decorated_pot`

### `26.3` (333 entries)
Includes all `231` entries from `26.2`, plus `102` new vanilla-parity removals:
- **Poplar Woodset (20)**: `poplar_log`, `stripped_poplar_log`, `poplar_wood`, `stripped_poplar_wood`, `poplar_planks`, `poplar_slab`, `poplar_stairs`, `poplar_fence`, `poplar_fence_gate`, `poplar_door`, `poplar_trapdoor`, `poplar_button`, `poplar_pressure_plate`, `poplar_sapling`, `potted_poplar_sapling`, `poplar_shelf`, `poplar_boat`, `orange_poplar_leaves`, `red_poplar_leaves`, `yellow_poplar_leaves` -> matching `minecraft:*` IDs
- **Red Bush & Straw Bed (2)**: `red_bush` -> `minecraft:red_shrub`, `straw_bed` -> `minecraft:straw_bed`; `potted_red_bush` is kept and paired with `minecraft:red_shrub`, as vanilla has no potted form
- **Concrete & Wool Slabs/Stairs and Cushions (80)**: All 16 dye colors (`white`, `orange`, `magenta`, `light_blue`, `yellow`, `lime`, `pink`, `gray`, `light_gray`, `cyan`, `purple`, `blue`, `brown`, `green`, `red`, `black`) of `*_concrete_slab`, `*_concrete_stairs`, `*_wool_slab`, `*_wool_stairs`, and `*_cushion` -> matching `minecraft:*` IDs
- **Poplar Boat Entities (`26.3`+)**: Saved `buildscape:poplar_boat` entities also convert to `minecraft:poplar_boat`
- **Cushion Entities (`26.3`+)**: Saved `buildscape:cushion` entities migrate losslessly to `minecraft:cushion`, preserving color and position

### `26.4` (347 entries)
Includes all `333` entries from `26.3`, plus `14` new vanilla-parity removals:
- **Icicle (1)**: `icicle` -> `minecraft:icicle`, keeping the Pickaxe base-toggle, migrating saved blocks with `sideless=true`, matching slab and dripstone survival, and filling cauldrons toward Packed Icicle Blocks. Vanilla `26.4` behavior now applies to multi-block icicle light-melting and growth.
- **Snow & Packed Ice Brick Shapes (6)**: `snow_bricks_slab`, `snow_bricks_stairs`, `snow_bricks_wall` -> `minecraft:snow_brick_*`; `packed_ice_bricks_slab`, `packed_ice_bricks_stairs`, `packed_ice_bricks_wall` -> `minecraft:packed_ice_brick_*`
- **Calcite, Ice & Snow (7)**: `calcite_slab`, `calcite_stairs`, `calcite_wall`, `chiseled_packed_ice`, `ice_crystal`, `packed_ice_bricks`, `snow_bricks` -> matching `minecraft:*` IDs
- **`26.4` Trade Parity**: Dropped the `26.4` Fabric and NeoForge icicle trade now shipped by vanilla `26.4` by @HoYin1600p

### Backport Worldgen Overlap Removals
- Buildscape's legacy swamp mangrove propagule patches no longer generate on `1.19.2` and newer, where vanilla adds mangrove swamps natively
- Buildscape's wildflower patches are no longer added to biomes on `26.x`

### Preserved Custom Blocks & Removed Legacy Features
- **Preserved Custom Collisions (kept across all post-`1.18.2` versions)**: `red_sand`, `red_sandstone`, `red_sandstone_stairs`, `red_sandstone_slab`, `red_sandstone_wall`, `quartz_pillar`, and `calcite_pillar` remain registered as Buildscape blocks.
- **Removed Custom Sulfur Cube Seating (`26.2`, `26.3`, `26.4`)**: Removed Buildscape's custom Sulfur Cube cushion seating mixins and `sitable` archetype/tag across all `26.x` versions while keeping the 7 vanilla block-swallowing archetype tags in `shared/`.
- **Removed Legacy Features (all versions)**: Retired the legacy zoom feature, `FlowerCluster`, `FlowerStacking`, and `test_trophy` by @KyroXova
- **Legacy Chain Remap (`26.x`)**: Remapped legacy `minecraft:chain` recipe ingredients to `minecraft:iron_chain` on `26.2`, `26.3`, and `26.4` by @KyroXova
- **Duplicate Recipe Cleanup**: Removed duplicate vanilla wood, Frost Rose stew, and retired crafting recipes by @HoYin1600p

## Improvements

- Split overlay blocks into flat (`moss_overlay`, `snow_overlay`) and shaped (`*_overlay_shaped`) blocks, reducing overlay BlockStates from **`73,728` down to `3,168`** while preserving full flush, stair, and slab visuals by @KyroXova & @HoYin1600p
- Standardized **Creative Tab ordering**: placed `sculk_pillar`, `snowy_leaves`, and sculk slabs/stairs/vertical slabs/walls after `bedrock_pane`; interleaved all 36 light bulbs after `gold_ornament_trophy`; and ordered saws, templates, trophies, glow string light, and ice blocks consistently by @KyroXova
- Reduced UI item-grid fill calls by 40%, closed the 1px right-bevel gap on the inline Presets tab to match `4.1.3` metallic gradients, and matched Saw, Wrench, and Pillar HUD panels to active light/dark config themes by @KyroXova
- Improved saw preview layout across variable-width shape labels and used 1:1 un-squashed UVs on slab/stair overlay templates by @KyroXova
- Updated textures for White String Light, saw overlay, string light template, Wrench, and config screen sun/moon icons by @KyroXova
- Rebalanced crafting recipes: **Cushion** (`3 wool slabs -> 1 cushion`), **Festive Stocking** (`3 leather -> 2 stockings`), **Bolted Steel Pillar**, **Straw Bed**, and **Stripped Ashpen**, and restored `4.1.3` **Quartz Pillar** and **Cushion** recipes by @HoYin1600p & @KyroXova
- Moved world rules into their dedicated World Rules section and fixed World tab scroll height by @KyroXova
- Honored Fabric/Forge block protection events for hammer replacement, tree chopping, sign frames, and wrench rotations; protected extended pistons; and aligned hammer harvest tier/tool loot by @KyroXova & @HoYin1600p
- Updated obsidian tool tiers and snowy leaves hoe tags, and added `4.2.0` ice and sculk families to `1.20.x` tag overrides by @HoYin1600p

## Fixes

### Cross-Version Parity & World Migration
- Fixed copper rod placement and removal crashes on Forge `1.20.1`/`1.20.4` and NeoForge `1.20.1` by registering raw `PoiType` entries in Forge's POI lookup map by @KyroXova
- Restored 88 missing Minecraft `1.21` copper and tuff crafting and stonecutting recipes on `1.20.1`, `1.20.4`, and `1.20.6` by @KyroXova
- Added missing crafting recipes for `exposed_copper_bulb`, `weathered_copper_bulb`, and `oxidized_copper_bulb` and changed the `copper_trapdoor` crafting ingredient from `6x copper_block` to `6x copper_ingot` across `1.18.2`-`1.20.6` by @KyroXova
- Fixed `copper_wall_torch` dropping a vanilla torch instead of `copper_torch` across `1.20.4`-`1.21.4` by @KyroXova
- Fixed bamboo signs and wall signs dropping nothing on Fabric `1.18.2` and `1.19.2`, and mangrove signs and wall signs dropping nothing on Fabric `1.18.2` by @KyroXova
- Migrated legacy persistent player data, `BuildscapeData`/`ForgeData`/`NeoForgeData` block-entity tags (with recursive merge on `26.2`/`26.3` Forge and presence-sensitive partial-tag guards on `1.18.2`-`1.20.4` Fabric), lenient UUID readers, and pre-`26.x` flat shelf items by @HoYin1600p
- Hardened legacy item-stack upgrades across `1.20.6`-`26.4` to preserve `RealCount` and root metadata (`ForgeCaps`), avoid resurrecting stale `RealCount` values, read unsigned legacy byte counts, and cap oversized saved stacks at `99` with warnings instead of failing on save by @HoYin1600p
- Fixed `1.20.1` cherry `dirt_provider` and swamp `minecraft:mud` worldgen features and removed obsolete `buildscape:mud*` tag/loot references by @KyroXova
- Fixed `26.3` and `26.4` `glow_string_light` drops, kept the pale moss planter in `26.3` composter loot, and aligned `26.2` `RemovedIdAliases` single-registry guard and `BiomeTintData` chunk-key merging by @KyroXova & @HoYin1600p
- Fixed `1.21.1` hollow log crawling and `1.21.4` block/item registration IDs and empty tag checks by @KyroXova

### Security & Exploit Prevention
- Fixed anvil shift-click duplication and restored 1-item output count for festive glint shard anvil conversion (instead of glinting a full stack with one shard) by @KyroXova
- Fixed repeatable survival glass duplication when rotating a Hollow Log with the wrench, and swapped differently colored Hollow Log glass covers on 180-degree structure rotation and mirroring by @HoYin1600p
- Enforced claim, Adventure `mayBuild()`/`CanPlaceOn`, and neighbor protection checks across pillar placement, smoke-vent column merges, stacked-cake delegation, composter planters, hollow-log scaling, podzol bonemeal, and hammer replacement (requiring game-master status for test blocks and blocking filled replacements) by @HoYin1600p
- Blocked shift-clicking hidden or non-pickup Builder's Workbench slots and prevented generated previews from dropping out of the workbench container by @HoYin1600p
- Preserved stored player items across hollow logs, decorated pots, shelves, and icicle cauldrons even when `doTileDrops` is `false` by @HoYin1600p
- Prevented gainful runtime stonecutting cycles across categories and fixed durability recipe damage overflow by @KyroXova & @HoYin1600p

### Blocks, Lighting & Transparency
- Fixed `1%`-`99%` translucent placement preview rendering across all supported versions by @KyroXova
- Fixed glass stairs, stained/mosaic glass stairs and slabs, vertical glass slabs/stairs, grates, and steel mesh culling blocks underneath (`noOcclusion` across 290 registrations), and gated `ModSlabBlock` glass face culling by slab shape coverage by @KyroXova & @HoYin1600p
- Fixed transparency regressions on glass slabs, stairs, trapdoors, ladders, and poplar leaves, as well as flat book shading/occlusion and beacon beam stoppers/clipping (with null-level guard) by @KyroXova & @HoYin1600p
- Fixed `1.18.2`-`1.21.4` entity render exception handling so Pillar spawn-egg fallbacks and Hollow Log failure caches activate cleanly, refreshed Hollow Log armor-stand visuals on NBT/component changes, and restored render/tooltip state via `finally` blocks by @HoYin1600p
- Moved `aurorite_crystal`, `*_overlay*`, `big_*_candle`, `smoke_vent`, and `icicle` to their proper cutout/translucent render layers, disabled suffocation/view-blocking/conduction on icicle blocks, and kept opaque copper bulbs solid by @KyroXova & @HoYin1600p
- Fixed upside-down (`half=top`) `snowy_grass_block_stairs` showing dirt instead of snow by @KyroXova
- Fixed overlay flushing on non-full blocks (slabs, carpets, cushions, bulbs), prevented overlays from replacing existing overlays, clipped vertical stair side overhangs, and eliminated top-cap z-fighting by @KyroXova
- Fixed cushion upside-down placement (`Direction.DOWN`), rejected full/non-replaceable target blocks, prevented cushions from flushing onto other cushions, and dismounted seated players immediately when sit-able blocks are broken underneath them by @KyroXova
- Fixed inverted light bulb light emission vs model state and lit the festive lamp on `26.2` by @KyroXova & @HoYin1600p
- Fixed `11` `quartz_pillar` models and bamboo vertical slab/stair overrides on `1.18.2`/`1.19.2`, plus restored missing cutout/translucent textures by @KyroXova

### Pillars, Pipes, Jars, Stockings & Item Frames
- Fixed pillar rendering, wrench rotation, variant handling, duplicate dye colors up to max, bounded chunk sync, safe resets, full-color interaction result parity, and cleared-state persistence by @KyroXova & @HoYin1600p
- Fixed experience pipe flow, `26.x` pipe fluid render types, hollow log water surface parity with pipes, interior lighting, sustained fluid outflow ticking, overlapping async pipe search recalculation, and strict BFS network limits by @KyroXova & @HoYin1600p
- Fixed Glass Jar milk/stew interactions, wobble, nested jar rendering, fluid light state persistence, golden jar icon, and dropping stored contents on break by @KyroXova & @HoYin1600p
- Guarded chunk-boundary neighbor reads across conduit supply, shelf side-chains, copper weathering, and legacy `1.18.2`-`1.21.4` double-chest copper oxidation by @HoYin1600p
- Fixed Festive Stocking losing support (returns air instead of floating) and dropping stored contents on break, plus fixed the stocking trophy ID in the `christmas_every_day` advancement by @HoYin1600p
- Fixed colored item frame placement, damage tinting, invalid variant fallbacks, cleared-frame persistence across reloads, and pending frame detail edits by @KyroXova

### Tools, Recipes & Gameplay
- Fixed strawbed right-click crashes, planter soil/plant survival, clover loot dropping one clover per `flower_amount`, creaking heart cooldowns, and decorated pot shattering tool checks by @KyroXova & @HoYin1600p
- Fixed decorative sculk blocks dropping without silk touch, restored the vanilla bone meal pool in composter loot tables with `explosion_decay`, and honored `survives_explosion` in string light drops by @KyroXova & @HoYin1600p
- Fixed shaped recipe collisions, steel pipe recipes, and early `saw_template_attach` return by @KyroXova & @HoYin1600p
- Added `buildscape:decorated_pot` support across all 17 trapped and dyed pot recipes on `1.20.1`, and deduplicated `suspicious_stew_frost` on `26.3` and `26.4` by @HoYin1600p
- Added all 6 snowy leaves to compostables across `1.18.2`-`26.4`, including NeoForge `compostables.json` data maps on `1.21.1`, `1.21.4`, and `26.2`, and cleaned up stray mangrove vertical slab/stair pickaxe tags by @HoYin1600p
- Fixed duplicate firework explosion tooltips on the Infinite Phoenix star, preserved firework star shape carryover across `1.20.6`-`26.4`, and deduplicated Forge/NeoForge tooltips by @HoYin1600p & @KyroXova
- Fixed `26.2`-`26.4` Escape key closing config screens, screen resize/scale transitions, item icon scaling, mid-session `/op` config-screen access, and `OPEN` edit-mode boolean world rules on `26.2`-`26.4` by @KyroXova & @HoYin1600p
- Fixed custom firework stars/rockets, custom froglights, music discs, packed icicle cauldron production, haze clipping/dyeing, cascade hydration/particles, firefly night detection, shears leaf speed, sculk catalyst parity, copper weathering/chains, and mob chains ported from `4.1.x` by @KyroXova & @ItzDGA
