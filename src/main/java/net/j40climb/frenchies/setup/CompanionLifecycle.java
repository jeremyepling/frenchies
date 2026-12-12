package net.j40climb.frenchies.setup;

import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackWarning;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

final class CompanionLifecycle {
    private CompanionLifecycle() {}

    static void tickPlayer(ServerPlayer player) {
        FrontpackEvents.releaseWhenUnequipped(player);
        FrontpackWarning.onTick(player);
    }

    static void tickServer(MinecraftServer server) {
        // Resolve arriving couriers before automatic recall considers their last known location.
        CourierTrips.tick(server);
        CompanionRoster.tick(server);
    }
}
