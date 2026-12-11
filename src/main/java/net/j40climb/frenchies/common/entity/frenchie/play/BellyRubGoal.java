package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;

import static net.j40climb.frenchies.common.entity.frenchie.play.PlayStages.BellyRub.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Stationary petting and belly rubs share the same invitation and goal slot. */
final class BellyRubGoal extends Goal {
    private static final int PET_INVITATION_TICKS = 30;
    private static final int INVITATION_COOLDOWN_TICKS = 60;
    private static final double INVITATION_RANGE_SQUARED = 2.5 * 2.5;
    private static final double STILLNESS_SQUARED = 0.08 * 0.08;
    private static final double PET_ANCHOR_TOLERANCE_SQUARED = 0.15 * 0.15;
    private final FrenchieEntity dog;
    private int invitationStage;
    private int invitationTicks;
    private long nextInvitation;
    private long sessionEnd;
    private long sessionLimit;
    private long lastRub;
    private long nextTouchSound;
    private int ticks;
    private long requestedUntil = -1;
    private long touchGraceUntil = -1;
    private boolean rubQueued;
    private boolean menuPet;
    private ServerPlayer partner;
    private Vec3 petAnchor;

    boolean invitationPending() { return invitationTicks > 0 || partner != null; }
    long cooldown() { return nextInvitation; }
    void loadCooldown(long tick) { nextInvitation = tick; }

    BellyRubGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /** Observe the owner's posture and attention before starting a goal that reserves movement. */
    void observeInvitation() {
        if (dog.bellyStage() != NONE) return;
        if (requestedUntil >= dog.level().getGameTime()) return;
        if (requestedUntil >= 0) clearInvitation();
        if (dog.level().getGameTime() < nextInvitation || !(dog.getOwner() instanceof ServerPlayer owner)
                || !closeAndStill(owner) || !available()) {
            clearInvitation();
            return;
        }
        if (invitationStage != LEAN_IN) {
            clearInvitation();
            invitationStage = LEAN_IN;
            petAnchor = owner.position();
        }
        if (!canPet(owner) || !dog.play().canWatch(false)) {
            clearInvitation();
            return;
        }

        dog.getNavigation().stop();
        dog.setDeltaMovement(0, dog.getDeltaMovement().y, 0);
        if (++invitationTicks >= PET_INVITATION_TICKS) {
            partner = owner;
        }
    }

    boolean ownerClick(ServerPlayer player) {
        long now = dog.level().getGameTime();
        int current = dog.bellyStage();
        if (current != NONE) {
            if (current == ROLL_OVER && partner == player && player.distanceToSqr(dog) <= 9) {
                // Recheck ongoing eligibility when the roll completes and the queued touch takes effect.
                rubQueued = true;
            } else {
                touch(player);
            }
            return true;
        }
        if (requestedUntil >= now && partner == player) {
            rubQueued = true;
            return true;
        }
        return now <= touchGraceUntil;
    }

    boolean canRequest(ServerPlayer owner) {
        return emptyHands(owner) && canRequestRoll(owner)
                && (dog.bellyStage() == NONE ? dog.play().canWatch(false) : partner == owner);
    }

    boolean request(ServerPlayer owner, boolean belly) {
        if (!canRequest(owner)) return false;
        int current = dog.bellyStage();
        if (current != NONE) {
            if (belly && (current == LEAN_IN || current == PETTING)) {
                invitationStage = ROLL_OVER;
                rubQueued = true;
                start();
            } else {
                ownerClick(owner);
            }
            return true;
        }
        clearInvitation();
        partner = owner;
        invitationStage = belly ? ROLL_OVER : PETTING;
        rubQueued = belly;
        menuPet = !belly;
        petAnchor = owner.position();
        requestedUntil = dog.level().getGameTime() + 10;
        dog.getNavigation().stop();
        return true;
    }

    private boolean canRequestRoll(ServerPlayer player) {
        return canStay() && dog.playPose() == PlayPose.NONE && !dog.play().dangerNearby()
                && !player.isPassenger() && !player.isSleeping() && !player.isInWater()
                && !player.isSpectator() && player.isAlive() && dog.isOwnedBy(player)
                && player.distanceToSqr(dog) <= 9
                && PlaySafety.clearGroundSegment(dog, dog.position(), dog.position());
    }

    private void touch(ServerPlayer player) {
        int current = dog.bellyStage();
        long now = dog.level().getGameTime();
        if (!acceptsTouch(current) || partner != player || !emptyHands(player)
                || player.distanceToSqr(dog) > 9 || now >= sessionEnd || !canContinueToUse()) return;
        if (current == LEAN_IN || current == PETTING) {
            sessionEnd = Math.min(sessionLimit, now + 24);
            if (current == LEAN_IN) stage(PETTING);
        } else {
            lastRub = now;
            sessionEnd = Math.min(sessionLimit, now + 30);
            stage(RUBBING);
        }
        if (now >= nextTouchSound) {
            dog.level().playSound(null, dog.getX(), dog.getY(), dog.getZ(), SoundEvents.WOOL_HIT,
                    SoundSource.NEUTRAL, 0.35F, 1.0F);
            nextTouchSound = now + 8;
        }
    }

