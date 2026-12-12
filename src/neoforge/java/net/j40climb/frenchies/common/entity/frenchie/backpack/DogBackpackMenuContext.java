package net.j40climb.frenchies.common.entity.frenchie.backpack;

import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;

public interface DogBackpackMenuContext {
    String frenchies$handler();

    String frenchies$key();

    static boolean isValid(Player owner, String key) {
        return PlayerInventoryProvider.get().getPlayerInventoryHandler(DogBackpackIntegration.HANDLER)
                .filter(handler -> !handler.getStackInSlot(owner, key, 0).isEmpty()).isPresent();
    }
}
