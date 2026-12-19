# Verifying Frenchies

Start with 26.3 Fabric on JDK 25. In the Minecraft workspace, run `./Invoke-MinecraftParity.ps1 -Checkout <feature-checkout>` to test, assemble and compile scripted fixtures on every supported version and loader. Use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

The singleplayer runner accepts `-Target` and `-Loader` for both loaders. Use `-Target 26.3 -Loader fabric` for integration. The multiplayer runners use NeoForge server and input events. Provider cases need the corresponding provider.

Use the delivery and frontpack cases in `scripts/test_dev_world.ps1` against a closed save. Check full capacity, owner identity and post-reload item counts. For the cross-mod test use FloraFauna’s companions scenario with all four mods. Keep optional provider tests separate from vanilla equipment checks.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

## Optional providers

Use Python 3.11 or newer. The regular build still runs without optional integrations. The Optional integrations workflow reads all targets from `.github/mod-ci.json` and runs the providers pinned in [the matrix](../gradle/providers.json). From a guarded headless checkout, run `python -B scripts/provider_matrix.py run 1.21.1-neoforge` or pass several target IDs. A successful Gradle launch needs a fresh XML report with each expected Frenchies test present and passing. Scope the run to the Frenchies namespace because some provider jars include unrelated development tests.

- Run `./scripts/test_create_restart.ps1` for the dedicated-server cargo restart. The same dog must hold five named items after two fit in the chest, wait for an explicit resume, and finish with 69 in storage.
- Run `./scripts/test_dev_world.ps1 -Scenario backpack -Target 1.21.1 -Loader neoforge` with the official Create Field Day archive to check the wheel gait and the Explorer satchel.
- Run `./scripts/test_dev_world.ps1 -Scenario frontpack -Target 1.21.1 -Loader fabric -AccessoryProvider trinkets -SourceWorld <closed-save>` for the legacy cape slot. Use `trinkets_updated`, `curios` or `baubles` on matching targets. A requested provider must write its completion marker. The runner can also read IDs from jars supplied with `-AccessoryJar`.

Run `python -B -m unittest discover -s scripts` and `python -B -m unittest discover -s scripts/field_day` to check target selection, report validation and generated stations without launching Minecraft.

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Use the workspace playtest build to advance the patch locally and verify the installed jar. Keep CI in the background. An explicit version increase in the same push takes precedence.
