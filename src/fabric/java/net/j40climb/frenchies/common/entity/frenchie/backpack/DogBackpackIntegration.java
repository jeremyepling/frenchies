package net.j40climb.frenchies.common.entity.frenchie.backpack;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class DogBackpackIntegration {
    private DogBackpackIntegration() {}

    public static boolean enabled() {
        return false;
    }

    static boolean isBackpack(ItemStack stack) {
        return false;
    }

    static DogBackpack.Colors colors(ItemStack stack) {
        return DogBackpack.Colors.LEATHER;
    }

    static void open(ServerPlayer owner, FrenchieEntity dog) {}

    static void close(ServerPlayer owner, FrenchieEntity dog) {}
}
