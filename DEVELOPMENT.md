# Frenchies development

## Manual playtest

On 1.21.1 NeoForge start in **Frenchie Field Day - Create Yard**. The signed hub links the toy kits, pond, snow garden, cave and train yard. Use your whistle on the exercise wheel to drive the shaft. Use a Create wrench to assign a pickup area and a receiving face, or leash your Frenchie to a seat between train controls and hand it a schedule after assembly.

On 26.x use **Frenchie Field Day - Open Yard**. Adopt Biscuit at the northwest kennel, run the five-obstacle course or throw a ball into the pond. HOME buttons in the Nether and End return you to spawn.

[Create Yard quick start and manual checklist](docs/manual-playtest.md#create-yard-quick-start) · [Rebuild the fixture](scripts/field_day/README.md)

## Development

The [behavior decisions](docs/behavior-decisions.md) record the accepted scope and remaining ideas.

### Agent skills for Frenchies

Read the [Frenchies agent guide](AGENTS.md) in the active checkout for companion behavior, test conventions, and the authored Blockbench assets. Install shared skills through the [Minecraft workspace setup](https://github.com/jeremyepling/minecraft-workspace/blob/main/README.md).

- Use [minecraft-model-iteration](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-model-iteration/SKILL.md) for outfit and carrier fit, linked textures, and saved Blockbench edits.
- Use [minecraft-item-custody](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-item-custody/SKILL.md) for courier delivery, packages, and transfers that must preserve counts and stack components.
- Use [minecraft-mod-playtest](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-mod-playtest/SKILL.md) to verify gameplay and [minecraft-scenario-authoring](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-scenario-authoring/SKILL.md) for a repeatable GameTest or scripted client fixture. Use [minecraft-version-parity](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-version-parity/SKILL.md) to compare loader or version behavior.

### Editing outfits in Blockbench

Open and save the editable `.bbmodel` files directly in the Frenchies checkout. Minecraft loads separate Java model code and runtime textures, so apply the corresponding changes there and check the outfit in-game before committing. [Blockbench outfit workflow](art/blockbench/adventure-outfits/Start%20Here.md)

### Building and testing

Each target in `versions/` declares development pins separately from player requirements. Update `neo_version`, `fabric_loader_version` and `fabric_api_version` for normal development. The packaged requirements come from `neo_version_range` (inclusive lower bound), `fabric_loader_min_version` and `fabric_api_min_version`. Keep those stable when refreshing pins unless gameplay requires a newer dependency.

Run the target's build and GameTests again with `-PtestMinimumDependencies=true` to exercise the declared minimum. For example, use `./gradlew :1.21.1-neoforge:build :1.21.1-neoforge:runGameTestServer -PtestMinimumDependencies=true -PskipPlaytestSync`. Check the actual versions in the log, inspect the packaged manifest and record successful runs with their revision in Workbench. Test current compatible releases separately before changing pins. Update the player guide whenever requirements change.

`FrenchieEntity` connects Minecraft interactions, goal priorities and synchronized entity state. The packages beneath `common.entity.frenchie` group the code by feature.

| Package | What lives there |
| --- | --- |
| `play` | Toys, fetch, tree-stick retrieval, bubbles, tricks, and shared play rules |
| `assistance` | Livestock herding and digging assistance |
| `travel` | Boat boarding and dismounting, and following a trail to the owner's last death |
| `delivery` | Courier trips, parcel handoffs, the destination picker, and its packets |
| `recall` | Whistle commands, companion selection, the saved roster, and legacy indexing |
| `rest` | Bedside behavior, pet beds, furniture visits, and the Well Rested effect |
| `agility` | Directional agility equipment, baton courses, and safe obstacle traversal |
| `weather` | Snow and rain exposure, shaking, and snow play |
| `reaction` | Creeper warnings, danger responses, owner concern, and quiet companionship |
| `client` | The Frenchie model, animations, and render layers |
| `frontpack` | Equipment, crafting, attachments, and accessory integration. Its `client` package owns rendering, HUD, and client input. |

Run this checkout's Gradle wrapper with Java 25. Minecraft 1.21.1 uses a Java 21 toolchain. The Gradle projects use the form `:<minecraft-version>-<loader>` for 1.21.1, 26.1.2, 26.3, 26.4.1. For example, run `./gradlew :26.1.2-fabric:build :26.1.2-fabric:runGameTestServer` to build and test Fabric against the 26.1.2 dependencies, or `./gradlew :26.3-neoforge:runClient` for a NeoForge development client. Run all targets before a release. The spawn egg models and other runtime resources are checked in. Jars are under `versions/<minecraft-version>-<loader>/build/libs/`.

Run `./scripts/test_dev_world.ps1 -Target 1.21.1 -Loader neoforge -All` with PowerShell 7 for singleplayer checks, including sleep, front-pack persistence, status icons and delivery. Use `-Loader fabric` for Fabric. Supply `-SourceWorld <closed-save-directory>` to copy a matching save. The two-client scripts `./scripts/test_delivery_multiplayer.ps1` and `./scripts/test_playful_interactions.ps1` use NeoForge. All three runners default to 1.21.1 NeoForge and accept every supported game version. They keep disposable saves, logs and captures under `versions/<target>-<loader>/.tmp/`.

For companion reactions, run the NeoForge GameTests with `-PgameTestFilter=frenchies:companion_reaction_*`. The scripted client accepts `-Scenario weather` to capture the same dog as its snow coat builds, shakes off, and begins to build again.

Use `-PgameTestFilter=frenchies:adventure_*` for outfit and traversal GameTests. The scripted client accepts `-Scenario adventure` for outfits and cave light, `-Scenario adventureend` for the spacesuit and dragon flyover, and `-Scenario adventureflight` for a packed Frenchie on a Happy Ghast in 26.x.

Use `-Scenario rest` to see the standing idle and both sleep poses beside a bed, then check that the packed dog stays awake after dark and warns about a creeper. The shared GameTest `frenchies:frenchie_sleep_pose_save` covers saved poses and older worlds.

### Publishing

Set the registry project IDs in [`.github/mod-publishing.json`](.github/mod-publishing.json) after registering each project. Use separate Modrinth projects for testing and production. Add the release notes to [CHANGELOG.md](CHANGELOG.md) and follow the [shared publishing setup](https://github.com/jeremyepling/minecraft-workspace/blob/feature/mod-ci/ci/README.md).

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
