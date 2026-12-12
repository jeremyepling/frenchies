# Frenchies architecture

## Companion state

The Frenchie entity owns an individual companion’s live behavior. CompanionNbt is a persistence boundary. CompanionRoster and the recall code locate owned companions across world transitions. Preserve the animal’s identity and owner through equipment changes, travel and reconnects. Verify a saved dog is still the same companion rather than merely counting spawned entities.

CompanionInteraction, CompanionOrders and CompanionSettings translate player intent into behavior. Goals such as DeliveryGoal and LogisticsGoal act over multiple ticks. Revalidate a changing destination before delivery. Keep optional provider types behind integration code so ordinary behavior works when providers are absent.

## Item custody

Track the source, carried stack, destination, and any fallback drop. Only an accepted count leaves the sender. A failed handoff must preserve the unaccepted stack and its components. Exercise full containers, partial delivery and disconnects. The embedded toolkit supplies allocation algorithms. The game adapter remains responsible for ownership and persistence.
