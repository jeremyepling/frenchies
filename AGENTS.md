# Frenchies

Keep each Frenchie feature on every supported target. Share gameplay and regression cases. Isolate API differences in loader or version adapters. Omit an integration only where its provider is unavailable for that Minecraft version and loader. For Create use official releases only. Check both provider presence and absence when changing a gate.

Use **26.3 Fabric** for fast local iteration. Run the smallest relevant check on this one target and use `:26.3-fabric:assemble -PskipPlaytestSync` for disposable packaging. If a fixture requires a different version or loader, report the coverage gap and keep the local pass on 26.3 Fabric unless Jeremy asks for broader coverage. The Stonecutter editing target is independent of the test target.

CI runs in the background. Never wait for CI or the automatic patch workflow to merge, package or finish a task. Follow the workspace publishing rules after focused local checks. Report CI failures with the affected commit and run link, then defer repairs until requested.

When this checkout is part of Jeremy's local Minecraft workspace, also read `C:\code\minecraft\AGENTS.md` for shared worktree, testing and publishing rules.

This checkout builds Fabric and NeoForge targets for Minecraft 1.21.1 with Java 21 and Minecraft 26.1.2, 26.3, 26.4 and 26.4.1 with Java 25. Run the checked-in Gradle wrapper with Java 25. Check `versions/<minecraft-version>-<loader>/gradle.properties` for dependency versions. Shared code and resources live under `src/main`. Loader-specific sources live under `src/fabric` and `src/neoforge`. Version-specific resources live under `versions/<minecraft-version>/resources` and target overrides under `versions/<minecraft-version>-<loader>/target`. Keep gameplay, equipment, crafting and player interfaces shared across Minecraft targets. Use target-specific code for Minecraft, loader or optional provider API differences. Preserve existing entity, item, attachment, courier-save and resource identifiers when changing persistence. The standalone mod owns its tests under `frenchies`.

The Stonecutter source editing target is 26.1.2 NeoForge. CI starts each packaged 26.1.2 jar on its matching dedicated server and summons a Frenchie. When extending support, also join a dedicated server with the same jar and verify front-pack pickup, rendering, and release.

The editable outfit projects live in `art/blockbench/adventure-outfits/` in the active Frenchies checkout. Preserve saved Blockbench edits and linked textures. When applying a saved edit to the game, compare the project with the shared Java model and runtime textures, carry over the intended changes, and verify the affected outfit in a scripted client. Keep the editable project and its corresponding runtime changes together in Git. [Blockbench outfit workflow](art/blockbench/adventure-outfits/Start%20Here.md)

Add gameplay GameTests under `src/sharedGameTest` and register them in `CompanionTests` so both loaders run the same cases with the same IDs, structures and timing. The Fabric test mod under `src/gametest` also exercises Fabric's targeting and packed-courier hooks.

During iteration, run the smallest check that exercises the change. Run the target’s `test` task for value and timing rules. For world behavior, run a filtered headless case, for example `./gradlew '-PgameTestFilter=frenchies:frenchie_bedtime' :26.3-fabric:runGameTestServer`. Reserve multi-target local passes for explicit requests. Inspect the selected test names, counts and failures. CI builds all targets on pushes and pull requests. Ready PRs, pushes and manual builds also run GameTests, client startup and packaged 26.1.2 server checks.

Independent headless and scripted-client checks can run concurrently when their build outputs, game directories and ports are separate. Each target writes under `versions/<minecraft-version>-<loader>/build`, `run` and `.tmp`. Use the workspace `Invoke-MinecraftCheck.ps1` launcher and include every checkout a run can write. Reserve the desktop lock for steps using Windows input, focus or desktop capture.

For NeoForge input, HUD, dialog, rendering or save/rejoin behavior, run the matching real-client scenario with `scripts/test_dev_world.ps1` and pass `-Target` with the Minecraft version. Use `scripts/test_delivery_multiplayer.ps1 -Target 26.1.2` for courier handoffs and `scripts/test_playful_interactions.ps1 -Target 26.1.2` for playful poses. All three scripts accept 1.21.1, 26.1.2, 26.3, 26.4 and 26.4.1. They default to 26.1.2, keep disposable game directories and use separate ports for multiplayer runs. The singleplayer script requires a closed source world. Report which scenario, target and revision were verified.

## Shared Minecraft Toolkit

Read the workspace minecraft-toolkit skill when changing shared code. Check module selection and revision in `gradle/toolkit/toolkit.properties`. Edit shared Java in `minecraft-toolkit` and use its `Sync-Toolkit.ps1` to refresh the checked-in snapshot. The build generates private classes per target. Run final tests and packaging without the local `toolkitDir` override. Players need no separate toolkit jar.

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
For shared changes, check the workspace impact report and the participating repositories before editing. Verify standalone behavior as well as each affected contract.
