package net.j40climb.frenchies.common.entity.frenchie.recall;

import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Give the caller a moment to greet the dog or collect its parcel before idle movement resumes. */
public final class WhistleApproachGoal extends Goal {
    private final FrenchieEntity dog;
    private int repath;
    private Vec3 plannedFront;
    private Vec3 greetingSpot;
    private boolean sideGreeting;

    public WhistleApproachGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dog.respondingToWhistle() && !dog.isOrderedToSit() && !dog.isPassenger() && !dog.hasCompanionJob()
                && dog.getOwner() != null && dog.getOwner().isAlive();
    }

    @Override
    public void start() {
        repath = 0;
        plannedFront = null;
        greetingSpot = null;
        sideGreeting = false;
    }

    @Override
    public void tick() {
        LivingEntity owner = dog.getOwner();
        if (owner == null) return;
        Vec3 front = front(owner);
        if (plannedFront == null || front.distanceToSqr(plannedFront) > 0.25) {
            plannedFront = front;
            greetingSpot = null;
            sideGreeting = false;
            repath = 0;
            dog.getNavigation().stop();
        }

        Vec3 target = greetingSpot == null ? front : greetingSpot;
        if (dog.position().distanceToSqr(target) <= 0.9 * 0.9 && dog.hasLineOfSight(owner)) {
            dog.getNavigation().stop();
            dog.lookAt(owner, 50, 35);
            dog.setYBodyRot(dog.getYRot());
            dog.setYHeadRot(dog.getYRot());
            if (sideGreeting && --repath <= 0) {
                repath = adjustedTickDelay(20);
                Vec3 preferred = walkTo(front, owner);
                if (preferred != null) {
                    greetingSpot = preferred;
                    sideGreeting = false;
                }
            }
            return;
        }
        if (!dog.getNavigation().isDone() || --repath > 0) return;
        repath = adjustedTickDelay(6);
        Vec3 forward = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 side = new Vec3(forward.z, 0, -forward.x);
        Vec3 offset = dog.position().subtract(owner.position());
        if (offset.dot(side) < 0) side = side.scale(-1);
        // This intermediate waypoint skirts the caller. Only the final destination is a greeting spot.
        if (offset.dot(forward) < 0 && Math.abs(offset.dot(side)) < 1.25
                && walkTo(owner.position().add(side.scale(2)), null) != null) return;
        greetingSpot = walkTo(front, owner);
        sideGreeting = greetingSpot == null;
        if (greetingSpot == null) greetingSpot = walkTo(front.add(side), owner);
        if (greetingSpot == null) greetingSpot = walkTo(front.subtract(side), owner);
        if (greetingSpot == null) {
            if (dog.distanceToSqr(owner) > 4 * 4) dog.getNavigation().moveTo(owner, 1.55);
            else dog.getLookControl().setLookAt(owner, 45, 35);
        }
    }

    static Vec3 front(LivingEntity owner) {
        return owner.position().add(Vec3.directionFromRotation(0, owner.getYRot()).scale(3));
    }

    private @Nullable Vec3 walkTo(Vec3 spot, @Nullable LivingEntity caller) {
        BlockPos center = BlockPos.containing(spot);
        for (int dy : new int[]{0, 1, -1}) {
            BlockPos pos = center.offset(0, dy, 0);
            Vec3 feet = CompanionTravel.safeAt((ServerLevel) dog.level(), pos);
            if (feet == null || caller != null && dog.level().clip(new ClipContext(feet.add(0, dog.getEyeHeight(), 0),
                    caller.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dog))
                    .getType() != HitResult.Type.MISS) continue;
            var path = dog.getNavigation().createPath(pos, 0);
            if (path != null && path.canReach() && dog.getNavigation().moveTo(path, 1.55)) return feet;
        }
        return null;
    }

    @Override
    public void stop() {
        dog.getNavigation().stop();
    }
}
