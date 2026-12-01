package net.j40climb.frenchies.common.entity.frenchie.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** No supported Create provider exists for these Fabric targets. */
public final class LogisticsPlatform {
    public static boolean available() { return false; }
    public static boolean destination(ServerLevel level, BlockPos pos, Direction side) { return false; }
    public static int insert(ServerLevel level, BlockPos pos, Direction side, ItemStack cargo) { return 0; }
}
