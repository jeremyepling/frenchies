# Optional integrations

Verified provider versions, player controls and evidence for the optional integrations. Tests were run on 2026-12-01; the records below distinguish server gameplay, real client captures and remaining limitations.

## Provider matrix

All providers are optional and are not bundled. The Frenchies 26.1 artifact also supports Minecraft 26.1.2; use that hotfix for the NeoForge provider combination below.

| Integration | Minecraft 26.1 line | Minecraft 26.3 | Loader |
| --- | --- | --- | --- |
| Create | Create: Adapted 6.0.11-adapted-1.31 on 26.1.2 | Create: Adapted 6.0.11-adapted-1.31 | NeoForge |
| Waystones | 26.1.2.18; Balm 26.1.2.15; Shogi 26.1.2.12 | 26.3.0.3 for all three | Fabric / NeoForge |
| Farmer's Delight | Refabricated 26.1-3.6.30 | Refabricated 26.3-3.6.30 | Fabric |
| Farmer's Delight | Neoforged MC26.1.2-FD1.3.4-3 | Neoforged MC26.3-FD1.3.4-3 | NeoForge |
| Sophisticated Backpacks | 3.26.23.2262; Core 1.5.44.2510 on 26.1.2 | 3.26.23.2266; Core 1.5.44.2512 | NeoForge |

Create: Adapted and Farmer's Delight Neoforged are independent ports, not the original projects' official releases. No Create or Sophisticated Backpacks provider is pinned for these Fabric versions. The four-provider combination is therefore a NeoForge configuration. The complete Frenchies namespace passed with all four providers on both 26.1.2 and 26.3 (125 tests each), including the recipe compatibility pack described below.

## Waystones

Native Waystones `transportPets` is `disabled` by default. `same_dimension` allows nearby following pets within the dimension, and `enabled` also permits cross-dimensional travel. Leashed entities follow the independent `transportLeashed` setting. Frenchies does not change these settings, costs or cancellation rules.

Native following-pet travel worked. Stock Waystones also selected working Frenchies and nearby Frenchies riding a separate vehicle. A small Before-event filter excludes those dogs from the additional passengers. Sitting dogs and another owner's dogs are already excluded by Waystones.

Eight headless phases passed on Fabric and NeoForge for 26.1.2 and 26.3: defaults, enabled travel, same-dimension restriction, cross-dimensional travel, allowed and denied leashed travel, cancellation, and working/passenger exclusion. Tests use Waystones' server selection handler and compare a vanilla wolf, UUIDs and ownership. This is server gameplay evidence; the client selection UI was not exercised. Evidence is retained under `workspace/evidence/frenchies/waystones-compat/` in the development workspace.

## Sophisticated Backpacks

Use a real backpack on your own tamed dog to equip it. Crouch with empty hands to open its native inventory and settings. Crouch with shears to remove it into a free inventory slot. Normal empty-hand use remains sit/follow. A worn Frenchie Front Pack takes precedence over opening the dog's backpack: remove your Front Pack to access the inventory.

The actual item retains its tier, dyes, name, storage UUID, contents and upgrades. Inventory access is restricted to the nearby owner, including custom provider menu packets. Creative equip also transfers the original item. A full inventory prevents removal. Dog death follows the equipment drop path and drops the original backpack once.

Pickup, magnet, feeding, restock and deposit upgrades are preserved but do not run automatically while a dog wears the pack. Their configured filters remain intact. Native inventory, settings and upgrade screens remain available; player-context automation resumes when a player takes the backpack back. Logistics currently carries one separate stack and does not use backpack storage.

Three provider GameTests passed on NeoForge 26.1.2 and 26.3, covering populated-item custody, access controls, native menus, settings/back navigation, range invalidation, serialization, Front Pack carrying and single death drops. Scripted clients on both versions opened the real GUI and settings and captured colored gold, iron and diamond backpacks. The combined server suite preserves the original backpack through wheel/logistics activity changes and same- and cross-dimensional Waystones travel. A real two-process workshop save-and-reopen also retained the original dog, populated backpack storage UUID, dyes, upgrade and held logistics cargo; unblocking the depot delivered that cargo exactly once. Native 26.3 client captures also verified the populated diamond pack while [sitting](images/frenchie-backpack-sitting.png), [side-sleeping](images/frenchie-backpack-sleeping.png) and [swimming](images/frenchie-backpack-swimming.png).

