# Frenchies

Start integration on **1.21.1 NeoForge**. Every feature, control, UI change and fix must reach every supported version and both loaders in this checkout. Keep one shared implementation and regression case. Limit version-specific adapters to API, resource format and provider differences. Omit integrations only on targets without a compatible provider. Use official Create releases only. Check both provider presence and absence when changing a gate. After focused checks, run `./Invoke-MinecraftParity.ps1 -Checkout <this-checkout>` from the Minecraft workspace to test, assemble and compile scripted fixtures for every declared target. Verify affected gameplay paths on the applicable targets. Report build, server and client coverage separately.

CI runs in the background. Never wait for CI or the automatic patch workflow to merge, package or finish a task. Follow the workspace publishing rules after focused local checks. Report CI failures with the affected commit and run link, then defer repairs until requested.

When this checkout is part of Jeremy's local Minecraft workspace, also read `C:\code\minecraft\AGENTS.md` for shared worktree, testing and publishing rules.

This checkout builds Fabric and NeoForge targets for Minecraft 1.21.1 with Java 21 and Minecraft 26.1.2, 26.3, 26.4.1 with Java 25. Run the checked-in Gradle wrapper with Java 25. Check `versions/<minecraft-version>-<loader>/gradle.properties` for dependency versions. Shared code and resources live under `src/main`. Loader-specific sources live under `src/fabric` and `src/neoforge`. Version-specific resources live under `versions/<minecraft-version>/resources` and target overrides under `versions/<minecraft-version>-<loader>/target`. Keep gameplay, equipment, crafting and player interfaces shared across Minecraft targets. Use target-specific code for Minecraft, loader or optional provider API differences. Preserve existing entity, item, attachment, courier-save and resource identifiers when changing persistence. The standalone mod owns its tests under `frenchies`.

The Stonecutter source editing target is 26.1.2 NeoForge. CI starts each packaged jar on its matching dedicated server and checks the same Frenchie after reopening. Keep the matrix derived from .github/mod-ci.json and the target properties. For a release, follow docs/testing.md to record the pinned restart receipts. When extending support, also join a dedicated server with the same jar and verify front-pack pickup, rendering, and release.

The editable outfit projects live in `art/blockbench/adventure-outfits/` in the active Frenchies checkout. Preserve saved Blockbench edits and linked textures. When applying a saved edit to the game, compare the project with the shared Java model and runtime textures, carry over the intended changes, and verify the affected outfit in a scripted client. Keep the editable project and its corresponding runtime changes together in Git. [Blockbench outfit workflow](art/blockbench/adventure-outfits/Start%20Here.md)

Add gameplay GameTests under `src/sharedGameTest` and register them in `CompanionTests` so both loaders run the same cases with the same IDs, structures and timing. The Fabric test mod under `src/gametest` also exercises Fabric's targeting and packed-courier hooks.

During iteration, run the smallest check that exercises the change. Run the target’s `test` task for value and timing rules. For world behavior, run a filtered headless case, for example `./gradlew '-PgameTestFilter=frenchies:frenchie_bedtime' :1.21.1-neoforge:runGameTestServer`. Reserve multi-target local passes for explicit requests. Inspect the selected test names, counts and failures. Ready PRs, qualifying pushes and manual builds also run GameTests, client startup and packaged server checks.

Independent headless and scripted-client checks can run concurrently when their build outputs, game directories and ports are separate. Each target writes under `versions/<minecraft-version>-<loader>/build`, `run` and `.tmp`. Use the workspace `Invoke-MinecraftCheck.ps1` launcher and include every checkout a run can write. Reserve the desktop lock for steps using Windows input, focus or desktop capture.

Run `./scripts/test_dev_world.ps1 -Target 1.21.1 -Loader neoforge -All` with PowerShell 7 for singleplayer checks, including sleep, front-pack persistence, status icons and delivery. Use `-Loader fabric` for Fabric. Supply `-SourceWorld <closed-save-directory>` to copy a matching save. The two-client scripts `./scripts/test_delivery_multiplayer.ps1` and `./scripts/test_playful_interactions.ps1` use NeoForge. All three runners default to 1.21.1 NeoForge and accept every supported game version. They keep disposable saves, logs and captures under `versions/<target>-<loader>/.tmp/`. Report the scenario, target and revision verified.

## Shared Minecraft Toolkit

Read the workspace minecraft-toolkit skill when changing shared code. Check module selection and revision in `gradle/toolkit/toolkit.properties`. Edit shared Java in `minecraft-toolkit` and use its `Sync-Toolkit.ps1` to refresh the checked-in snapshot. The build generates private classes per target. Run final tests and packaging without the local `toolkitDir` override. Players need no separate toolkit jar.

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
For shared changes, check the workspace impact report and the participating repositories before editing. Verify standalone behavior as well as each affected contract.
