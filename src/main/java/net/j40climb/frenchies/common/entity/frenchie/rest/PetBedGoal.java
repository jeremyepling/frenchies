package net.j40climb.frenchies.common.entity.frenchie.rest;

import java.util.EnumSet;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Local rest uses the normal sleep pose and leaves long-distance courier home trips alone. */
public final class PetBedGoal extends Goal {
    public static final int LOCAL_RANGE = 12;
    private final FrenchieEntity dog;
    private BlockPos bed;
    private Path path;
    private long nextAttempt;
    private long nextNap;
    private long walkDeadline;
    private long restDeadline;
    private boolean resting;
    private boolean nightRest;

    public PetBedGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    public @Nullable BlockPos localBed() {
        var home = dog.petBed();
        if (home == null || home.dimension() != dog.level().dimension()
                || !home.pos().closerToCenterThan(dog.position(), LOCAL_RANGE)
                || !dog.level().hasChunkAt(home.pos())) return null;
        return dog.level().getBlockState(home.pos()).is(FrenchieRegistry.DOG_BED.get()) ? home.pos() : null;
    }

    private boolean available(BlockPos at) {
        if (!dog.canRespondToOwner() || dog.agility().isActive() || dog.isOnFire()
                || dog.reactions().keepsAwake()) return false;
        if (dog.isStayingAtPetBed() || !dog.isTame()) return true;
        var owner = dog.getOwner();
        return owner != null && !owner.isSprinting()
                && at.closerToCenterThan(owner.position(), LOCAL_RANGE);
    }

    @Override
    public boolean canUse() {
        long now = dog.level().getGameTime();
        if (now < nextAttempt) return false;
        bed = localBed();
        if (bed == null || !available(bed)) return false;
        nightRest = dog.isPlayerSleepTime();
        if (!nightRest && now < nextNap) return false;
        nextAttempt = now + 60;
        path = null;
        if (atBed()) return true;
        path = reachable(dog.getNavigation().createPath(bed, 0));
        if (path == null) {
            path = reachable(dog.getNavigation().createPath(Direction.Plane.HORIZONTAL.stream()
                    .map(bed::relative)
                    .filter(pos -> dog.level().hasChunkAt(pos) && dog.level().getBlockState(pos).isAir()), 0));
        }
        return path != null || canRestNearby();
    }

    private static @Nullable Path reachable(@Nullable Path candidate) {
        return candidate != null && candidate.canReach() ? candidate : null;
    }

    private boolean atBed() {
        return dog.onGround() && Math.abs(dog.getY() - bed.getY()) < 0.7
                && Vec3.atBottomCenterOf(bed).distanceToSqr(dog.position()) <= 1.65 * 1.65;
    }

    private boolean canRestNearby() {
        return dog.onGround() && bed.closerToCenterThan(dog.position(), 4)
                && !dog.getType().isBlockDangerous(dog.level().getBlockState(dog.blockPosition()));
    }

    @Override
    public void start() {
        walkDeadline = dog.level().getGameTime() + 120;
        if (path != null && dog.getNavigation().moveTo(path, 1.05)) return;
        if (canRestNearby()) settle();
    }

    @Override
    public boolean canContinueToUse() {
        return bed != null && bed.equals(localBed()) && available(bed)
                && (resting ? dog.level().getGameTime() < restDeadline && (!nightRest || dog.isPlayerSleepTime())
                            : dog.level().getGameTime() <= walkDeadline);
    }

    @Override
    public void tick() {
        if (resting) return;
        if (atBed() || (dog.getNavigation().isDone() && canRestNearby())) {
            settle();
        } else if (dog.getNavigation().isDone()) {
            walkDeadline = -1;
        }
    }

    private void settle() {
        dog.getNavigation().stop();
        resting = true;
        nextNap = dog.level().getGameTime() + 1000 + dog.getRandom().nextInt(1200);
        restDeadline = nightRest ? Long.MAX_VALUE : dog.level().getGameTime() + 120;
    }

    public boolean isResting() {
        // Sleeping suspends the goal selector, so the entity must also validate rest each tick.
        return resting && canContinueToUse();
    }

    @Override
    public void stop() {
        dog.getNavigation().stop();
        resting = false;
        bed = null;
        path = null;
        nextAttempt = dog.level().getGameTime() + 60;
    }
}
