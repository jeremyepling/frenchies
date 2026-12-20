# Optional integrations

The [provider matrix](../gradle/providers.json) defines the supported test runtimes, Gradle flags, required cases and scripted scenarios. A compile-only fallback supplies API types without enabling a runtime. Field Day checks the selected providers against the same data before building stations. Keep manually supplied profiles aligned with these pins.

Only **official Create on 1.21.1 NeoForge** enables the exercise wheel, wrench logistics and train conductor tests. Other targets retain normal companion behavior and item recovery. Sophisticated Backpacks has a pinned NeoForge runtime for 1.21.1, 26.1.2 and 26.3. The wearable Front Pack is independent and works in the chest slot without another mod. Its optional accessory slots share a carry, priority and release test. Use Trinkets Updated 4.0.1 on 26.1.2 when testing with Balm and Waystones. The previous alpha lacks the equipped-item API Balm calls.

## Earlier compatibility evidence

Verified provider versions, player controls and evidence for the optional integrations. The original 26.1.2 and 26.3 checks date from 2026-12-01.

## Provider matrix

All providers are optional and are not bundled.

| Integration | Minecraft 26.1.2 | Minecraft 26.3 | Loader |
| --- | --- | --- | --- |
| Waystones | 26.1.2.18; Balm 26.1.2.15; Shogi 26.1.2.12 | 26.3.0.3 for all three | Fabric / NeoForge |
| Farmer's Delight | Refabricated 26.1-3.6.30 | Refabricated 26.3-3.6.30 | Fabric |
| Farmer's Delight | Neoforged MC26.1.2-FD1.3.4-3 | Neoforged MC26.3-FD1.3.4-3 | NeoForge |
| Sophisticated Backpacks | 3.26.23.2262; Core 1.5.44.2510 on 26.1.2 | 3.26.23.2266; Core 1.5.44.2512 | NeoForge |

On 1.21.1, Waystones 21.1.47 with Balm 21.0.67 supports both loaders. The NeoForge development profile uses Sophisticated Backpacks 3.26.23.2263 with Core 1.5.42.2496. The dog backpack integration also supports Craftoria 1.37.0's pins, Sophisticated Backpacks 3.26.3.2158 and Core 1.5.1.2341. Use the corresponding Minecraft build of each mod.

On 26.4.1, the Waystones development runtime uses Waystones 26.4.0.1, Balm 26.4.0.3 and Shogi 26.4.0.2 on both loaders. Use `-PwithCurios=true` on NeoForge for the regular front pack in the Body slot with Curios 18.0.0-beta.2. The dog-worn Sophisticated Backpack requires a separate provider, which has no matching release for these targets.

## Official Create

