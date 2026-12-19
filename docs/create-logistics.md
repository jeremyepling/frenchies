# Workshop logistics

Targets the unofficial Create: Adapted provider on NeoForge. No Create dependency is bundled or required for normal Frenchies gameplay.

Bring an idle, unmounted dog to your workshop. Crouch and use Create's wrench on your own dog, then use it on the pickup area and on the destination inventory's insertion face. Use the wrench on the dog again to confirm. Configuration expires after one minute and only intercepts block clicks while this explicit configuration session is active.

The dog collects dropped stacks within five blocks of the pickup point and walks them to storage, at most 24 blocks away. It carries one stack visibly in its mouth. Standard NeoForge item-transfer capabilities supply inventory insertion, including Create depots and belts with suitable insertion faces. It never picks directly from moving belts, throws cargo at storage, loads chunks, or teleports items. A full or missing destination leaves the cargo with the dog and causes a short retry delay.

Use the wrench normally to inspect the route. Crouch with it to pause or resume. The inspection message includes a clickable **Clear assignment and return cargo** action; make a free inventory slot before clearing a loaded dog. A cleared dog removes its goggles; a paused dog keeps its assignment and cargo. The whistle recalls and pauses a working dog. Packing also pauses work. A valid map or compass order pauses logistics. A missing scent or invalid destination leaves work running. Choose **Clear route** in the journal to remove the route and recover cargo. **Cancel job** ends a separate activity without removing a paused route. Resume near the pickup area after returning.

The miniature brass goggles reuse Frenchies' original outfit atlas and the head animation anchor. Edit `art/blockbench/adventure-outfits/Engineer.bbmodel` alongside `AdventureOutfitModels.java`. No external textures or models are copied. Backpacks remain separate equipment; extra backpack cargo capacity is not enabled in this first implementation.

Development: `-PwithCreate=true :26.3-neoforge:runClient`; use `-PwithCreate=true :26.1.2-neoforge:runClient` for Minecraft 26.1.2. Provider IDs are pinned to Create: Adapted 1.31 on both lines. A client additionally needs the official Create 1.21.1 6.0.10 asset jar in its private game directory's `create_original` folder, never in `mods`.

## Verification

On NeoForge 26.3 with Create Adapted 1.31, three initial server GameTests passed for owner configuration and rejection, two-dog chest delivery, actual chute output to a native depot, and cargo recovery across pause/reload/removal/full storage. A navigation endpoint defect found in the chest case was corrected before the pass. The real client workshop also passed: a chute released the marked stack, the dog visibly carried it with goggles and a real Sophisticated Backpack, and the depot received the exact original count. The expanded seven-case suite passed on both NeoForge 26.1.2 and 26.3: native powered belt insertion, an actually unloaded destination that remains unloaded, reserved drops, routing around an obstacle, leashing and offhand compass interruption, and activity conflicts with real backpacks. A two-process workshop save-and-reopen preserved the same active dog, populated backpack and original undelivered stack, then delivered it exactly once after the depot was unblocked.

![A workshop dog carrying copper with goggles and its backpack](images/frenchie-create-logistics.png)

[Short sampled gameplay loop](media/frenchie-create-logistics.gif). This is a sequence of actual framebuffer captures, not a synthesized animation.
