# Frenchies for modpack authors

Frenchies can be included in modpacks under the [MIT license](../LICENSE.txt). Install the **same Frenchies jar** on the dedicated server and every client. Choose the file for the pack's exact game version and loader. There is no separate server edition. Fabric also requires Fabric API on both sides. No companion mod or separate toolkit download is required.

## Pick the file

| Minecraft | Java | Fabric Loader minimum | Fabric API minimum | NeoForge minimum |
|---|---|---|---|---|
| 1.21.1 | 21 | 0.19.5 | 0.116.12+1.21.1 | 21.1.234 |
| 26.1.2 | 25 | 0.20.1 | 0.155.3+26.1.2 | 26.1.2.130 |
| 26.3 | 25 | 0.19.5 | 0.165.2+26.3 | 26.3.0.101 |
| 26.4.1 | 25 | 0.20.1 | 0.170.0+26.4.1 | 26.4.1.3-beta |

Keep the loader on the matching Minecraft line. These are lower bounds. Verify any newer combination with your pack, especially the NeoForge beta. For example, a 1.21.1 NeoForge server and its clients all take `frenchies-1.21.1-neoforge-<version>.jar`.

- **Standalone** · Adoption, owner controls, toys, the chest-slot Front Pack and deliveries work without optional providers.
- **Sophisticated Backpacks** · Install matching Backpacks and Core releases on NeoForge 1.21.1, 26.1.2 or 26.3. Leave dog backpacks out of 26.4.1 quests. On 1.21.1, Craftoria's 3.26.3.2158 and 1.5.1.2341 pair was tested alongside the newer 3.26.23.2263 and 1.5.42.2496 pair. Equip the dog, crouch and right-click it nearby with an empty main hand, then choose **Open Backpack**. Set down a carried dog first. Automatic upgrades pause on the dog.
- **Create** · The wheel, logistics and conductor integration uses official Create on 1.21.1 NeoForge. Train operation needs its own gameplay check.
- **Front Pack slots** · The regular pack fits the Cape slot with Trinkets on 1.21.1 Fabric. On NeoForge, use Curios on any supported version or Baubles 2 on 1.21.1 and 26.1.2.
- **Treats and travel** · Use Farmer's Delight treats only on 1.21.1 NeoForge. Waystones travel has provider builds for both loaders on all four Minecraft versions. Check the [integration guide](optional-integrations.md) and [per-target pins](../gradle/providers.json) before putting one in a quest.

## Fit the dog into progression

Try a starter quest with a dog bed, one whistle and a game of fetch. Place white and red wool side by side above two planks. Place the **freshly crafted** bed on dry open ground to adopt a dog. The player receives a whistle if they don't already carry one. Moving the bed should leave them with one dog.

**Recipe authors** · Preserve the [dog bed result](../src/main/resources/data/frenchies/recipe/dog_bed.json), including `minecraft:custom_data` with `FrenchiesAdoption: true` and the stack limit of one. An ordinary `frenchies:dog_bed` without the adoption data is furniture. Test the actual recipe result after changing scripts. On 1.21.1 a string above leather crafts a bundle. Check that recipe against your progression.

A second route to adoption is a doghouse in a newly generated plains, taiga, savanna, snowy or desert village. A doghouse needs room. Offer a bone to the resident. For balance testing, a shared night of sleep gives two minutes of **Well Rested** with 10% faster block breaking. Check interactions with mining boosts and early-game gates.

## Configure the server

Start once, stop cleanly, edit `config/frenchies.properties` on the server and restart. Options default to true. Ship the intended values in the server configuration. These are examples for packs with their own village structures or livestock behavior.

```properties
villageDoghouses=false
automaticHerding=false
```

The village setting affects future generation. It leaves existing villages alone. Other switches include `agilityEquipment`, `stickRetrieval`, `weatherReactions` and `toyBasketInteractions`. See the [full settings table and controls](player-guide.md). The journal theme is personal and lives in `config/frenchies-journal.txt`.

## Test a pack update

