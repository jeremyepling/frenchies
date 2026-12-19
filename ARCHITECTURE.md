# Frenchies architecture

## Companion state

The Frenchie entity owns an individual companion’s live behavior. CompanionNbt is a persistence boundary. CompanionRoster and the recall code locate owned companions across world transitions. Preserve the animal’s identity and owner through equipment changes, travel and reconnects. Verify a saved dog is still the same companion rather than merely counting spawned entities.

CompanionInteraction, CompanionOrders and CompanionSettings translate player intent into behavior. DeliveryGoal acts over multiple ticks. SavedStack preserves undecodable item data for deliveries, routes and dog backpacks. During emergency rescue these stacks stay on the saved dog. StackRecovery handles older owner-scoped recovery queues. Only the owner can reclaim a decodable stack into a free slot with `/frenchie recover`. Retire the courier locator even when the parcel could not load. Revalidate a changing destination before delivery. Keep optional provider types behind integration code so ordinary behavior works when providers are absent.

### Activity priority

Keep survival and escape goals first. An accepted owner order supersedes conflicting distractions. Committed jobs take precedence over directed play, environmental assistance and spontaneous behavior, in that order. An accepted agility course takes priority over reacting to distant thunder. A new restraint or movement order ends a pending whistle approach before its fallback teleport. A dog can still have a saved route while doing something else. Paused cargo belongs to that route until delivery or an explicit clear.

Use `CompanionOrders.of(dog)` to decide what may start. Validate the destination and owner before calling `beginOwnerOrder()` for a movement order. A rejected command must leave the previous activity intact. Check continuation separately when the running goal itself owns the job. For example, agility blocks temptation both at startup and while food is already attracting the dog. Keep destination checks and item custody in the responsible goal.

Pass an explicit `CompanionOrders.Interruption` when stopping work. A survival interruption lets the dog resume a valid route after escaping. Accepted movement orders, packing, restraint and dimension changes pause logistics. A wheel releases its runner when interrupted. Keep the wheel speed and backpack appearance in the shared render state so the pose and outfit layers make the same decision on both rendering APIs.

## Adoption and rescue

Only a freshly crafted dog bed carries an invitation. The placed block and its loot are ordinary furniture. The player who places the bed adopts its dog automatically. Finish adoption after item use succeeds so a canceled placement leaves no dog and Survival can use the freed slot for the whistle. A village dog still releases its village home.

Sit and bed Stay survive the owner's respawn. The roster retains the original `bed_stay` save field for both orders. Powder snow is safe beneath a Frenchie’s paws, but being buried still triggers escape.

CompanionRoster stores one authoritative entity save during an emergency. RESCUING uses the assigned bed as the destination and can complete while the owner is offline. Recheck the bed and safe landing after loading the relevant chunks. On success, start a bed stay. When the bed is gone or unsafe, clear that assignment and use RETURNING to wait for a safe owner landing. Keep the save until the original UUID enters the world. A normal unload, packed dog or courier in transit never warrants creating a replacement.

## Item custody

A wrench link and the matching owner-menu action carry a token for the live logistics assignment. Replacing, clearing or reloading a route invalidates earlier actions, even when both endpoints and the dog are unchanged. An unsuccessful inventory transfer leaves the token valid for retry. Leaving the dimension or respawning ends unfinished wrench setup.

Mailbox labels follow the owner's profile on login. Revalidate the displayed address before accepting a parcel. After dispatch, use the owner UUID, mailbox UUID and location for delivery so a profile rename cannot redirect a parcel.

Track the source, carried stack, destination, and any fallback drop. Only an accepted count leaves the sender. A failed handoff must preserve the unaccepted stack and its components. Exercise full containers, partial delivery and disconnects. The embedded toolkit supplies allocation algorithms. The game adapter remains responsible for ownership and persistence.