![A Frenchie wearing its dyed gold Sophisticated Backpack](images/frenchie-sophisticated-backpack.png)

![The dog's native Sophisticated Backpacks inventory](images/frenchie-backpack-inventory.png)

Provider menu context and payload guards use narrow mixins because some native menu buttons bypass vanilla `stillValid` checks. External classes are called only after provider availability/version checks. Local evidence: `workspace/evidence/frenchies/sophisticated-backpacks/`.

## Repeatable development profiles

Normal builds and launches include none of these providers. Add `-PwithCreate=true`, `-PwithWaystones=true`, `-PfarmersDelight=true` or `-PwithSophisticatedBackpacks` to opt in individually. For example, the NeoForge combined profile is:

```powershell
.\gradlew.bat -PwithCreate=true -PwithWaystones=true -PfarmersDelight=true -PwithSophisticatedBackpacks :26.3-neoforge:runClient
```

For `:26.1-neoforge` provider tests add `-Pneo_version=26.1.2.129`. For Waystones on `:26.1-fabric`, add `-PfabricMinecraftVersion=26.1.2 -PfabricApiVersion=0.155.3+26.1.2`. These keep the 26.1 source target while launching the hotfix required by the providers. The original Waystones checks also ran the packaged 26.1 Frenchies jar on a separate 26.1.2 dedicated Fabric server.

Create: Adapted's client requires the official Create 1.21.1 6.0.10 asset jar in the private game directory's `create_original` folder, not `mods`. The scripted workshop and wheel scenarios accept `-CreateAssetsJar <path>` and copy it there. Dedicated-server tests need no asset jar. Provider art is not included in Frenchies.

When Create: Adapted 6.0.11-adapted-1.31 and Farmer's Delight Neoforged 1.3.4-3 are installed together on Minecraft 26.1.2 or 26.3, Frenchies enables a built-in datapack that corrects the two providers' shared recipes. Minecraft 26.1.2 skips eleven malformed recipes and Minecraft 26.3 stops during datapack loading. The fixed recipes retain their original IDs, ingredients, results, chances and processing times. The pack also restores the declared milk requirement for mixing pie crust.

Use `scripts/test_dev_world.ps1 -Target 26.3 -Scenario workshop`, `kitchen` or `exercisewheel` with a closed `-SourceWorld` to create disposable demo worlds. The script enables the providers each scenario needs. The wheel and workshop run twice to check actual saves and reopens, including populated backpack and undelivered cargo persistence. Keep the workspace's normal Build, Headless and ScriptedClient launch locks around these commands.

## Create workshop jobs

See [logistics controls and limitations](create-logistics.md). The baseline and verification results below separate native behavior from Frenchies fixes.

The exercise wheel is crafted from four planks, two logs, a brass ingot and a Create shaft. Bring your selected Frenchie within five blocks and use its whistle on the wheel, or lead your dog over and use the wheel with an empty hand. Use the wheel again or recall the dog to release it. It keeps its normal entity identity and backpack.

Default output is 8 RPM with 64 SU total capacity. The dog takes an eight-second break after each minute of running. An empty wheel and a resting dog provide no power. Create's wrench rotates the block; Engineer's Goggles show the native kinetic information and the dog's activity. In `config/frenchies.properties`, `exerciseWheelRpm` accepts 1–256 and `exerciseWheelCapacity` accepts 1–65536. Values are read at startup; existing files can add these keys explicitly. Capacity is total SU, not capacity per RPM.

### Native conductor behavior

Lead a Frenchie into Create's seat behind the train controls and give it a normal repeating schedule. Create handles seat eligibility, schedule ownership, autonomous driving, retrieval and disassembly. No parallel train system was added. Three native GameTests passed on NeoForge 26.3 and 26.1.2, comparing Frenchies with a vanilla wolf over two Far/Home round trips, checking the original dog and exactly one recovered schedule. An explicit whistle recall also passed. A real 26.3 dedicated-server save-close-reopen preserved the original train and one dog with its original UUID and owner; the native schedule resumed.

Create Adapted 1.31 left its native hat-placement loader unregistered, and the stock cap floated above the Frenchie's head. An exact-version client hook loads Frenchies' own `train_hat_info` through that native loader; its `root/body/head` placement fits the existing cap. The hook leaves the port's imported vanilla placements alone. The native conductor hat temporarily takes precedence over Frenchies headwear. Real 26.3 captures verified the fit, vanilla-wolf control, and mining helmet before/during/after the schedule. No new hat texture or model was needed.

![Frenchie wearing Create's native cap at the train controls](images/frenchie-create-conductor.png)

### Wheel verification

Native server tests passed on NeoForge 26.1.2 and 26.3 for real shaft output, 64 SU network capacity, two independent wheels, owner checks, one-minute running/eight-second breaks, occupied block break, whistle recall and Front Pack release. The scripted workshop showed the running dog, moving wheel and Create goggles output. A second game process reopened the same save with the same dog UUID and wheel link, resumed 8 RPM, and released the dog with zero shaft power.

![Frenchie running in the wooden exercise wheel](images/frenchie-exercise-wheel.png)

[Short sampled wheel loop](media/frenchie-exercise-wheel.gif). The loop uses actual framebuffer captures; it is not a real-time RPM measurement. Native shaft/network assertions establish the output separately.

## Farmer's Delight treats

The three treats register only when `farmersdelight` is installed. They are rewards for your own tamed Frenchie and work at full health. Right-click with a treat in either hand. Feeding leaves sit orders and activities intact, plays an eating sound, and shows hearts and the existing celebration reaction. Treats do not breed dogs or attract them like vanilla wolf food.

| Treat | Preparation | Result |
| --- | --- | --- |
| Homemade Dog Biscuit | Wheat, egg, carrot in a crafting grid | Four biscuits |
| Chicken Training Treat | Cooked chicken cuts and carrot in a crafting grid | Four treats |
| Hearty Dog Stew | Cooked beef, carrot and potato in a heated Cooking Pot; serve into a bowl | One stew |

Survival feeding consumes one treat. Stew returns one bowl to the used hand when empty, otherwise to the player's inventory or at their feet when full. Creative feeding neither consumes the treat nor generates bowls. The items can restore 2, 4 and 8 health respectively if another mod has lowered the dog's health, but normal tamed Frenchies need no healing. There is no hunger or energy system.

The currently pinned cooking provider is Farmer's Delight Refabricated `26.1-3.6.30` / `26.3-3.6.30` on Fabric. Enable it for development with `-PfarmersDelight=true`. The dependency is runtime-only and opt-in; it is not bundled or required by Frenchies. Source inspected: `CookingPotRecipe.Serializer` and `CookingPotBlockEntity` at upstream revision `da6aa107959cce9c107c12ce7cb9078cb6a651cd`. The recipe uses the native cooking serializer and explicit bowl container, so serving consumes the bowl in the provider's normal way.

Sources: [Refabricated source](https://github.com/MehVahdJukaar/FarmersDelightRefabricated), [26.1 artifact](https://modrinth.com/mod/farmers-delight-refabricated/version/3s3vr72P), [26.3 artifact](https://modrinth.com/mod/farmers-delight-refabricated/version/dRScyUeE).

NeoForge development uses the independent [Farmer's Delight Neoforged](https://github.com/jexxme/FarmersDelight-Neoforged) continuation, FD 1.3.4 (3): [26.1.2 file 9526832](https://www.curseforge.com/minecraft/mc-mods/farmers-delight-neoforged/files/9526832) and [26.3 file 9526885](https://www.curseforge.com/minecraft/mc-mods/farmers-delight-neoforged/files/9526885). The same `-PfarmersDelight=true` flag selects this provider on NeoForge. Use `-Pneo_version=26.1.2.129` for the hotfix runtime. Its cooking recipe codec was inspected at revision `56f9b84c0d808e1e0698ac617997ceceb1d1dbcc`; all three native cooking and feeding GameTests passed on NeoForge 26.1.2 and 26.3.

## Verification record

On 2026-12-01 all three `dog_treat_*` server GameTests passed on Fabric 26.1 and 26.3 with Refabricated 3.6.30. Tests exercise native Cooking Pot ticks, cold versus heated cooking, ingredient counts, both menu and bowl serving, crafting yields, owner versus visitor feeding, both hands, sitting, Creative consumption, full-inventory bowl recovery, and no breeding. They invoke server interaction entry points, not client input.

The same three tests passed with Neoforged 1.3.4-3 on NeoForge 26.1.2 and 26.3. Provider logs are in `workspace/evidence/frenchies/farmers-delight/`.

The `dog_treat_registration` control also passed on Fabric and NeoForge 26.3 without the provider: no treat registry entries or recipes are present. All four Frenchies targets built and ran their unit checks. The NeoForge 26.3 scripted kitchen also passed: the native Cooking Pot produced stew, all three finished item textures rendered, and real client use fed the seated dog and returned its bowl.

Durable local evidence: `C:/code/minecraft/workspace/evidence/frenchies/fd-treats/`. The first provider run exposed an invalid crafting category; the corrected recipes use the existing `misc` category and passed the repeat run.

![Three treats in the native Cooking Pot screen](images/frenchie-treats-cooking-pot.png)

![Feeding stew in the kitchen returns a bowl and shows hearts](images/frenchie-treat-feeding.png)

## Final regression matrix

| Configuration | Result |
| --- | --- |
| Frenchies only, Fabric 26.1 / 26.3 | 109 / 109 GameTests passed on each target |
| Frenchies only, NeoForge 26.1 / 26.3 | 108 / 108 GameTests passed on each target |
| All four providers, NeoForge 26.1.2 / 26.3 | 125 / 125 Frenchies GameTests passed on each target |
| Four distribution builds | All four `build` tasks and unit checks passed |

The combined suites include native two-station train routes, real shaft/network output, physical chute/depot/belt transfers, two dogs, an actually unloaded destination chunk, reserved item ownership, blocked approaches, lead/whistle/compass interruption, loaded backpack identity across activity changes and Waystones travel, native cooking and bowl conservation, and all twelve repaired provider recipes. Use `-PgameTestFilter=frenchies:*` when running the full suite with providers: an unfiltered launch also discovers their own tests.

Local aggregate logs and package-build evidence are retained under `workspace/evidence/frenchies/optional-provider-matrix/`. An initial Fabric snow-play timeout and a furniture-basket timeout passed isolated/scoped full reruns; no production changes were made to those behaviors.

## Known limits

Automatic backpack upgrades remain disabled while worn by a dog; settings and installed upgrades are preserved. Backpack storage is not extra logistics capacity in this version. Logistics collects loose items, not items directly from a moving belt, and its initial radius/distance are five/24 blocks. There is no item filter UI.

Waystones verification exercised its real server travel handler and settings, not its client destination-selection screen. The unfiltered all-mod run also found six failing Farmer's Delight-owned tomato-support tests; those results are archived separately and are not included in the Frenchies pass counts. They have not been corrected here. Create/FD recipe compatibility and conductor-loader repairs are intentionally limited to the pinned provider versions, so future provider releases need a new compatibility pass.

The final Fabric Farmer's Delight provider reruns passed all three recipe/feeding cases on both 26.1 and 26.3, including the actual Food & Drinks tab registration and crouched feeding in either hand with a Front Pack. Local report: `fd-treats/final-real-fabric-provider-both-versions-226cd73f5a46e86c.log`.
