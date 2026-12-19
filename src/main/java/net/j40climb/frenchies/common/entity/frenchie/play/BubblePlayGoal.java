package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import static net.j40climb.frenchies.common.item.BubbleToyItem.INVITATION_RADIUS;

/** Each hunter reserves only its current bubble. Spectators never block a catch. */
public final class BubblePlayGoal extends Goal {
    // Bubbles spawn ahead of the player and continue drifting after the invitation.
    private static final int CLAIM_RADIUS = INVITATION_RADIUS + 2;
    private static final int PURSUIT_RADIUS = INVITATION_RADIUS + 6;
    static final int CHASE_TICKS = 220;
    private final FrenchieEntity dog;
    private final List<PlayBubbleEntity> pending = new ArrayList<>();
    private int targetId = -1;
    private long deadline;
    private boolean watchOnly;
    private boolean sleepySpectator;
    private boolean running;
    private boolean recovering;
    private int stageTicks;
    private int blockedTicks;
    private int pounces;

    public BubblePlayGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private PlayBubbleEntity bubble() {
        return dog.level().getEntity(targetId) instanceof PlayBubbleEntity b && b.isAlive() ? b : null;
    }

    public boolean engaged() {
        return targetId != -1 && dog.level().getGameTime() < deadline && (recovering || bubble() != null || running && !pending.isEmpty());
    }

    public boolean offer(PlayBubbleEntity bubble) {
        return offerPuff(List.of(bubble));
    }

