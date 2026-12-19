package net.j40climb.frenchies.test;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;

final class WaystonesLegacyGameTest {
    static void selection(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 3.5);
        try {
            var follower = CompanionTravelTests.dog(h, owner);
            var tracking = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
            tracking.tame(owner);
            owner.setLastDeathLocation(Optional.of(GlobalPos.of(h.getLevel().dimension(), owner.blockPosition().south(32))));
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RECOVERY_COMPASS));
            GameTestPlayers.interact(owner, tracking, InteractionHand.MAIN_HAND);
            h.assertTrue(tracking.isDeathTracking() && !tracking.isOrderedToSit(), "Expected an active death trail");
            var passenger = h.spawn(FrenchieRegistry.FRENCHIE.get(), 7, 1, 3);
            passenger.tame(owner);
            var cart = h.spawn(EntityType.MINECART, 7, 1, 3);
            h.assertTrue(passenger.startRiding(cart), "Expected a mounted Frenchie");
            var wolf = h.spawn(EntityType.WOLF, 4, 1, 5);
            wolf.tame(owner);

            // Exercise the installed listener through Balm after Waystones has selected its candidates.
            var context = WaystonesAPI.createUnboundTeleportContext(owner);
            context.getAdditionalEntities().addAll(List.of(follower, tracking, passenger, wolf));
            Balm.getEvents().fireEvent(new WaystoneTeleportEvent.Pre(context));
            h.assertTrue(context.getAdditionalEntities().equals(List.of(follower, wolf)),
                    "Only the idle follower and vanilla wolf should remain eligible");
            h.assertTrue(passenger.getVehicle() == cart && tracking.isDeathTracking(), "Warp selection changed a job or mount");
        } finally {
            CompanionTravelTests.disconnect(owner);
        }
        h.succeed();
    }
}
