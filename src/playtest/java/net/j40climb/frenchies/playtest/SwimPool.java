package net.j40climb.frenchies.playtest;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Shared pool geometry with no client dependencies on a dedicated server. */
final class SwimPool {
    static final BlockPos POOL = new BlockPos(5, 198, 5);

    static void deepPool(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(POOL.offset(-4, -1, -4), POOL.offset(4, 5, 4))) {
            boolean wall = pos.getY() == POOL.getY() - 1 || Math.abs(pos.getX() - POOL.getX()) == 4
                    || Math.abs(pos.getZ() - POOL.getZ()) == 4;
            level.setBlock(pos, wall ? Blocks.PRISMARINE.defaultBlockState() : Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