    public boolean offerPuff(List<PlayBubbleEntity> puff) {
        if (running || engaged() || dog.isStayingAtPetBed()) return false;
        boolean resting = dog.isOrderedToSit() || dog.isSitting() || dog.isFrenchieSleeping();
        if (!dog.play().canWatch(true) || (!resting && !dog.onGround() && !dog.play().ambientPlayActive())) return false;
        // An earlier invitation may have timed out before the goal selector started it.
        PlayBubbleEntity previous = bubble();
        if (previous != null) previous.release(dog);
        pending.clear();
        pending.addAll(puff);
        watchOnly = resting;
        if (!selectNext()) return false;
        if (watchOnly) pending.clear();
        else puff.forEach(PlayBubbleEntity::keepAfloat);
        sleepySpectator = dog.isFrenchieSleeping();
        // A resting spectator can share the sit goal. Set flags before the selector considers the invitation.
        setFlags(watchOnly ? EnumSet.of(Flag.LOOK) : EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        deadline = dog.level().getGameTime() + (sleepySpectator ? 32 : 10);
        if (sleepySpectator) stage(PlayPose.BUBBLE_WATCH);
        return true;
    }

    public void addPuff(List<PlayBubbleEntity> puff) {
        if (watchOnly || !engaged()) return;
        pending.removeIf(b -> !b.isAlive());
        for (var bubble : puff) {
            if (!inSight(bubble)) continue;
            bubble.keepAfloat();
            pending.add(bubble);
        }
        if (running && !pending.isEmpty()) deadline = dog.level().getGameTime() + CHASE_TICKS;
    }

    private boolean inSight(PlayBubbleEntity bubble) {
        return bubble.level() == dog.level() && bubble.isAlive()
                && dog.distanceToSqr(bubble) <= CLAIM_RADIUS * CLAIM_RADIUS && dog.hasLineOfSight(bubble);
    }

    private boolean selectNext() {
        pending.sort(Comparator.comparingDouble(b -> dog.distanceToSqr(b)));
        while (!pending.isEmpty()) {
            var next = pending.removeFirst();
            if (!inSight(next) || !watchOnly && !next.claim(dog)) continue;
            targetId = next.getId();
            blockedTicks = pounces = 0;
            return true;
        }
        return false;
    }

    @Override
    public boolean canUse() {
        return !sleepySpectator && engaged() && available();
    }

    // Sleeping Frenchies are immobile, so vanilla skips their goal selector and look control.
    public void tickSleepySpectator() {
        if (!sleepySpectator) return;
        PlayBubbleEntity bubble = bubble();
        if (!dog.isFrenchieSleeping() || !engaged() || !dog.play().canWatch(false) || bubble == null || !dog.hasLineOfSight(bubble)) {
            stop();
            return;
        }
        dog.getLookControl().setLookAt(bubble, 20, 15);
        dog.getLookControl().tick();
    }

    public void wakeUp() {
        if (sleepySpectator) stop();
    }

    private boolean available() {
        if (watchOnly) return (dog.isOrderedToSit() || dog.isSitting() || dog.isFrenchieSleeping()) && dog.play().canWatch(false);
        return !dog.isOrderedToSit() && !dog.isSitting() && !dog.isFrenchieSleeping() && dog.play().canWatch(true);
    }

    @Override
    public boolean canContinueToUse() {
        return engaged() && available();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        running = true;
        deadline = dog.level().getGameTime() + (watchOnly ? 32 : CHASE_TICKS);
        if (!watchOnly) halt();
        stage(PlayPose.BUBBLE_WATCH);
    }

    @Override
    public void tick() {
        stageTicks++;
        if (recovering) {
            if (stageTicks > 2 && dog.onGround() || stageTicks >= 12) nextBubble();
            return;
        }
        PlayBubbleEntity bubble = bubble();
        if (bubble == null || !dog.hasLineOfSight(bubble) || dog.distanceToSqr(bubble) > PURSUIT_RADIUS * PURSUIT_RADIUS) {
            nextBubble();
            return;
        }
        if (dog.playPose() == PlayPose.BUBBLE_NOSE) {
            // Looking straight ahead keeps the muzzle steady as the dog examines the bubble.
            if (stageTicks >= 13) {
                bubble.pop(true);
                if (dog.onGround() && PlaySafety.clearGroundSegment(dog, dog.position(), dog.position())) {
                    dog.setDeltaMovement(0, 0.25, 0);
                }
                recover();
            }
            return;
        }
        dog.getLookControl().setLookAt(bubble.getX(), bubble.getY() + 0.09, bubble.getZ(), 32F, 30F);
        if (watchOnly) return;
        switch (dog.playPose()) {
            case BUBBLE_WATCH -> {
                if (stageTicks >= 2 && dog.onGround()) stage(PlayPose.BUBBLE_APPROACH);
            }
            case BUBBLE_APPROACH -> approach(bubble);
            case BUBBLE_BOW -> {
                // Look control alone turns the head only partway when a drifting bubble passes the shoulder.
                dog.lookAt(bubble, 35, 25);
                dog.setYBodyRot(dog.getYRot());
                dog.setYHeadRot(dog.getYRot());
                if (stageTicks >= 5) pounce(bubble);
            }
            case BUBBLE_POUNCE -> {
                if (PlayBubbleEntity.nosePosition(dog).distanceToSqr(bubble.position().add(0, 0.09, 0)) <= 0.31 * 0.31) {
                    if (bubble.getRandom().nextInt(4) == 0) {
                        bubble.settleOn(dog);
                        stage(PlayPose.BUBBLE_NOSE);
                    } else {
                        bubble.pop(true);
                        recover();
                    }
                } else if (stageTicks > 2 && dog.onGround() && pounces < 2) {
                    stage(PlayPose.BUBBLE_APPROACH);
                } else if (stageTicks >= 12 || stageTicks > 2 && dog.onGround()) {
                    nextBubble();
                }
            }
            default -> deadline = 0;
        }
    }

    private void approach(PlayBubbleEntity bubble) {
        Vec3 offset = bubble.position().subtract(dog.position()).multiply(1, 0, 1);
        double height = bubble.getY() + 0.09 - dog.getY();
        if (height > 2.1 || height < 0.2) {
            nextBubble();
            return;
        }
        if (!dog.onGround()) return;
        if (offset.lengthSqr() <= 0.48 * 0.48) {
            halt();
            dog.setDeltaMovement(0, dog.getDeltaMovement().y, 0);
            if (height <= (dog.isBaby() ? 1.5 : 1.8)) stage(PlayPose.BUBBLE_BOW);
            else if (++blockedTicks >= 10) nextBubble();
            return;
        }
        Vec3 direction = offset.normalize();
        // Try a short step around a dog that is pursuing a neighboring bubble.
        float side = dog.getId() % 2 == 0 ? 0.85F : -0.85F;
        // A second hunter can be standing just beyond the last bubble. Only require
        // clearance to the takeoff point, and let a passing dog finish its landing.
        double stride = Math.min(0.73, offset.length() - 0.22);
        if (step(direction, stride) || step(direction.yRot(side), stride) || step(direction.yRot(-side), stride)
                || step(direction.yRot(1.57F), stride) || step(direction.yRot(-1.57F), stride)) {
            blockedTicks = 0;
        } else {
            halt();
            if (++blockedTicks >= 20) nextBubble();
        }
    }

    private boolean step(Vec3 direction, double stride) {
        Vec3 goal = dog.position().add(direction.scale(stride));
        if (!PlaySafety.clearBubbleStep(dog, dog.position(), goal)) return false;
        dog.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 1.35);
        return true;
    }

