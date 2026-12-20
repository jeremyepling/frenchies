package net.j40climb.frenchies.common.entity.frenchie;

/** Applies an outfit to the tracked client dog for a matched portrait. */
public final class AdventureOutfitPreview {
    private AdventureOutfitPreview() {}

    public static void apply(FrenchieEntity dog, AdventureOutfit outfit) {
        if (!dog.level().isClientSide()) throw new IllegalArgumentException("The portrait preview needs a client dog");
        dog.syncAdventure(outfit, false, false, false, false);
    }
}
