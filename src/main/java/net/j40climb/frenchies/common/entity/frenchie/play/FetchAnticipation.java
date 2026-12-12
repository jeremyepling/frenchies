package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
//? if >=26.1 {
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
//?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Runs inside the toy goal, so a throw can take over immediately. */
final class FetchAnticipation {
    private static final double FRONT_DISTANCE = 2.5;
    private static final double LAP_RADIUS = 1.25;
    private static final double STEP = 0.75;
    private static final double TURN = Math.PI * 2;
    private static final int ORBIT_LIMIT = 100;
    private static final int DIRECT_LINE_UP_TICKS = 30;

    private enum Phase { ORBIT, REAR, PAUSE, LINE_UP, READY }

    private final FrenchieEntity dog;
    private Phase phase;
    private long phaseStart;
    private long nextPant;
    private long nextPath;
    private Vec3 lapCenter;
    private double orbitProgress;
    private double lastAngle;
    private int direction;
    private int rears;

    FetchAnticipation(FrenchieEntity dog) {
        this.dog = dog;
    }

    @Nullable Player owner() {
        if (!(dog.getOwner() instanceof Player owner) || !owner.isAlive() || owner.isSpectator()
                || owner.isPassenger() || !owner.onGround() || owner.isInWater()
                || dog.distanceToSqr(owner) > 8 * 8 || !dog.getOffhandItem().isEmpty()
                || dog.play().ambientPlayActive() || !holdsToy(owner) || !dog.canPlay() || !dog.hasLineOfSight(owner)) return null;
        return owner;
    }

    private static boolean holdsToy(Player owner) {
        var toy = FrenchieRegistry.SQUEAKY_TOY.get();
        return owner.getMainHandItem().is(toy) || owner.getOffhandItem().is(toy);
    }

    void tick(Player owner) {
        long now = dog.level().getGameTime();
        if (phase == null) {
            if (dog.celebrationBow(0F) > 0F) return;
            dog.getNavigation().stop();
            dog.perkToyEars();
            orbitProgress = 0;
            rears = 0;
            lapCenter = null;
            direction = dog.getRandom().nextBoolean() ? 1 : -1;
            nextPant = now + 4;
            stage(Phase.ORBIT, now);
        }
        if (dog.level().dimension() != Level.NETHER && dog.distanceToSqr(owner) <= 16 && now >= nextPant) {
            //? if >=26.4 {
            /*dog.registryAccess().lookupOrThrow(Registries.WOLF_SOUND_VARIANT)
                    .getOrThrow(WolfSoundVariants.CLASSIC).value().adultSounds().pantSound().ifPresent(event ->
                            dog.level().playSound(null, dog.getX(), dog.getY(), dog.getZ(), event.value(), SoundSource.NEUTRAL, 0.35F, 1.22F));
            *///?} else {
            //? if >=26.1 {
            var pant = dog.registryAccess().lookupOrThrow(Registries.WOLF_SOUND_VARIANT)
                    .getOrThrow(WolfSoundVariants.CLASSIC).value().adultSounds().pantSound().value();
            //?} else {
            /*var pant = net.minecraft.sounds.SoundEvents.WOLF_PANT;
            *///?}
            dog.level().playSound(null, dog.getX(), dog.getY(), dog.getZ(), pant, SoundSource.NEUTRAL, 0.35F, 1.22F);
            //?}
            nextPant = now + 48 + dog.getRandom().nextInt(17);
        }
        if (phase != Phase.ORBIT) dog.getLookControl().setLookAt(owner, 35, 30);
        long elapsed = now - phaseStart;
        switch (phase) {
            case ORBIT -> orbit(owner, now, elapsed);
            case REAR -> {
                face(owner);
                if (elapsed >= PlayPose.FETCH_REAR_TICKS) stage(rears == 1 ? Phase.PAUSE : Phase.LINE_UP, now);
            }
            case PAUSE -> {
                face(owner);
                if (elapsed >= 7) rear(owner, now);
            }
            case LINE_UP -> lineUp(owner, now, elapsed);
            case READY -> {
                Vec3 front = front(owner);
                if (dog.tickCount % 4 == 0 && dog.distanceToSqr(front) > 0.9 * 0.9) {
                    stage(Phase.LINE_UP, now);
                } else {
                    face(owner);
                }
            }
        }
    }

