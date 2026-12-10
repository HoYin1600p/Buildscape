# BuildScape 5.0.0 / 4.2.0 (Unreleased)

> Final release version number (`5.0.0` or `4.2.0`) is pending confirmation. This changelog summarizes the changes on `dev/kyro-5.0.0` since `main`.

**Full comparison:** [`main...dev/kyro-5.0.0`](https://github.com/HoYin1600p/Buildscape/compare/main...dev/kyro-5.0.0)

## Added

### Multi-Version Support (`1.18.2` - `26.4`)

- Unified shared mod code and assets into a cross-version architecture supporting **1.18.2**, **1.19.2**, **1.20.1**, **1.20.4**, **1.20.6**, **1.21.1**, **1.21.4**, **26.2**, **26.3** (Fabric, Forge, NeoForge), and upcoming **26.4** support.
- Added version-specific content exclusions and loot table / optional tag overrides for `26.3` and `26.4`.

### Blocks, Tools & World Rules

- Added **439 Vertical Stairs** along with vertical slab and vertical stair placement previews and an adjustable `0%`-`100%` translucent preview opacity slider.
- Added **String Light** shape variants, **Glow String Light**, **Iron / Diamond / Netherite Saws**, and **Shape Templates**, with saw cycling, drops/tooltips, and JEI integration.
- Added **Biome Brush** persistent biome tint painting with chunk synchronization across versions.
- Added the `cushionEntities` world game rule override and config toggle on versions with vanilla cushions, defaulting to entity cushions with physics and supporting instant runtime switching without a world reload.

## Improved

- Restored paired light and dark configuration themes, animated toggles, presets alignment, loader/version display, and safe custom background loading.
- Preserved out-of-range particle settings until confirmed, preserved the client's last-applied preset preference, and improved protected-edit feedback and permission enforcement.
- Improved saw preview layout and alignment across variable-width shape labels.
- Removed the legacy zoom feature and associated keybindings.

## Fixed

### Gameplay, Sitting & Cushions

- Fixed breaking sit-able blocks (such as Log Slabs) underneath a seated player so the player dismounts immediately.
- Removed BuildScape cushions on `26.3` and `26.4` in favor of version-appropriate cushion behavior.
- Fixed strawbed right-click crashes, planter soil/plant survival, carpet/layer block stacking, and hollow log crawling on `1.21.1`.

### Blocks, Lighting & Transparency

- Fixed 1%-99% translucent placement preview rendering across versions.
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
