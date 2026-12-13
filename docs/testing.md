# Verifying Frenchies

Use JDK 25 and the local wrapper. Run `./gradlew :26.1.2-neoforge:test :26.1.2-neoforge:assemble -PskipPlaytestSync` and repeat for Fabric. In the Minecraft workspace use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

Use the delivery and frontpack cases in `scripts/test_dev_world.ps1` against a closed save. Check full capacity, owner identity and post-reload item counts. For the cross-mod test use FloraFauna’s companions scenario with all four mods. Keep optional provider tests separate from vanilla equipment checks.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Wait for **Main patch**, then fast-forward your local `main` before building playtest jars. An explicit version increase in the same push takes precedence.
