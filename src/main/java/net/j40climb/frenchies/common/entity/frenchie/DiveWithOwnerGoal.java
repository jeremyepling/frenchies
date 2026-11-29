package net.j40climb.frenchies.common.entity.frenchie;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

/** Vanilla water-only pathfinding, with three-dimensional steering on the selected nodes. */
final class DiveWithOwnerGoal extends Goal {
    private final FrenchieEntity dog;
    private final FrenchieSwimNavigation swim;
    private @Nullable Path shorePath;
    private long nextShoreSearch;
    private boolean holdingDepth;
    private boolean wasSwimming;

    DiveWithOwnerGoal(FrenchieEntity dog) {
        this.dog = dog;
        swim = new FrenchieSwimNavigation(dog);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!dog.wantsToDiveWithOwner()) return false;
        if (dog.isInWater()) return true;
        long now = dog.level().getGameTime();
        if (!dog.onGround() || now < nextShoreSearch) return false;
        nextShoreSearch = now + 35;
        shorePath = swim.findShorePath(false);
        return shorePath != null && shorePath.canReach();
    }

    @Override
    public boolean canContinueToUse() {
        return dog.wantsToDiveWithOwner() && (dog.isInWater() || !wasSwimming && !dog.getNavigation().isDone());
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() {
        wasSwimming = dog.isInWater();
        if (wasSwimming) {
            dog.getNavigation().stop();
            dog.setSpeed(0);
        } else {
            dog.getNavigation().moveTo(shorePath, 1.12);
        }
        holdingDepth = false;
        swim.reset();
    }

    @Override
    public void tick() {
        LivingEntity owner = dog.getOwner();
        if (owner == null) return;
        dog.getLookControl().setLookAt(owner, 15, 35);
        if (!dog.isInWater()) return;
        if (!wasSwimming) {
            // Fluid contact begins while the dog can still be standing on the dock.
            // Let the ground path carry its center into the water before switching navigation.
            if (!dog.level().getFluidState(dog.blockPosition()).is(FluidTags.WATER)
                    && !dog.getNavigation().isDone()) return;
            dog.getNavigation().stop();
            dog.setSpeed(0);
            wasSwimming = true;
        }
        double distance = dog.distanceToSqr(owner);
        holdingDepth = distance <= (holdingDepth ? 5.0 : 2.8);
        if (holdingDepth) {
            swim.hold();
            return;
        }
        BlockPos target = owner.blockPosition();
        if (!dog.level().getFluidState(target).is(FluidTags.WATER)) {
            target = BlockPos.containing(owner.getEyePosition());
        }
        swim.swimTo(target);
    }

    @Override
    public void stop() {
        swim.reset();
        shorePath = null;
        dog.getNavigation().stop();
    }
}
