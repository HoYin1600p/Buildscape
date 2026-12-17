# Codacy PR Review Instructions

## Scope & Architecture
- **Multi-version repository**: Root branch `dev/kyro-4.2.0` (and `main`) mounts branch-linked submodules for `shared/` (cross-version Java, assets, datapacks, and `shared/build-logic/`) and `versions/<mc>/` (`1.18.2` through `26.4`, each with `common`, `fabric`, `forge`, and `neoforge`).
- Inspect changes across **all** modified modules, version adapters, Gradle build-logic scripts, and `.github/workflows/`, not just `shared/` or the root branch.

## What to Prioritize
1. **Cross-Version & Cross-Loader Parity Gaps**:
   - Flag when a feature, blockstate, recipe, loot table, tag, mixin, or bug fix is implemented in one Minecraft version or loader (`fabric` / `forge` / `neoforge`) but missing or diverged in another target version/loader.
   - Check version-boundary differences cleanly (`1.18.2`–`1.20.4` NBT vs `1.20.6+` Data Components; `1.18.2`–`1.21.4` LWJGL/GLFW vs `26.2+` SDL3 input/clipboard).
2. **Concrete Bugs & Safety**:
   - Null-pointer risks, unclosed streams/resources, thread-safety/async race conditions (especially off-thread HTTP/unlock state vs render/server threads), silent exception swallowing, broken `equals`/`hashCode`, invalid registry/tag lookups, and unsafe reflection.
   - Dedicated-server classloading isolation (never reference client-only classes from common/server paths).
   - Mixin target/signature mismatches across versions.
3. **Low-Confidence Findings**:
   - Reserve low-confidence findings for high-value cross-version parity gaps, subtle edge cases, or loader inconsistencies.
   - Do **not** generate generic boilerplate suggestions asking for unit tests on Minecraft client rendering, particle, or GUI classes.

## Intentional Design Decisions & Resolved Items
Do not re-flag resolved review threads or the following documented intentional choices:
- **Upcoming Targets**: Any target marked `"status": "upcoming"` in `targets.json` (such as `26.4`) intentionally runs only the loaders whose artifacts are published.
- **Resolved Review Threads**: Once a review thread is replied to and marked resolved, do not re-suggest the same finding unless a new regression is introduced.