    private void orbit(Player owner, long now, long elapsed) {
        if (!dog.onGround()) return;
        Vec3 front = front(owner);
        // Keep the center fixed as the owner looks across the lap. Break off if the
        // near edge would leave the owner's forward half-plane or the owner walks away.
        if (elapsed >= ORBIT_LIMIT || lapCenter != null && (lapCenter.distanceToSqr(front) > 4
                || lapCenter.subtract(owner.position()).dot(front.subtract(owner.position()))
                        < FRONT_DISTANCE * (LAP_RADIUS + 0.55))) {
            stopMoving();
            stage(Phase.LINE_UP, now);
            return;
        }
        if (lapCenter == null) {
            Vec3 offset = dog.position().subtract(front).multiply(1, 0, 1);
            if (Math.abs(offset.length() - LAP_RADIUS) > 0.42) {
                Vec3 radial = offset.lengthSqr() < 0.01 ? owner.position().subtract(front) : offset;
                Vec3 entry = front.add(radial.normalize().scale(LAP_RADIUS));
                if (!runTo(entry, 1.45) && !moveTowardFront(owner, front, 1.45)) stage(Phase.LINE_UP, now);
                return;
            }
            lapCenter = front;
            lastAngle = bearing(lapCenter);
        }
        double angle = bearing(lapCenter);
        orbitProgress += direction * angleDelta(angle - lastAngle);
        lastAngle = angle;
        if (orbitProgress >= TURN) {
            rear(owner, now);
        } else if (!runTo(lapSpot(angle + direction * STEP), 1.55)) {
            if (orbitProgress > STEP || !runTo(lapSpot(angle - direction * STEP), 1.55)) rear(owner, now);
            else direction = -direction;
        }
    }

    private Vec3 lapSpot(double angle) {
        return lapCenter.add(LAP_RADIUS * Math.cos(angle), 0, LAP_RADIUS * Math.sin(angle));
    }

    private void rear(Player owner, long now) {
        if (dog.onGround() && dog.distanceToSqr(owner) <= 4.25 * 4.25
                && PlaySafety.clearGroundSegment(dog, dog.position(), dog.position())) {
            stopMoving();
            face(owner);
            dog.setDeltaMovement(0, 0.22, 0);
            ++rears;
            stage(Phase.REAR, now);
        } else {
            stage(Phase.LINE_UP, now);
        }
    }

    private void lineUp(Player owner, long now, long elapsed) {
        if (!dog.onGround()) return;
        Vec3 front = front(owner);
        if (dog.distanceToSqr(front) <= 0.75 * 0.75) {
            stopMoving();
            face(owner);
            stage(Phase.READY, now);
            return;
        }
        if (!dog.getNavigation().isDone()) return;
        if (elapsed < DIRECT_LINE_UP_TICKS && moveTowardFront(owner, front, 1.5)) return;
        if (now < nextPath) return;
        nextPath = now + 10;
        BlockPos center = BlockPos.containing(front);
        for (int dy : new int[]{0, 1, -1}) {
            BlockPos pos = center.offset(0, dy, 0);
            if (CompanionTravel.safeAt((ServerLevel) dog.level(), pos) == null) continue;
            var route = dog.getNavigation().createPath(pos, 0);
            if (route != null && route.canReach() && dog.getNavigation().moveTo(route, 1.5)) return;
        }
        // An occupied or unreachable destination may open again while the owner holds the toy.
        face(owner);
    }

    private boolean moveTowardFront(Player owner, Vec3 front, double speed) {
        double angle = bearing(owner.position());
        double facing = Math.atan2(front.z - owner.getZ(), front.x - owner.getX());
        double remaining = angleDelta(facing - angle);
        if (runTo(front, speed)) return true;
        // Only skirt the owner's feet when a straight approach is blocked.
        return Math.abs(remaining) > STEP && runTo(ringSpot(owner, angle + Math.copySign(STEP, remaining)), speed);
    }

    private Vec3 front(Player owner) {
        Vec3 facing = Vec3.directionFromRotation(0, owner.getYRot());
        return owner.position().add(facing.scale(FRONT_DISTANCE));
    }

    private double bearing(Vec3 center) {
        return Math.atan2(dog.getZ() - center.z, dog.getX() - center.x);
    }

    private static double angleDelta(double angle) {
        return Math.atan2(Math.sin(angle), Math.cos(angle));
    }

    private Vec3 ringSpot(Player owner, double angle) {
        return new Vec3(owner.getX() + FRONT_DISTANCE * Math.cos(angle), dog.getY(), owner.getZ() + FRONT_DISTANCE * Math.sin(angle));
    }

    private boolean runTo(Vec3 target, double speed) {
        if (!dog.onGround() || !PlaySafety.clearGroundSegment(dog, dog.position(), target)) return false;
        dog.getMoveControl().setWantedPosition(target.x, target.y, target.z, speed);
        return true;
    }

    private void face(Player owner) {
        dog.lookAt(owner, 45, 35);
        dog.setYBodyRot(dog.getYRot());
        dog.setYHeadRot(dog.getYRot());
    }

    private void stage(Phase next, long now) {
        phase = next;
        phaseStart = now;
        dog.setPlayPose(switch (next) {
            case REAR -> PlayPose.FETCH_REAR;
            case READY -> PlayPose.FETCH_READY;
            default -> PlayPose.FETCH_RUN;
        });
    }

    private void stopMoving() {
        dog.getNavigation().stop();
        dog.getMoveControl().setWantedPosition(dog.getX(), dog.getY(), dog.getZ(), 0);
        dog.setDeltaMovement(0, dog.getDeltaMovement().y, 0);
    }

    void clear() {
        if (phase == null) return;
        phase = null;
        dog.getNavigation().stop();
        if (dog.playPose().isFetchAnticipation()) dog.setPlayPose(PlayPose.NONE);
    }
}
