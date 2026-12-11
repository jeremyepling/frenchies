package net.j40climb.frenchies.common.entity.frenchie.backpack;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

final class DogBackpackIntegration {
    static boolean enabled() {
        return false;
    }

    static boolean isBackpack(ItemStack stack) {
        return false;
    }

    static ItemDisplayContext displayContext() {
        return ItemDisplayContext.NONE;
    }

    static void open(ServerPlayer owner, FrenchieEntity dog) {}

    static void close(ServerPlayer owner, FrenchieEntity dog) {}
}
