package net.j40climb.frenchies.playtest;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class PlaytestLevel {
    private PlaytestLevel() {}

    static ServerLevel of(ServerPlayer player) {
        //? if >=26.1 {
        return player.level();
        //?} else {
        /*return player.serverLevel();
        *///?}
    }
}
