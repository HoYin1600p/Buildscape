# Buildscape TODO

## Build-Time Resource & Model Version Adapter (`shared/build-logic`)

- **Status:** Planned
- **Target Window:** Post-`4.2.0` release stabilization cycle (`4.2.1` / `4.3.0`, immediately after `4.2.0` ships and stabilizes across all supported loaders and versions)

### Why It Is Deferred Until After `4.2.0`

`4.2.0` is in final audit and stabilization across 10 Minecraft versions (`1.18.2` through `26.4`) and 27 loader/version build targets. Rewriting resource synchronization, model generation, or loot-table/tag packaging in `shared/build-logic` mid-release would introduce risk of silent missing-model, broken-recipe, or loot-table regressions right before release. Keeping the adapter out of `4.2.0` protects release stability and ensures `4.2.0` ships cleanly before touching build-time resource generation.

### Why It Is Needed

Currently, `shared/` holds the canonical `26.2` resource layout (`23,910` JSON files), while the `versions/*` submodules carry `35,720` additional version-specific JSON files (`59,630` resource JSON files total) to account for pack format and schema differences across `1.18.2`-`26.4`:

| Module | `blockstates` | `models/block` | `models/item` | `items` (`1.21.4+`) | `loot_table(s)` | `tags` | `recipes` / `pack` | `advancement(s)` | `lang` | Other JSON | Total JSON |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `shared` | 3,782 | 8,261 | 3,812 | 3,767 | 3,767 | 333 | 17 | 50 | 1 | 120 | 23,910 |
| `versions/1.18.2` | 231 | 643 | 204 | 0 | 3,969 | 318 | 22 | 50 | 1 | 13 | 5,451 |
| `versions/1.19.2` | 231 | 643 | 204 | 0 | 3,969 | 318 | 22 | 50 | 1 | 13 | 5,451 |
| `versions/1.20.1` | 180 | 616 | 155 | 0 | 3,881 | 379 | 17 | 50 | 1 | 32 | 5,311 |
| `versions/1.20.4` | 180 | 616 | 155 | 0 | 3,881 | 379 | 17 | 50 | 1 | 32 | 5,311 |
| `versions/1.20.6` | 180 | 616 | 155 | 0 | 3,881 | 379 | 17 | 50 | 1 | 32 | 5,311 |
| `versions/1.21.1` | 127 | 546 | 102 | 0 | 137 | 63 | 12 | 2 | 1 | 32 | 1,022 |
| `versions/1.21.4` | 127 | 546 | 102 | 91 | 137 | 63 | 12 | 2 | 1 | 32 | 1,113 |
| `versions/26.2` | 0 | 0 | 0 | 0 | 0 | 1 | 2 | 0 | 0 | 5 | 8 |
| `versions/26.3` | 0 | 251 | 0 | 0 | 3,054 | 2 | 6 | 0 | 0 | 59 | 3,372 |
| `versions/26.4` | 0 | 251 | 0 | 0 | 3,054 | 2 | 5 | 0 | 0 | 58 | 3,370 |
| **`versions/*` Sum** | **1,256** | **4,728** | **1,077** | **91** | **25,963** | **1,904** | **132** | **254** | **7** | **308** | **35,720** |

Key duplication drivers:
- **Loot tables (`25,963` files, `72.7%` of `versions/*`):** Repeated across `1.18.2`-`1.20.6` (folder `loot_tables/` vs `loot_table/`) and `26.3`/`26.4` due to minor schema/directory changes.
- **Blockstates & Models (`7,061` files, `19.8%` of `versions/*`):** Duplicated for `1.21.4+` `items/` model definitions, `26.3+` model schema adjustments, and backport/vanilla-block overrides.
- **Tags & Advancements (`2,158` files, `6.0%` of `versions/*`):** Duplicated for `tags/blocks/` vs `tags/block/`, `advancements/` vs `advancement/`, `icon.id` vs `icon.item`, and version-gated block exclusions.

Notice that `versions/26.2` requires only `8` JSON files because `shared/` is authored in `26.2` format. With a build-time adapter, all other versions can achieve similar minimalism.

### Planned Architecture (`shared/build-logic/common.gradle`)

Extend the existing `syncResources` (`IncrementalProcessResourcesTask`) pipeline in `shared/build-logic/common.gradle` so resources remain canonical in `shared/` and are adapted at build time per target Minecraft version (zero runtime overhead in-game):

1. **Loot Table Adapter:** Map canonical `loot_table/` <-> `loot_tables/` (`< 1.21`) and apply per-version JSON schema transforms (e.g., `1.18.2`-`1.20.6`, `26.3+`) during resource sync.
2. **Tags & Advancements Adapter:** Automatically rewrite `tags/block/` <-> `tags/blocks/`, `tags/item/` <-> `tags/items/`, `advancement/` <-> `advancements/`, and `icon.id` <-> `icon.item`, while filtering out version-excluded block/item IDs from a single version manifest.
3. **Item & Block Model Adapter:** Auto-generate `1.21.4+` `items/<id>.json` client item definitions from canonical item models where no custom override exists, and apply `26.3+` model schema patches automatically instead of duplicating `251` model files per version.
4. **Version-Gated Backport Assets:** Move backport-only vanilla-parity assets into `shared/backports/<max-mc>/` and include them conditionally when `targetMc <= maxMc`.
5. **Canonical `crafting.json` + Patch Overlays:** Keep a single canonical `crafting.json` in `shared/` with small per-version delta patches rather than maintaining full copies per version.
6. **Override Escape Hatch:** Keep `versions/<mc>/common/src/main/resources/` as a thin override layer for genuine one-off edge cases that cannot be expressed cleanly as a rule.

### Acceptance Criteria

- All 27 loader/version build targets compile, process resources, and package cleanly with identical in-game visuals, blockstates, recipes, tags, and loot tables.
- Total JSON file count across `versions/*` drops from `35,720` to `< 1,500` (~95% reduction).

## Enable Minecraft 26.4 NeoForge and Forge Targets

- **Status:** Planned
- **Target Window:** Post-`4.2.0` / once `26.4` loader releases stabilize

### Pending Changes

1. **`shared/properties/26.4.properties`:** Replace unavailable `neoforge.version=26.4.0.101` with an available release on `maven.neoforged.net` (e.g., `26.4.0.34-beta` or `26.4.1.3-beta`), and update `minecraft.version=26.4-pre-1` to `26.4` (also required by CMA `0.3.0`).
2. **`targets.json` and `shared/properties/26.4.properties`:** Enable `forge:26.4` using an available Forge `26.4` build from `maven.minecraftforge.net` (`26.4-67.0.1`..`67.0.8` or `26.4.1-68.0.0`..`68.0.1`).
