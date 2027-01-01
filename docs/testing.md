# Verifying Frenchies

## Packaged dedicated servers

The Build workflow reads the targets from `.github/mod-ci.json` and development pins from each target's properties. It starts each packaged jar on loopback twice. The first process summons a tagged dog, reads its UUID and flushes the save. The second must find exactly one matching dog with that UUID. Both verify game and loader versions, Fabric API where applicable, and clean shutdown. The workflow uploads a JSON receipt per successful target. See [pack testing](modpack-integration.md) and the [separate performance runner](../scripts/benchmark/README.md).

For a local repeat, use Python 3.11+, the target's Java on PATH and the exact jar from the clean Full build. The runner uses a disposable directory and the existing test server EULA setting. Supply `--runtime` to reuse an initialized matching runtime with its libraries and launcher. Otherwise the script fetches the official loader and Fabric API when required. It never copies saves or unrelated mods.

```powershell
python -B scripts/test_packaged_server.py --matrix
$revision = git rev-parse HEAD
$target = '1.21.1-neoforge'
$version = (ConvertFrom-StringData (Get-Content gradle.properties -Raw)).mod_version
$jar = Get-Item "versions/$target/build/libs/frenchies-$target-$version.jar" -ErrorAction Stop
$out = "$env:TEMP/frenchies-$revision/$target/server.json"
& 'C:/code/minecraft/workspace/Invoke-MinecraftCheck.ps1' -Checkout $PWD -Kind Headless -Run {
    python -B scripts/test_packaged_server.py $jar.FullName --target $target --revision $revision --report $out
    if ($LASTEXITCODE) { throw 'Server check failed' }
}
```

Use a new report directory for each replay. From the installed workspace, import the exact revision's reports with `python -B tools/workbench.py server-record frenchies @receipts`, where `$receipts` is an array of JSON paths. Follow the [release evidence workflow](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-readiness.md#packaged-server-restart). Preserve the failed log if a later run succeeds.

For a Nether regression, filter to `frenchies:frenchie_delivery_cross_dimension`. The recipient stands on a chunk boundary. The test prepares terrain around both sides and leaves the actual trip and handoff to the game. It checks the marked parcel, off-hand interaction, original dog and return. A forced active destination does not exercise an unloaded recipient.

## Gameplay checks

Start with 1.21.1 NeoForge. Run Gradle on JDK 25 with the Java 21 game toolchain. In the Minecraft workspace, run `./Invoke-MinecraftParity.ps1 -Checkout <feature-checkout>` to test, assemble and compile scripted fixtures on every supported version and loader. Use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

The singleplayer runner accepts `-Target` and `-Loader` for both loaders. Use `-Target 1.21.1 -Loader neoforge` for integration. The multiplayer runners use NeoForge server and input events. Provider cases need the corresponding provider.

Use the delivery and frontpack cases in `scripts/test_dev_world.ps1` against a closed save. Check full capacity, owner identity and post-reload item counts. For the cross-mod test use FloraFauna’s companions scenario with all four mods. Keep optional provider tests separate from vanilla equipment checks.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

### Replaying weather and travel failures

Keep the first failed `gametest.xml` and `latest.log` together before a replay. Run a single case from the checkout in a guarded Headless session. For example, use `./gradlew.bat :1.21.1-neoforge:runGameTestServer -PskipPlaytestSync '-PgameTestFilter=frenchies:frenchie_home_recall'`. Use the same target and provider flags as the original run. Require a fresh, passing XML entry for the selected case.

| Case | Required observation | Negative control |
| --- | --- | --- |
| `frenchies:adventure_snow` | One snowy dog reaches five layers while the sheltered dog stays dry. Both finish under cover. | A roof above both dogs prevents the initial exposure check from passing. |
| `frenchies:companion_reaction_quiet` | The dog voluntarily sits under the only roof, rests, then leaves the pose when the owner moves. | Removing the roof fails the sky check before the dog stands up. |
| `frenchies:frenchie_home_recall` | The parked dog unloads. A stranger gets zero recalls. Two owner calls produce one reload at the bed and one empty dog beside the owner. | Accepting the stranger's request fails immediately, even if the bed is still unloaded. |
| `frenchies:companion_waystones` | Add `-PgameTestWaystones=true -PproviderSuite=true`. Both destinations must tick before the first warp. Check all nine phases, including cancellation and passenger retention. | Moving a seated dog fails the source and transfer-count checks. |

For a suite-order replay, use `python -B scripts/provider_matrix.py run 1.21.1-neoforge --evidence <new-absolute-directory>` in the same guard. The runner checks both provider modes. The weather cases report sky access, precipitation and positions. The travel cases report destination readiness and the last observed recall or warp state. Never fetch the bed chunk during the refusal check.

