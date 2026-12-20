# Optional integrations

The [provider matrix](../gradle/providers.json) defines the supported test runtimes, Gradle flags, required cases and scripted scenarios. A compile-only fallback supplies API types without enabling a runtime. Field Day checks the selected providers against the same data before building stations. Keep manually supplied profiles aligned with these pins.

Only **official Create on 1.21.1 NeoForge** enables the exercise wheel, wrench logistics and train conductor tests. Other targets retain normal companion behavior and item recovery. Sophisticated Backpacks has a pinned NeoForge runtime for 1.21.1, 26.1.2 and 26.3. The wearable Front Pack is independent and works in the chest slot without another mod. Its optional accessory slots share a carry, priority and release test.

## Earlier compatibility evidence

Verified provider versions, player controls and evidence for the optional integrations. The original 26.1.2 and 26.3 checks date from 2026-12-01.

## Provider matrix

All providers are optional and are not bundled.

| Integration | Minecraft 26.1.2 | Minecraft 26.3 | Loader |
| --- | --- | --- | --- |
| Waystones | 26.1.2.18; Balm 26.1.2.15; Shogi 26.1.2.12 | 26.3.0.3 for all three | Fabric / NeoForge |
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

Normal builds and launches include none of these providers. Add `-PwithWaystones=true` or `-PwithSophisticatedBackpacks` to opt in individually. For example, the NeoForge combined profile is:

```powershell
.\gradlew.bat -PwithWaystones=true -PwithSophisticatedBackpacks :26.3-neoforge:runClient
```

Use `:26.1.2-neoforge` or `:26.1.2-fabric` for provider checks on Minecraft 26.1.2. The original Waystones checks also ran the former cross-patch jar on a dedicated 26.1.2 Fabric server.

## Farmer's Delight treats

The three treats register with Farmer’s Delight on 1.21.1 NeoForge. They are rewards for your own tamed Frenchie and work at full health. Right-click with a treat in either hand. Feeding leaves sit orders and activities intact, plays an eating sound, and shows hearts and the existing celebration reaction.

| Treat | Preparation | Result |
| --- | --- | --- |
| Homemade Dog Biscuit | Wheat, egg, carrot in a crafting grid | Four biscuits |
| Chicken Training Treat | Cooked chicken cuts and carrot in a crafting grid | Four treats |
| Hearty Dog Stew | Cooked beef, carrot and potato in a heated Cooking Pot; serve into a bowl | One stew |

Survival feeding consumes one treat. Stew returns one bowl to the used hand when empty, otherwise to the player's inventory or at their feet when full. Creative feeding neither consumes the treat nor generates bowls. The items can restore 2, 4 and 8 health respectively if another mod has lowered the dog's health, but normal tamed Frenchies need no healing. There is no hunger or energy system.

Official Farmer’s Delight is available on 1.21.1 NeoForge. Run the provider-enabled and provider-free GameTests with `python -B scripts/provider_matrix.py run 1.21.1-neoforge --evidence <new-absolute-directory>`. The provider cases verify the real Cooking Pot, crafting and feeding interactions. Development runs can add `-PfarmersDelight=true` on that target.

## Runtime coverage

| Integration | Targets |
| --- | --- |
| Waystones | All eight game and loader combinations |
| Official Create | 1.21.1 NeoForge |
| Official Sophisticated Backpacks | 1.21.1, 26.1.2 and 26.3 NeoForge |
| Official Farmer’s Delight | 1.21.1 NeoForge |
| Curios | All four NeoForge targets |
| Official Trinkets | 1.21.1 Fabric |
| Baubles 2 | 1.21.1 and 26.1.2 NeoForge |

The checked-in runner captures a fresh GameTest report and server log for both provider modes. The native mining lamp has a separate protected client check, `python -B scripts/provider_matrix.py lights <game-loader> --evidence <new-absolute-directory>`. It verifies the effect on a cave wall, a turn without brightness changes, the disabled setting, and the return to the original brightness when the dog leaves. Add `--renderer sodium` to run the same test with the pinned official Sodium release and record its loaded version.

On 1.21.1 NeoForge, the renderer test uses official Sodium 0.8.13. Its bundled libraries support the development loader 21.1.243. Sodium 0.8.14 and 0.8.15 bundle modules that require NeoForge 21.1.262 or newer.

## Known limits

Frenchies works on its own. Install a compatible official provider and restart the game to enable its controls and recipes. On a server, restart with the compatible mod set on both sides. Keep your existing Frenchies build and save.

Automatic backpack upgrades remain disabled while worn by a dog. Settings and installed upgrades are preserved.

Waystones verification exercised its real server travel handler and settings. The client destination-selection screen was outside that check.
