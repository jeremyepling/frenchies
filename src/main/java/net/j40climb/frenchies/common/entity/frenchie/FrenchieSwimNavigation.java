package net.j40climb.frenchies.common.entity.frenchie;

import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A ground path gets the dog off the bank, then underwater nodes steer it in three dimensions. */
public final class FrenchieSwimNavigation {
    private final FrenchieEntity dog;
    private @Nullable WaterBoundPathNavigation waterNavigation;
    private @Nullable Path path;
    private int repath;

    public FrenchieSwimNavigation(FrenchieEntity dog) {
        this.dog = dog;
    }

    public void reset() {
        path = null;
        repath = 0;
    }

    void hold() {
        reset();
        drift(Vec3.ZERO);
    }

    public void swimTo(BlockPos target) {
        if (repath-- <= 0) {
            repath = 15;
            if (waterNavigation == null) waterNavigation = new WaterBoundPathNavigation(dog, dog.level());
            path = waterNavigation.createPath(target, 0, 28);
            // The vanilla swim evaluator starts at the bounding-box corner, which may
            // still be inside the bank or just above the surface on the entry tick.
            if (path != null && !path.isDone() && !dog.level().getFluidState(path.getNextNodePos()).is(FluidTags.WATER)) {
                path.advance();
            }
        }
        if (path != null && !path.isDone()) {
            Vec3 next = path.getNextEntityPos(dog).add(0, 0.14, 0);
            if (dog.position().distanceToSqr(next) < 0.26) {
                path.advance();
                if (path.isDone()) {
                    drift(Vec3.ZERO);
                    return;
                }
                next = path.getNextEntityPos(dog).add(0, 0.14, 0);
            }
            if (dog.level().getFluidState(BlockPos.containing(next)).is(FluidTags.WATER)) {
                Vec3 direction = next.subtract(dog.position());
                drift(direction.normalize().scale(Math.min(0.27, direction.length() * 0.6)));
                return;
            }
            path = null;
        }
        drift(Vec3.ZERO);
    }

    private void drift(Vec3 wanted) {
        // Vanilla still applies collisions, fluid drag and currents.
        dog.setDeltaMovement(dog.getDeltaMovement().lerp(wanted.add(0, 0.003, 0), 0.72));
    }

    public @Nullable Path findShorePath(boolean allowShallows) {
        BlockPos feet = dog.blockPosition();
        var level = dog.level();
        var entrances = new HashSet<BlockPos>();
        for (BlockPos candidate : BlockPos.withinManhattan(feet, 6, 2, 6)) {
            if (candidate.distManhattan(feet) > 7 || !level.hasChunkAt(candidate)) continue;
            if (level.getFluidState(candidate).is(FluidTags.WATER)
                    && (allowShallows || level.getFluidState(candidate.below()).is(FluidTags.WATER))
                    && level.getBlockState(candidate.above()).isAir()) {
                entrances.add(candidate.immutable());
                if (entrances.size() >= 14) break;
            }
        }
        return entrances.isEmpty() ? null : dog.getNavigation().createPath(entrances, 0);
    }

}
