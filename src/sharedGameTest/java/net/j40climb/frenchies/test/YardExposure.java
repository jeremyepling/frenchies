package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.weather.WeatherPlayGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

final class YardExposure {
    private YardExposure() {}

    static void clearPlatforms(GameTestHelper h, BlockPos... spots) {
        // The runner can reuse a yard below the raised stone landing pads from delivery tests.
        // Remove only those overhead blocks in the columns needed by this isolated environment.
        var level = h.getLevel();
        for (var relative : spots) {
            var pos = h.absolutePos(relative);
            int top = height(level, pos);
            for (var above = pos.above(); above.getY() < top; above = above.above()) {
                if (level.getBlockState(above).is(Blocks.STONE)) level.removeBlock(above, false);
            }
        }
    }

    static String describe(ServerLevel level, BlockPos pos) {
        return pos + " sky=" + level.canSeeSky(pos) + " height=" + height(level, pos)
                + " biome=" + level.getBiome(pos).unwrapKey() + " rain=" + level.getRainLevel(1F)
                + " precipitation=" + WeatherPlayGoal.precipitationAt(level, pos);
    }

    private static int height(ServerLevel level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }
}