1. Back up the save. Start the pack's own server distribution unchanged and join with its matching client. Include shipped scripts, data packs, default configs and overrides. Record exact pack, Java, loader and API versions.
2. Add the same Frenchies build to both sides. Repeat the join on a private copy. Confirm adoption, Sit, whistle recall and the owner menu. Reopen the save and check the original dog, bed and whistle.
3. Use two ordinary players. Send a uniquely named bundle with seven marked items to a private mailbox. Check the recipient can retrieve it once, a guest cannot open or break it in the claim, and no copy remains on the sender or dog. Check a full inventory, disconnect and restart separately.
4. If supporting dog backpacks, try a dyed, named pack with eleven marked items. Test the native inventory, settings, distance limit, restart and removal. Verify a single original pack with the same contents. For optional mod removals, test on a backup first.
5. Review [server measurements](server-performance.md) and repeat the workload on your hardware before setting player or dog limits. The [automated startup checks](testing.md) cover a minimal server. Pack progression, multiplayer permissions and mod interactions require the separate checks above.

## Pack observations

These are historical checks on specific builds, including development builds through 0.0.36. The connected delivery trials used a protected client and a simulated mailbox owner. A local join means a client opened a copy of the saved world in singleplayer. Recheck each new pack version with the intended release jar.

| Pack build | What we verified | Limits and adjustments |
|---|---|---|
| All the Mods 10 8.8 | Dedicated join, FTB claims, private mail and exact pickup | Backpack restart tested separately |
| Craftoria 1.37.0 | Dedicated join, FTB claims, private mail and exact pickup | Separate server test with the pack's original backpack versions retained the dog, pack and all eleven items |
| Better MC BMC5 v54 | Dedicated join, OPAC claims, adoption and delivery | Private server copy had ten exclusions. Verify the author's server distribution |
| CozyTown 1.0.2 | Dedicated join, adoption, orders, pack restart and removal | Server copy omitted Sodium |
| ATM10 Aeronautics 0.8.0 | Dedicated join, same dog and order after restart | Server copy omitted Sodium and Dark Mode Everywhere. Keep KubeJS overrides on the client |
| Better MC BMC3 v45 | Startup blocked | Stock Loader 0.19.2 and API 0.116.11 fall below the minimums. Raising them in a test copy exposed further third-party startup errors |
| Dreamcraft 1.7.2 | Local join and named dog retained on server restart | Quest compatibility untested |
| ATM11 1.0.0 | Local join and named dog retained on server restart | No pack-specific claims or backpack UI test |
| New Game 8.1.0 | Local join and adoption on an adjusted server | Server failed with and without Frenchies. Test copy omitted Particle Effects 1.0.2 and used a matching Windows native. The client kept Particle Effects |
| FTB Evolution 2 1.13.1 | Local join and named dog retained after restart | Server assembled from the manifest needed Euphoria Patcher omitted. Check the official server files first |
| Best Vanilla World 2 1.2.0 beta | Local join and named dog retained after restart | Core only. Its backpack providers were below the 26.3 integration requirements |

**Nether deliveries** · One 1.21.1 Fabric provider run missed a courier arrival. The local replay passed. A more specific test forced a landing across a chunk boundary and checked the dog and parcel through return. It [passed on all eight hosted targets](https://github.com/jeremyepling/frenchies/actions/runs/50683855353), including the job with a separate toy basket failure. The original cause remains unconfirmed. Verify your dimension and claim rules before using this as a required quest.

## If a server fails

Compare the same installation without Frenchies on a fresh copy. A missing client class on a dedicated server is a reason to check the server distribution and the named mod. Keep client visuals installed where the pack expects them. A registry mismatch can also mean a missing KubeJS script. Avoid stripping mods from a live world to diagnose a startup problem.

[Report a reproducible issue](https://github.com/jeremyepling/frenchies/issues) with the pack file link, Minecraft, Java, loader, API, Frenchies and provider versions, whether the stock pack worked, minimal steps and the first relevant exception. Redact tokens, addresses and player details. Include the destination dimension and what each player and the dog held before and after a delivery.
