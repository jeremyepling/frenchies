# Frenchies architecture

## Companion state

The Frenchie entity owns an individual companion’s live behavior. CompanionNbt is a persistence boundary. CompanionRoster and the recall code locate owned companions across world transitions. Preserve the animal’s identity and owner through equipment changes, travel and reconnects. Verify a saved dog is still the same companion rather than merely counting spawned entities.

CompanionInteraction, CompanionOrders and CompanionSettings translate player intent into behavior. DeliveryGoal acts over multiple ticks. LegacyCargo retains older stacks for recovery without restarting work. Revalidate a changing destination before delivery. Keep optional provider types behind integration code so ordinary behavior works when providers are absent.

### Activity priority

Keep survival and escape goals first. An accepted owner order supersedes conflicting distractions. Committed jobs take precedence over directed play, environmental assistance and spontaneous behavior, in that order. A dog can still have a saved route while doing something else. Paused cargo belongs to that route until delivery or an explicit clear.

Use `CompanionOrders.of(dog)` to decide what may start. Validate the destination and owner before calling `beginOwnerOrder()` for a movement order. A rejected command must leave the previous activity intact. Check continuation separately when the running goal itself owns the job. For example, agility blocks temptation both at startup and while food is already attracting the dog. Keep destination checks and item custody in the responsible goal.

## Item custody

Track the source, carried stack, destination, and any fallback drop. Only an accepted count leaves the sender. A failed handoff must preserve the unaccepted stack and its components. Exercise full containers, partial delivery and disconnects. The embedded toolkit supplies allocation algorithms. The game adapter remains responsible for ownership and persistence.
