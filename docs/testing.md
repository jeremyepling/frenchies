# Verifying Frenchies

Start with 26.3 Fabric on JDK 25. In the Minecraft workspace, run `./Invoke-MinecraftParity.ps1 -Checkout <feature-checkout>` to test, assemble and compile scripted fixtures on every supported version and loader. Use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

The singleplayer runner accepts `-Target` and `-Loader` for both loaders. Use `-Target 26.3 -Loader fabric` for integration. The multiplayer runners use NeoForge server and input events. Provider cases need the corresponding provider.

Use the delivery and frontpack cases in `scripts/test_dev_world.ps1` against a closed save. Check full capacity, owner identity and post-reload item counts. For the cross-mod test use FloraFauna’s companions scenario with all four mods. Keep optional provider tests separate from vanilla equipment checks.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Use the workspace playtest build to advance the patch locally and verify the installed jar. Keep CI in the background. An explicit version increase in the same push takes precedence.
