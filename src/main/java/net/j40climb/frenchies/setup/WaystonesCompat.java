package net.j40climb.frenchies.setup;

import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;

public final class WaystonesCompat {
    private WaystonesCompat() {}

    public static void register() {
        //? if >=26.1 {
        WaystoneTeleportEvent.Before.EVENT.register(WaystonesCompat::keepBusyFrenchiesInPlace);
    }

    private static void keepBusyFrenchiesInPlace(WaystoneTeleportEvent.Before event) {
        //?} else {
        /*net.blay09.mods.balm.api.Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystonesCompat::keepBusyFrenchiesInPlace);
    }

    private static void keepBusyFrenchiesInPlace(WaystoneTeleportEvent.Pre event) {
        *///?}
        if (event.isCanceled()) return;
        event.getContext().getAdditionalEntities().removeIf(entity ->
                entity instanceof FrenchieEntity dog && !CompanionOrders.of(dog).canWarp());
    }
}
