package net.j40climb.frenchies.common.entity.frenchie.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
//? if neoforge && <26.1 {
/*import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.ItemHandlerHelper;
*///?}

public final class LogisticsPlatform {
    //? if neoforge && <26.1 {
    /*public static boolean available() {
        var mods = ModList.get();
        return mods != null && mods.isLoaded("create");
    }

    public static boolean destination(ServerLevel level, BlockPos pos, Direction side) {
        return available() && level.hasChunkAt(pos)
                && level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) != null;
    }

    public static int insert(ServerLevel level, BlockPos pos, Direction side, ItemStack cargo) {
        if (!available() || cargo.isEmpty() || !level.hasChunkAt(pos)) return 0;
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        var remainder = ItemHandlerHelper.insertItemStacked(handler, cargo.copy(), false);
        return cargo.getCount() - remainder.getCount();
    }
    *///?} else {
    public static boolean available() { return false; }
    public static boolean destination(ServerLevel level, BlockPos pos, Direction side) { return false; }
    public static int insert(ServerLevel level, BlockPos pos, Direction side, ItemStack cargo) { return 0; }
    //?}
}
