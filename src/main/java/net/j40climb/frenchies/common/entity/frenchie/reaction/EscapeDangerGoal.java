package net.j40climb.frenchies.common.entity.frenchie.reaction;

import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;

import java.util.EnumSet;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;

/** First look for a walkable exit. A companion that cannot reach one returns through the roster. */
final class EscapeDangerGoal extends Goal {
    private final FrenchieEntity dog;
    private int hazardTicks;
    private int submergedTicks;
    private int repath;

    EscapeDangerGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    void checkFooting(ServerLevel level) {
        if (dog.getY() < level.getMinY() - 2) {
            CompanionRoster.emergency(dog);
            return;
        }
        submergedTicks = dog.isEyeInFluid(FluidTags.WATER) && !dog.isPassenger() && !dog.inScubaContext()
                ? submergedTicks + 1 : 0;
        if (!dog.isInLava() && !dog.isInPowderSnow && !dog.isInWall() && submergedTicks < 60
                && !touchingDanger()) {
            hazardTicks = 0;
            return;
        }
        if (++hazardTicks == 1) {
            if (!dog.isStayingAtPetBed()) dog.standUp();
            dog.reactToDanger(DangerReaction.STARTLE);
        }
        if (hazardTicks >= 40) CompanionRoster.emergency(dog);
    }

    private boolean touchingDanger() {
        // Include the supporting block (magma, campfires) and a cactus touching the dog's flank.
        //? if >=26.1 {
        for (var pos : BlockPos.betweenClosed(dog.getBoundingBox().inflate(0.03))) {
        //?} else {
        /*var bounds = dog.getBoundingBox().inflate(0.03);
        for (var pos : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) {
        *///?}
            var state = dog.level().getBlockState(pos);
            // Frenchies walk on powder snow. Only the surface below their paws is safe.
            if (pos.getY() < dog.getBlockY() && state.is(Blocks.POWDER_SNOW)) continue;
            if (dog.getType().isBlockDangerous(state)) return true;
        }
        return false;
    }

    @Override
    public boolean canUse() {
        return hazardTicks > 0;
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (repath-- > 0) return;
        repath = 9;
        var level = (ServerLevel) dog.level();
        var exits = new HashSet<BlockPos>();
        for (BlockPos pos : BlockPos.withinManhattan(dog.blockPosition(), 3, 2, 3)) {
            if (CompanionTravel.safeAt(level, pos) != null) exits.add(pos.immutable());
            if (exits.size() >= 12) break;
        }
        if (!exits.isEmpty()) dog.getNavigation().moveTo(dog.getNavigation().createPath(exits, 0), 1.35);
    }

    @Override
    public void stop() {
        dog.getNavigation().stop();
    }
}
