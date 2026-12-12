package net.j40climb.frenchies.common.entity.frenchie;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class CompanionMessages {
    private CompanionMessages() {}

    public static void overlay(Player player, Component message) {
        //? if >=26.1 {
        player.sendOverlayMessage(message);
        //?} else {
        /*player.displayClientMessage(message, true);
        *///?}
    }
}
