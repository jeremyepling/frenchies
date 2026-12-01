# Optional integrations

Work in progress. Published dependency metadata is not a gameplay compatibility claim. See the verification record below before using these builds.

## Farmer's Delight treats

The three treats register only when `farmersdelight` is installed. They are rewards for your own tamed Frenchie and work at full health. Right-click with a treat in either hand. Feeding leaves sit orders and activities intact, plays an eating sound, and shows hearts and the existing celebration reaction. Treats do not breed dogs or attract them like glow berries.

| Treat | Preparation | Result |
| --- | --- | --- |
| Homemade Dog Biscuit | Wheat, egg, carrot in a crafting grid | Four biscuits |
| Chicken Training Treat | Cooked chicken cuts and carrot in a crafting grid | Four treats |
| Hearty Dog Stew | Cooked beef, carrot and potato in a heated Cooking Pot; serve into a bowl | One stew |

Survival feeding consumes one treat. Stew returns one bowl to the used hand when empty, otherwise to the player's inventory or at their feet when full. Creative feeding neither consumes the treat nor generates bowls. The items can restore 2, 4 and 8 health respectively if another mod has lowered the dog's health, but normal tamed Frenchies need no healing. There is no hunger or energy system.

The currently pinned cooking provider is Farmer's Delight Refabricated `26.1-3.6.30` / `26.3-3.6.30` on Fabric. Enable it for development with `-PfarmersDelight=true`. The dependency is runtime-only and opt-in; it is not bundled or required by Frenchies. Source inspected: `CookingPotRecipe.Serializer` and `CookingPotBlockEntity` at upstream revision `da6aa107959cce9c107c12ce7cb9078cb6a651cd`. The recipe uses the native cooking serializer and explicit bowl container, so serving consumes the bowl in the provider's normal way.

Sources: [Refabricated source](https://github.com/MehVahdJukaar/FarmersDelightRefabricated), [26.1 artifact](https://modrinth.com/mod/farmers-delight-refabricated/version/3s3vr72P), [26.3 artifact](https://modrinth.com/mod/farmers-delight-refabricated/version/dRScyUeE).

NeoForge development uses the independent [Farmer's Delight Neoforged](https://github.com/jexxme/FarmersDelight-Neoforged) continuation, FD 1.3.4 (3): [26.1.2 file 9526832](https://www.curseforge.com/minecraft/mc-mods/farmers-delight-neoforged/files/9526832) and [26.3 file 9526885](https://www.curseforge.com/minecraft/mc-mods/farmers-delight-neoforged/files/9526885). The same `-PfarmersDelight=true` flag selects this provider on NeoForge. Use `-Pneo_version=26.1.2.129` for the hotfix runtime. Its cooking recipe codec was inspected at revision `56f9b84c0d808e1e0698ac617997ceceb1d1dbcc`; actual provider gameplay checks remain pending.

## Verification record

On 2026-12-01 all three `dog_treat_*` server GameTests passed on Fabric 26.1 and 26.3 with Refabricated 3.6.30. Tests exercise native Cooking Pot ticks, cold versus heated cooking, ingredient counts, both menu and bowl serving, crafting yields, owner versus visitor feeding, both hands, sitting, Creative consumption, full-inventory bowl recovery, and no breeding. They invoke server interaction entry points, not client input.

The `dog_treat_registration` control also passed on Fabric and NeoForge 26.3 without the provider: no treat registry entries or recipes are present. All four Frenchies targets built and ran their unit checks. Client rendering and kitchen screenshots remain pending.

Durable local evidence: `C:/code/minecraft/workspace/evidence/frenchies/fd-treats/`. The first provider run exposed an invalid crafting category; the corrected recipes use the existing `misc` category and passed the repeat run.
