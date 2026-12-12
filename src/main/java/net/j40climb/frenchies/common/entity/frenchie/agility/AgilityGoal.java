package net.j40climb.frenchies.common.entity.frenchie.agility;

import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlaySafety;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

import static net.j40climb.frenchies.common.entity.frenchie.agility.AgilityBatonItem.tell;

public final class AgilityGoal extends Goal {
    private static final double OWNER_RANGE_SQR = 24 * 24;
    private static final double START_RANGE_SQR = 12 * 12;
    private static final int LEG_TIMEOUT = 140;
    private static final int COURSE_TIMEOUT = 20 * 60;
    private static final double ENTRY_ALIGNMENT_RANGE_SQR = 0.6 * 0.6;
    private static final double POSITION_TOLERANCE_SQR = 0.002 * 0.002;

    private final FrenchieEntity dog;
    private ServerPlayer owner;
    private List<BlockPos> stops = List.of();
    private int stopIndex;
    private AgilityRoute leg;
    private int nextPoint;
    private long legDeadline;
    private long courseDeadline;
    private boolean navigating;
    private boolean steering;
    private boolean running;

    public AgilityGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    void request(ServerPlayer player, List<BlockPos> route) {
        if (!CompanionOrders.of(dog).canStartPlay() || !eligible(player) || PlaySafety.dangerNearby(dog, null)) {
            tell(player, "unavailable", dog.getName());
            return;
        }
        if (route.getFirst().distToCenterSqr(dog.position()) > START_RANGE_SQR) {
            tell(player, "blocked", dog.getName());
            return;
        }
        dog.interruptPlay();
        dog.setFrenchieSleeping(false);
        owner = player;
        stops = List.copyOf(route);
        courseDeadline = dog.level().getGameTime() + COURSE_TIMEOUT;
        legDeadline = dog.level().getGameTime() + LEG_TIMEOUT;
        tell(player, "started", dog.getName());
    }

    public boolean isActive() {
        return owner != null;
    }

    public void cancel() {
        end("stopped");
    }

    @Override
    public boolean canUse() {
        if (!isActive()) return false;
        if (!eligible(owner) || dog.level().getGameTime() >= courseDeadline) {
            cancel();
            return false;
        }
        if (dog.level().getGameTime() >= legDeadline) {
            end("blocked");
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        running = true;
        dog.getNavigation().stop();
    }

    @Override
    public void stop() {
        cancel();
    }

    @Override
    public void tick() {
        if (!canUse()) return;
        long now = dog.level().getGameTime();
        if (now % 5 == 0 && PlaySafety.dangerNearby(dog, null)) {
            cancel();
            return;
        }
        if (leg == null) {
            AgilityRoute next = AgilityRoute.at(dog.level(), stops.get(stopIndex));
            double maxDistance = AgilityBatonItem.MAX_LEG_DISTANCE + 3;
            if (next == null || dog.distanceToSqr(next.entry()) > maxDistance * maxDistance || !next.hasClearance(dog)) {
                end("blocked");
                return;
            }
            leg = next;
        } else if (!leg.isStillPresent(dog.level())) {
            end("blocked");
            return;
        }
        if (steering || dog.distanceToSqr(leg.entry()) <= ENTRY_ALIGNMENT_RANGE_SQR) {
            traverse();
        } else if (!navigating) {
            startApproach();
        } else if (dog.getNavigation().isDone()) {
            end("blocked");
        }
    }

    private void startApproach() {
        PathNavigation navigation = dog.getNavigation();
        var path = navigation.createPath(BlockPos.containing(leg.entry()), 0);
        if (path == null || !path.canReach() || !navigation.moveTo(path, 1.2)) {
            end("blocked");
            return;
        }
        navigating = true;
    }

    private void traverse() {
        if (!steering) {
            dog.getNavigation().stop();
            steering = true;
        }
        Vec3 from = dog.position();
        Vec3 target = leg.points().get(nextPoint);
        if (from.distanceToSqr(target) <= POSITION_TOLERANCE_SQR) {
            nextPoint++;
            if (nextPoint == leg.points().size()) {
                completeObstacle();
                return;
            }
            target = leg.points().get(nextPoint);
        }
        Vec3 delta = target.subtract(from);
        if ((nextPoint > 0 && delta.lengthSqr() > 0.29 * 0.29) || (nextPoint == 0 && Math.abs(delta.y) > 0.125)) {
            end("blocked");
            return;
        }
        if (delta.lengthSqr() > AgilityRoute.STEP * AgilityRoute.STEP) {
            delta = delta.normalize().scale(AgilityRoute.STEP);
        }
        if (!leg.clearStep(dog, from, from.add(delta), true)) {
            end("blocked");
            return;
        }
        dog.getMoveControl().setWait();
        dog.setXxa(0);
        dog.setYya(0);
        dog.setZza(0);
        if (delta.horizontalDistanceSqr() > 1.0E-6) {
            dog.setYRot((float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90);
            dog.getLookControl().setLookAt(target.x, target.y + dog.getEyeHeight(), target.z);
        }
        // Vanilla travel applies this movement using normal collision and gravity.
        dog.setDeltaMovement(delta);
    }

    private void completeObstacle() {
        stopMotion();
        leg = null;
        nextPoint = 0;
        navigating = false;
        steering = false;
        if (++stopIndex == stops.size()) {
            end("finished");
            dog.celebrate();
        } else {
            legDeadline = dog.level().getGameTime() + LEG_TIMEOUT;
        }
    }

    private boolean eligible(ServerPlayer player) {
        return CompanionSettings.agilityEquipment() && player.level() == dog.level()
                && !player.isSpectator() && !player.isRemoved() && player.isAlive() && dog.isOwnedBy(player)
                && dog.distanceToSqr(player) <= OWNER_RANGE_SQR && dog.canRespondToOwner()
                && !dog.isOnFire() && !dog.isFullyFrozen() && dog.hurtTime == 0;
    }

    private void end(String reason) {
        if (!isActive()) return;
        if (!owner.isRemoved()) tell(owner, reason, dog.getName());
        owner = null;
        stops = List.of();
        leg = null;
        nextPoint = 0;
        stopIndex = 0;
        navigating = false;
        stopMotion();
        steering = false;
        running = false;
    }

    private void stopMotion() {
        if (running) dog.getNavigation().stop();
        if (steering) {
            dog.getMoveControl().setWait();
            Vec3 velocity = dog.getDeltaMovement();
            dog.setDeltaMovement(0, Math.min(velocity.y, 0), 0);
        }
    }
}
