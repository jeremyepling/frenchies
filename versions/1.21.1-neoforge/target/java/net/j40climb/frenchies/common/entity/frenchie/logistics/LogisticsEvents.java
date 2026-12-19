package net.j40climb.frenchies.common.entity.frenchie.logistics;

import net.j40climb.frenchies.Frenchies;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Frenchies.MOD_ID)
public final class LogisticsEvents {
    @SubscribeEvent
    public static void select(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer owner && LogisticsInteraction.wrench(event.getItemStack())
                && LogisticsInteraction.block(owner, event.getPos(), event.getFace())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }
    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LogisticsInteraction.forget(player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LogisticsInteraction.forget(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LogisticsInteraction.forget(player);
    }
}