    private void pounce(PlayBubbleEntity bubble) {
        Vec3 intercept = bubble.position().add(bubble.getDeltaMovement().scale(3));
        Vec3 offset = intercept.subtract(dog.position()).multiply(1, 0, 1);
        double scale = dog.isBaby() ? 0.5 : 1.0;
        double correction = Math.max(0, offset.length() - 0.17 * scale);
        if (correction > 0.39) {
            stage(PlayPose.BUBBLE_APPROACH);
            return;
        }
        Vec3 reach = offset.normalize().scale(correction);
        // Match the height of the puff with a mostly vertical hop. Check the extra headroom
        // above the ordinary ground sweep as well as the small horizontal correction.
        double rise = Math.clamp(intercept.y + 0.09 - dog.getY() - 0.78 * scale, 0.15, 1.0);
        double jump = Math.sqrt(0.16 * rise + 0.0016) - 0.04;
        if (!dog.onGround() || !PlaySafety.clearGroundSegment(dog, dog.position(), dog.position().add(reach))
                || !dog.level().noCollision(dog, dog.getBoundingBox().expandTowards(reach.x, rise + 0.25, reach.z))) {
            // Another hunter can briefly cross this jump. Keep the claim while the path clears.
            if (++blockedTicks >= 10) nextBubble();
            return;
        }
        blockedTicks = 0;
        dog.setDeltaMovement(reach.normalize().scale(Math.min(0.055, correction / 4)).add(0, jump, 0));
        ++pounces;
        stage(PlayPose.BUBBLE_POUNCE);
    }

    private void nextBubble() {
        PlayBubbleEntity current = bubble();
        if (current != null) current.release(dog);
        recovering = false;
        if (!watchOnly && selectNext()) stage(PlayPose.BUBBLE_APPROACH);
        else deadline = 0;
    }

    private void recover() {
        dog.play().finishedToyPlay();
        recovering = true;
        stage(PlayPose.BUBBLE_POUNCE);
    }

    private void stage(PlayPose pose) {
        stageTicks = 0;
        dog.setPlayPose(pose);
    }

    private void halt() {
        dog.getNavigation().stop();
        dog.getMoveControl().setWantedPosition(dog.getX(), dog.getY(), dog.getZ(), 0);
    }

    @Override
    public void stop() {
        PlayBubbleEntity bubble = bubble();
        if (bubble != null) bubble.release(dog);
        if (!watchOnly) halt();
        stage(PlayPose.NONE);
        pending.clear();
        targetId = -1;
        sleepySpectator = false;
        recovering = false;
        running = false;
    }
}