    void command() {
        if (dog.bellyStage() != NONE) {
            stop();
        } else {
            clearInvitation();
            nextInvitation = dog.level().getGameTime() + INVITATION_COOLDOWN_TICKS;
        }
    }

    private static boolean emptyHands(ServerPlayer owner) {
        return owner.getMainHandItem().isEmpty() && owner.getOffhandItem().isEmpty();
    }

    private static boolean standing(ServerPlayer owner) {
        return !owner.isShiftKeyDown() && !owner.isPassenger() && !owner.isSleeping() && !owner.isInWater();
    }

    private boolean closeAndStill(ServerPlayer owner) {
        return owner.isAlive() && !owner.isSpectator() && owner.level() == dog.level()
                && emptyHands(owner) && owner.distanceToSqr(dog) <= INVITATION_RANGE_SQUARED
                && owner.getDeltaMovement().horizontalDistanceSqr() <= STILLNESS_SQUARED;
    }

    private boolean canPet(ServerPlayer owner) {
        if (!standing(owner) || !closeAndStill(owner) || petAnchor == null
                || owner.distanceToSqr(petAnchor) > PET_ANCHOR_TOLERANCE_SQUARED) return false;
        Vec3 eyes = owner.getEyePosition();
        return dog.getBoundingBox().inflate(0.1).clip(eyes, eyes.add(owner.getLookAngle().scale(4))).isPresent()
                && owner.hasLineOfSight(dog);
    }

    private boolean canStay() {
        return dog.isTame() && dog.isAlive() && dog.onGround() && !dog.isOrderedToSit()
                && !dog.isFrenchieSleeping() && !dog.isPassenger() && !dog.isLeashed()
                && !dog.hasCompanionJob() && !dog.hasToyJob() && !dog.play().interruptedByOtherActivity()
                && !dog.delivery().hasParcel() && !dog.delivery().isDialogOpen() && !dog.getOffhandItem().is(Items.STICK)
                && dog.trickStage() == PlayStages.Trick.NONE
                && !dog.isInWater() && !dog.isOnFire() && !dog.isInLava() && !dog.isFullyFrozen()
                && dog.getTarget() == null && dog.hurtTime == 0 && !dog.isInLove();
    }

    private boolean available() {
        return canStay() && dog.playPose() == PlayPose.NONE && dog.getNavigation().isDone()
                && dog.getDeltaMovement().horizontalDistanceSqr() < STILLNESS_SQUARED
                && PlaySafety.clearGroundSegment(dog, dog.position(), dog.position());
    }

    @Override public boolean canUse() {
        if (requestedUntil >= dog.level().getGameTime()) {
            return partnerValid() && emptyHands(partner) && canRequestRoll(partner) && dog.play().canWatch(false);
        }
        return partner != null && partnerValid() && available() && dog.play().canWatch(false)
                && canPet(partner);
    }

    @Override public boolean canContinueToUse() {
        int current = dog.bellyStage();
        return current != NONE && canStay() && partnerValid() && !dog.play().dangerNearby()
                && (current == LEAN_IN || current == PETTING ? (menuPet ? closeAndStill(partner) : canPet(partner)) : partner.distanceToSqr(dog) <= 16);
    }

    private boolean partnerValid() {
        return partner != null && partner.isAlive() && !partner.isSpectator()
                && partner.level() == dog.level() && dog.isOwnedBy(partner);
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void start() {
        dog.getNavigation().stop();
        dog.setDeltaMovement(0, dog.getDeltaMovement().y, 0);
        long now = dog.level().getGameTime();
        requestedUntil = -1;
        boolean pet = invitationStage == LEAN_IN || invitationStage == PETTING;
        sessionEnd = now + (pet ? 50 : 100);
        sessionLimit = now + (pet ? 100 : 160);
        nextTouchSound = now;
        stage(invitationStage);
    }

    @Override public void tick() {
        ++ticks;
        long now = dog.level().getGameTime();
        switch (dog.bellyStage()) {
            case ROLL_OVER -> {
                if (ticks >= 10) {
                    stage(WAITING);
                    if (rubQueued) touch(partner);
                    rubQueued = false;
                }
            }
            case WAITING -> { if (now >= sessionEnd) stage(ROLL_UP); }
            case RUBBING -> { if (now - lastRub >= 15) { sessionEnd = Math.min(sessionLimit, now + 25); stage(WAITING); } }
            case ROLL_UP -> { if (ticks >= 11) stage(NONE); }
            case LEAN_IN, PETTING -> {
                if (now >= sessionEnd) stage(NONE);
                else dog.getLookControl().setLookAt(partner, 30, 20);
            }
        }
    }

    private void stage(int value) {
        // A final click can arrive just after the last pose update reaches the client.
        if (value == NONE && dog.bellyStage() != NONE) touchGraceUntil = dog.level().getGameTime() + 6;
        ticks = 0;
        dog.setBellyStage(value);
    }

    @Override public void stop() {
        nextInvitation = dog.level().getGameTime() + INVITATION_COOLDOWN_TICKS;
        clearInvitation();
        stage(NONE);
        dog.getNavigation().stop();
    }

    private void clearInvitation() {
        invitationStage = NONE;
        invitationTicks = 0;
        requestedUntil = -1;
        rubQueued = false;
        partner = null;
        petAnchor = null;
        menuPet = false;
    }
}
