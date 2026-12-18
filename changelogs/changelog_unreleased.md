# BuildScape 4.2.0 (Unreleased)

> Upcoming `4.2.0` release notes summarizing the changes on `dev/kyro-4.2.0` since `main`.

**Full comparison:** [`main...dev/kyro-4.2.0`](https://github.com/HoYin1600p/Buildscape/compare/main...dev/kyro-4.2.0)

## Added

### Multi-Version Support (`1.18.2` - `26.4`)

- Unified shared mod code and assets into a cross-version architecture supporting **1.18.2**, **1.19.2**, **1.20.1**, **1.20.4**, **1.20.6**, **1.21.1**, **1.21.4**, **26.2**, **26.3** (Fabric, Forge, NeoForge), and upcoming **26.4** support.
- Added version-specific content exclusions and loot table / optional tag overrides for `26.3` and `26.4`, plus real copper doors, trapdoors, and grates on `1.20.x`.

### Light Bulbs, Glow Lights, Bulbs & Insider Rewards

- Added **36 Light Bulb** variants (**18 Normal** + **18 Inverted**) with all-direction placement, right-click and redstone power toggling, matching on/off light emission, translucent render layers, 54 crafting/conversion recipes, and interleaved creative tab placement after `gold_ornament_trophy`.
- Re-registered **Classic Creeper Jar** (`classic_creeper_jar`) as an API-gated Buildscape Insider Reward (`#buildscape:classic_creeper_jar_bases` + `creeper_head` recipe via `buildscape:jar_contents_copy` preserving stored jar NBT/components and preventing self-crafting).
- Added the **Buildscape Insider Rewards** system (`RewardApiClient`, `RewardClaimService`, `PlayerUnlockManager`, `RewardRegistry`) with Mojang session verification, dynamic API rewards catalog, live GUI-open sync (`PauseScreenMixin`, `BuildScapeConfigScreen`), per-dev `ALL` vs `Claimed Only` access, and server/client container, item-frame, creative-tab, and action-bar enforcement.
- Added **Colored Glow Lights** with dye recipes and Glow String Light off-state texture.

### Blocks, Overlays, Templates & Decoratives

- Added **439 Vertical Stairs** along with vertical slab and vertical stair placement previews and an adjustable `0%`-`100%` translucent preview opacity slider.
- Added **Overlay Templates** (`moss_overlay`, `snow_overlay`, red/orange/yellow/pale moss overlays) with side-face placement, 1:1 placement preview, solid-support checks, `DROP_Y` vertical offset, **Flush Overlays** toggle, and slab/stair/vertical-stair adaptation.
- Added **String Light** shape variants, **Iron / Diamond / Netherite Saws**, and **Star Shape Templates** with crafting-grid template swapping/removal preserving tool durability, drops/tooltips, and JEI integration.
- Added **Customizable Confetti** (up to 5 weighted RGB colors, square swatch tooltips, particle tinting, and Wandering Homemaker preset trades).
- Added **Aurorite Crystal**, **Peppermint** variants, **Triple Cake**, **Amethyst Walls**, and **Ice / Packed Ice / Blue Ice** slabs, stairs, walls, pillars, and vertical stairs/slabs.
- Expanded **Hollow Logs** with miniature armor stands, spawn-egg entities, full-block interior scaling, Wrench rotation, Sneak + Arrow Up/Down sizing, glass covers, entity clamping, fluid outflow/spilling, and interior lighting.
- Added **Biome Brush** persistent biome tint painting with chunk synchronization across versions.
- Added the `cushionEntities` world game rule override and config toggle on versions with vanilla cushions, defaulting to entity cushions with physics and supporting instant runtime switching without a world reload.

## Improved

- Reduced overlay BlockStates from `73,728` to `3,168` by splitting overlays into flat (`*_overlay`) and shaped (`*_overlay_shaped`) blocks while preserving full flush/stair/slab visuals and placement behavior.
- Organized BuildScape Creative Tab ordering (`sculk_pillar`, `snowy_leaves`, `sculk_stairs`/`sculk_slab`/`sculk_vertical_slab`/`sculk_wall` after `bedrock_pane`, interleaved light bulbs, and `classic_creeper_jar` with jars).
- Added inline rounded header search bar + dropdown in the Config Screen, single-line Rewards redemption card with auto-clearing status, Wrench action-bar hologram, ConfigThemes-styled HUD panels, and `26.3`/`26.4` SDL3 key/clipboard controls.
- Restored paired light and dark configuration themes, animated toggles, presets alignment, loader/version display, and safe custom background loading.
- Preserved out-of-range particle settings until confirmed, preserved the client's last-applied preset preference, increased the pipe limit to `1024`, and improved protected-edit feedback and permission enforcement.
- Updated White String Light, saw overlay, string light template, wrench, and config screen sun/moon textures; improved saw preview layout across variable-width shape labels.
- Removed the legacy zoom feature, `FlowerCluster`, and `FlowerStacking`.

## Fixed

### Cross-Version Parity & Migration

- Removed `buildscape:copper_rod` on `1.18.2`-`1.21.4` with cross-loader alias/mapping remaps to `minecraft:lightning_rod`, wiring `minecraft:lightning_rod` as stage 0 of the rod oxidation/waxing/scraping chain.
- Fixed `1.21.4` block/item registration IDs and 9 `1.21.4` mixins, `1.18.2`-`1.20.4` client/dedicated-server isolation, `26.3` Fabric `AuroraSkyManager` chunk load/unload hooks, and ashpen vertical stair parent IDs.
- Fixed tag-based recipe ingredient parsing, `1.21.4` empty tag checks, and deferred NeoForge/Forge recipe injection until after datapack tags bind across `1.21.4` and `26.x`; updated recipes for festive stocking (3 leather -> 2 stockings), bolted steel pillar, straw bed, and stripped ashpen.

### Rewards, Security & Gameplay

- Replaced manual survival locked-reward refund with clean pre-shrink placement cancellation (`EntityPlaceEvent` / `EntityMultiPlaceEvent` on Forge/NeoForge and head-of-`BlockItem.place` cancel on Fabric), preventing ghost blocks, item loss, NBT/component loss, or FakePlayer/dispenser minting while keeping chest/door right-clicks unblocked.
- Excluded opaque copper bulbs from the translucent `_bulb` render layer rule, fixed inverted bulb light emission vs model state, deduplicated Forge/NeoForge tooltips (`TagTooltipHandler.addOnce`), null-checked `SlotPickupGuardMixin`, and preserved core-dev offline fallback while fixing `Claimed Only` DEV badges.
- Fixed breaking sit-able blocks (such as Log Slabs) underneath a seated player so the player dismounts immediately; removed BuildScape cushions on `26.3` and `26.4` in favor of vanilla-parity cushion behavior.
- Fixed strawbed right-click crashes, planter soil/plant survival, carpet/layer block stacking, and hollow log crawling on `1.21.1`.

### Blocks, Lighting & Transparency

- Fixed `1%`-`99%` translucent placement preview rendering across versions.
- Fixed transparency regressions on glass slabs, stairs, trapdoors, ladders, and poplar leaves, as well as flat book shading/occlusion and beacon beam stoppers/clipping.

### Pillars, Pipes, Jars & Item Frames

- Fixed pillar rendering, wrench rotation, variant handling, duplicate dye colors up to max, bounded chunk sync, safe resets, and cleared-state persistence.
- Fixed experience pipe flow, `26.x` pipe fluid render types, glass jar milk/stew interactions, wobble, nested jar rendering, fluid light state persistence, and golden jar icon.
- Fixed colored item frame placement, damage tinting, invalid variant fallbacks, cleared-frame persistence across reloads, and pending frame detail edits.

### Tools, Recipes & Loader Parity

- Honored Fabric/Forge block protection events for hammer replacement, tree chopping, sign frames, and wrench rotations; protected extended pistons and fixed hammer harvest tier/tool loot.
- Prevented gainful runtime stonecutting cycles across categories, fixed durability recipe damage overflow, validated runtime recipe identifiers, and hardened Builder's Workbench and Builder's Pouch menu validation.
- Fixed Escape key closing screens in `26.2`-`26.4`, screen resize/scale transitions, and item icon scaling.
- Ported `4.1.x` fixes for sculk catalyst parity, copper weathering/chains, copper bars in `26.x`, custom froglights, custom firework stars/rockets, music discs, packed icicle cauldron production, haze clipping/dyeing, cascade hydration/particles, firefly night detection, shears leaf speed, and mob chains.