### Two-client evidence

Run the NeoForge pair under the installed workspace guard with Python 3.11+ available. From the Frenchies checkout, use

```powershell
& 'C:/code/minecraft/workspace/Invoke-MinecraftCheck.ps1' -Kind ScriptedClient -Checkout $PWD -Run {
    ./scripts/test_delivery_multiplayer.ps1 -Scenario swim -Target 26.3 -Offline
}
```

Each attempt starts with an `INCOMPLETE` receipt under `workspace/evidence/frenchies/multiplayer/<runId>/manifest.json`, outside the disposable checkout. Keep this ID when reporting a failure. The runner finalizes the receipt on exit, including after preparation errors, startup errors and timeouts. The manifest records the scenario, target, start revision, dirty state and digest of local changes, last stage, phase results, missing evidence and hidden-window guard messages for each client. Each retry gets a new directory.

An explicit failed phase or swim observer failure gives `FAIL`. A missing phase, guard, required marker, log or clean runner completion gives `INCOMPLETE` unless a failure was observed. Only `PASS` counts as a completed run. Swim requires the owner's surface and dive observations and the visitor's first, blend and resurfaced observations. Other scenarios use their own phase results without swim requirements.

The archive keeps small marker files and filtered diagnostic logs. The manifest gives SHA-256 hashes of the original streams and the saved diagnostics. Full console output, launch arguments, screenshots, saves and player configuration stay in the disposable run. Inspect raw logs there before cleanup if the filtered diagnostics are insufficient.

Run `python -B scripts/test_multiplayer_evidence.py` to verify the archive without launching Minecraft. The tests move each synthetic run away before checking the saved evidence.

## Lifecycle regression runs

Run the following commands in a guarded Headless checkout on JDK 25. The standard GameTests include a short seeded sequence and the interruption matrix. Use a longer sequence when touching orders, equipment or recovery.

```powershell
python -B scripts/provider_matrix.py lifecycle 26.3-fabric --seed 20261219 --steps 2000
python -B scripts/provider_matrix.py lifecycle 1.21.1-neoforge --providers
```

Pass any of the target IDs from `.github/mod-ci.json`. The runner requires a fresh XML report with every selected case. The official Create wheel case requires `--providers` and 1.21.1 NeoForge. Other targets use their own provider pins.

The matrix checks fetch interrupted by a whistle and Sit, a sleeping dog's response to bubbles and an injured owner, a courier trapped in lava, a seated swimmer in danger, an agility course interrupted by travel, and a second danger event during the animation cooldown. The Create case follows a wheel runner through a whistle call and a frontpack trip.

To reproduce a failure, keep the target, provider flags, seed and step count. Save the server log with the action history. The seed controls the requested sequence. Minecraft timing and pathfinding can vary between launches. The normal Gradle GameTest runner also accepts `FRENCHIES_LIFECYCLE_SEED` and `FRENCHIES_LIFECYCLE_STEPS` in its environment.

### Field Day endurance

From the same Headless launcher on Windows, run `./scripts/test_create_restart.ps1 -EnduranceTicks 3000`. The script locates the installed Minecraft workspace in the checkout’s parent directories. It copies the 1.21.1 NeoForge Field Day archive, uses its pinned providers and runs the checkout's Frenchies code. The baseline stays closed and unchanged.

Add `-ExerciseCatchUp` for a controlled restart regression. The second owner steps outside follow range for one roster scan and returns to the original position. Every absent tick must show the original follower and owner in a single saved `CATCHING_UP` record. The same dog must reappear within seven blocks of its owner within 200 ticks with no saved copy before the paused route resumes. Look for `Field Day exercised catch-up reunion` in the second log. Keep runs marked by the `exercise-catch-up` file separate from normal timing comparisons.

Two embedded Survival players own four dogs. One dog stays seated and one follows its moving owner. The other two haul named copper from the shared stockpile to separate barrels while wearing filled Sophisticated Backpacks. The test places reserved drops directly at the stockpile. It checks unauthorized wrench interactions, the contents of both packs, pending cargo on both routes and each owner's delivery total. The dedicated server stops with one route paused and one active, then reopens the same save. Only the owner may restart the paused route.

The tick count applies to **each** phase. Allow extra time for startup, the in-flight save and final delivery. Check both `phase-*.result` files in the printed run directory. The CSVs sample loaded entities, chunks, tickets and server tick times every 100 ticks. Compare trends after startup and inspect the final quiet interval for retained resources. Timing depends on machine load, so the test reports these measurements without a hardware-specific pass threshold.

## Optional providers

