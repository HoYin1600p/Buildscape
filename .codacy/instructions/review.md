# Codacy Review Instructions (shared submodule)

- `shared/` contains cross-version Java code, assets, datapacks, `shared/build-logic/`, and JUnit 5 tests (`shared/src/test/java`) used across Minecraft `1.18.2` through `26.4` (`fabric`, `forge`, `neoforge`).
- Prioritize cross-version parity (NBT vs Data Components, LWJGL vs SDL3 input, Fabric/Forge/NeoForge event & tag timing), dedicated-server isolation, thread safety on async reward/network calls, and Gradle/CI correctness.
- Reserve low-confidence findings for genuine cross-version/loader parity gaps or subtle edge cases rather than generic boilerplate test requests on client rendering/UI code.
- Respect resolved review threads and do not re-flag findings that were already addressed unless a new regression is introduced.
