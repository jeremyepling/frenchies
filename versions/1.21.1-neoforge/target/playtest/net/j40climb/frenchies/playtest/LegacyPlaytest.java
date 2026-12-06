package net.j40climb.frenchies.playtest;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

final class LegacyPlaytest {
    private LegacyPlaytest() {}

    static Entity getEntity(ClientLevel level, UUID id) {
        for (Entity entity : level.entitiesForRendering()) {
            if (entity.getUUID().equals(id)) return entity;
        }
        return null;
    }

    static Entity getEntity(ClientLevel level, int id) {
        return level.getEntity(id);
    }
}
