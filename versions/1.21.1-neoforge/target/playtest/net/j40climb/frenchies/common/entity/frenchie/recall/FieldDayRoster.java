package net.j40climb.frenchies.common.entity.frenchie.recall;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

// Read the same representation that would survive a server stop, without ticking or recalling a dog.
public final class FieldDayRoster {
    private FieldDayRoster() {}

    public static CompoundTag dogs(ServerLevel level) {
        return CompanionRoster.get(level).save(new CompoundTag(), level.registryAccess()).getCompound("dogs");
    }
}