Use Python 3.11 or newer. The regular build still runs without optional integrations. The Optional integrations workflow reads all targets from `.github/mod-ci.json` and runs the providers pinned in [the matrix](../gradle/providers.json). From a guarded headless checkout, run `python -B scripts/provider_matrix.py run 1.21.1-neoforge` or pass several target IDs. A successful Gradle launch needs a fresh XML report with each expected Frenchies test present and passing. Scope the run to the Frenchies namespace because some provider jars include unrelated development tests.

- Run `./scripts/test_create_restart.ps1` for the dedicated-server cargo restart. The same dog must hold five named items after two fit in the chest, wait for an explicit resume, and finish with 69 in storage.
- From the installed Minecraft workspace, run `python -B tools/workbench.py marketing record frenchies couriermedia` to film the dispatch and collection of a filled bundle on 26.3 Fabric. The scene uses a fresh standalone Field Day copy and checks the same dog and parcel at the bed. Workbench joins the two shots and returns a render command. Use `delivery` for the separate two-phase persistence check.
- Run `./scripts/test_dev_world.ps1 -Scenario outfitfit -Target 26.3 -Loader fabric` through the workspace scripted-client launcher with a closed baseline for the selected target. All supported targets use the same case without optional providers. It verifies the renderer receives the seated Winter and Aviator outfits, the standing Engineer and Miner outfits, and the Courier's filled bundle. Inspect the five `outfit-fit-*` screenshots for visible fur across the entire seated chest with the scarf following the outer edges and a close headwear fit around the ears and muzzle.
- Run `./scripts/test_dev_world.ps1 -Scenario outfitreview -Target 26.3 -Loader fabric` for matched front, angled, profile and both rear-quarter portraits. The test stages outfit inputs on a standing fawn dog with and without saddlebags. High front-quarter shots show each hat and helmet, both goggles and the Astronaut suit with and without saddlebags. Check for a continuous top around the ears, including the clear scuba pane. It includes a scuba head turn, compares a filled courier bundle and a free mouth on map routes, and checks the Captain in a floating boat with the outfit override cleared. Use the adventure and delivery scenarios to check gameplay triggers.
- Run `./scripts/test_dev_world.ps1 -Scenario scarfreview -Target 26.3 -Loader fabric` through the workspace scripted-client launcher with a closed matching baseline. It checks the standing outfit and head angles, then saves 120 `scarf-review-*` portraits with matched front, side, top, bottom and low-front cameras. Fawn and brindle each wear Winter, Aviator and Winter paired with Explorer, Pirate, Engineer and Courier headwear. Compare head-up and head-down pairs for continuous fur across the front torso and a scarf edge that stays clear of the head.
- Run `./scripts/test_dev_world.ps1 -Scenario adventureswim -Target 26.3 -Loader fabric` through the workspace scripted-client launcher. Use a closed matching Field Day baseline. The Frenchie paddles beside a dry owner in the captain cap and vest, follows the owner underwater in scuba gear, and resurfaces. The test samples the front-paw paddle, diagonal four-paw kick and pitch interpolation in both directions, then saves three swim profiles.
- Run `./scripts/test_delivery_multiplayer.ps1 -Scenario swim -Target 26.3` through the same protected launcher for two NeoForge clients on a disposable loopback server. The owner sees the captain dive before the visitor enters tracking range. On the first client tick of the newly tracked dog, the visitor checks scuba gear, full dive and level head and body at partial ticks 0, 0.5 and 1. The owner steps onto the dock and the visitor checks interpolated pitch and the return to nose-up paddling in a vest. Inspect `Visitor/first`, `Visitor/resurfaced` and `phase-1.result` in the printed run directory. These checks sample the renderer and model directly.
- Run `./scripts/test_dev_world.ps1 -Scenario backpack -Target 1.21.1 -Loader neoforge` with the official Create Field Day archive to check the wheel gait and verify that Explorer and Pirate both hold a rolled map, a real mouth item takes priority, and a change to Captain headwear preserves the roll.
- Run `./scripts/test_dev_world.ps1 -Scenario frontpack -Target 1.21.1 -Loader fabric -AccessoryProvider trinkets -SourceWorld <closed-save>` for the legacy cape slot. Use `curios` or `baubles` on matching targets. A requested provider must write its completion marker. The runner can also read IDs from jars supplied with `-AccessoryJar`.

Run `python -B -m unittest discover -s scripts` and `python -B -m unittest discover -s scripts/field_day` to check target selection, report validation and generated stations without launching Minecraft.

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Use the workspace playtest build to advance the patch locally and verify the installed jar. Keep CI in the background. An explicit version increase in the same push takes precedence.