On 1.21.1 NeoForge, official Create 6.0.10 enables the exercise wheel, wrench routes and train conductor. See the [yard walkthrough](manual-playtest.md#create-yard-quick-start). Run the provider tests with `./gradlew :1.21.1-neoforge:runGameTestServer -PwithCreate=true '-PgameTestFilter=frenchies:create_*'`.

The 26.x builds have no Create dependency. Back up older saves before removing mods. Use Clear Route on a dog with retained cargo and keep an empty inventory slot for the recovered stack.

## Waystones

Native Waystones `transportPets` is `disabled` by default. `same_dimension` allows nearby following pets within the dimension, and `enabled` also permits cross-dimensional travel. Leashed entities follow the independent `transportLeashed` setting. Frenchies does not change these settings, costs or cancellation rules.

Native following-pet travel worked. Stock Waystones also selected working Frenchies and nearby Frenchies riding a separate vehicle. A small Before-event filter excludes those dogs from the additional passengers. Sitting dogs and another owner's dogs are already excluded by Waystones.

Eight headless phases passed on Fabric and NeoForge for 26.1.2 and 26.3: defaults, enabled travel, same-dimension restriction, cross-dimensional travel, allowed and denied leashed travel, cancellation, and working/passenger exclusion. Tests use Waystones' server selection handler and compare a vanilla wolf, UUIDs and ownership. This is server gameplay evidence; the client selection UI was not exercised. Evidence is retained under `workspace/evidence/frenchies/waystones-compat/` in the development workspace.

## Sophisticated Backpacks

Use a real backpack on your own tamed dog to equip it. Crouch and right-click with your main hand empty to open the owner menu. Open Backpack opens its native inventory and settings. Remove Backpack returns it to a free inventory slot with its contents. You can choose either while wearing a Frenchie Front Pack.

Two side pouches use the main and accent dyes. The actual item retains its tier, dyes, name, storage UUID, contents and upgrades. Inventory access is restricted to the nearby owner, including custom provider menu packets. Creative equip also transfers the original item. A full inventory prevents removal. Emergency rescue keeps the original populated backpack on the same dog.

Pickup, magnet, feeding, restock and deposit upgrades are preserved but do not run automatically while a dog wears the pack. Their configured filters remain intact. Native inventory, settings and upgrade screens remain available; player-context automation resumes when a player takes the backpack back.

Three provider GameTests passed on NeoForge 26.1.2 and 26.3, covering populated-item custody, access controls, native menus, settings/back navigation, range invalidation, serialization, Front Pack carrying and the earlier death-drop behavior, which rescue now replaces. Scripted clients on both versions opened the real GUI and settings and captured colored gold, iron and diamond backpacks. Native 26.3 client captures also verified the populated diamond pack while [sitting](images/frenchie-backpack-sitting.png), [side-sleeping](images/frenchie-backpack-sleeping.png) and [swimming](images/frenchie-backpack-swimming.png).

![A Frenchie wearing its dyed gold Sophisticated Backpack](images/frenchie-sophisticated-backpack.png)

![The dog's native Sophisticated Backpacks inventory](images/frenchie-backpack-inventory.png)

Provider menu context and payload guards use narrow mixins because some native menu buttons bypass vanilla `stillValid` checks. External classes are called only after provider availability/version checks. Local evidence: `workspace/evidence/frenchies/sophisticated-backpacks/`.

## Repeatable development profiles

Normal builds and launches include none of these providers. Add `-PwithWaystones=true`, `-PfarmersDelight=true` or `-PwithSophisticatedBackpacks` to opt in individually. For example, the NeoForge combined profile is:

```powershell
.\gradlew.bat -PwithWaystones=true -PfarmersDelight=true -PwithSophisticatedBackpacks :26.3-neoforge:runClient
```

Use `:26.1.2-neoforge` or `:26.1.2-fabric` for provider checks on Minecraft 26.1.2. The original Waystones checks also ran the former cross-patch jar on a dedicated 26.1.2 Fabric server.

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

NeoForge development uses the independent [Farmer's Delight Neoforged](https://github.com/jexxme/FarmersDelight-Neoforged) continuation, FD 1.3.4 (3): [26.1.2 file 9526832](https://www.curseforge.com/minecraft/mc-mods/farmers-delight-neoforged/files/9526832) and [26.3 file 9526885](https://www.curseforge.com/minecraft/mc-mods/farmers-delight-neoforged/files/9526885). The same `-PfarmersDelight=true` flag selects this provider on NeoForge. Its cooking recipe codec was inspected at revision `56f9b84c0d808e1e0698ac617997ceceb1d1dbcc`; all three native cooking and feeding GameTests passed on NeoForge 26.1.2 and 26.3.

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
| Four distribution builds | All four `build` tasks and unit checks passed |

Local aggregate logs and package-build evidence are retained under `workspace/evidence/frenchies/optional-provider-matrix/`. An initial Fabric snow-play timeout and a furniture-basket timeout passed isolated/scoped full reruns; no production changes were made to those behaviors.

## Known limits

Automatic backpack upgrades remain disabled while worn by a dog. Settings and installed upgrades are preserved.

Waystones verification exercised its real server travel handler and settings. The client destination-selection screen was outside that check.

The final Fabric Farmer's Delight provider reruns passed all three recipe/feeding cases on both 26.1 and 26.3, including the actual Food & Drinks tab registration and crouched feeding in either hand with a Front Pack. Local report: `fd-treats/final-real-fabric-provider-both-versions-226cd73f5a46e86c.log`.
