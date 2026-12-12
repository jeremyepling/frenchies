package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieSwimNavigation;
import net.j40climb.frenchies.common.entity.frenchie.weather.SnowPlay;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.UUID;
import net.j40climb.frenchies.common.item.SqueakyToyItem;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A loose toy stays a normal pickup until a dog actually reaches it. Only the equipped stack is durable. */
public class ToyPlayGoal extends Goal {
    private static final double GROUND_TOY_REACH_SQR = 4.0;
    private static final double RETURN_RANGE_SQR = 24 * 24;
    private final FrenchieEntity dog;
    private final TreeStickSearch treeSticks;
    private final FetchAnticipation anticipation;
    private final FrenchieSwimNavigation swim;
    private final SnowPlay snow;
    private boolean triedSnow;
    private boolean running;
    private boolean steeringInWater;
    private ItemEntity thrown;
    private Vec3 pickupStand;
    private boolean fetchingStick;
    private long returnStickUntil;
    private long offerStickAgain;
    private long fetchUntil;
    private Entity soundSource;
    private long watchUntil;
    private long reactAgainAt;
    private long lastPlayerSqueak;
    private UUID lastPlayer;
    private final Goal playerAttention = new Goal() {
        { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() {
            return directedAttention() && soundInRange() && canNoticePlayer();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void start() {
            dog.getNavigation().stop();
            dog.getMoveControl().setWantedPosition(dog.getX(), dog.getY(), dog.getZ(), 0);
            pathTicks = 0;
        }

        @Override public void tick() {
            // The projectile may have landed since the selector's last eligibility check.
            if (directedAttention() && soundInRange()) watchSound();
        }

        @Override public void stop() {
            dog.getNavigation().stop();
            if (directedAttention()) clearAudience();
        }
    };
    private boolean audience;
    private boolean squeaked;
    private int pathTicks;

    public ToyPlayGoal(FrenchieEntity dog) {
        this.dog = dog;
        swim = new FrenchieSwimNavigation(dog);
        snow = new SnowPlay(dog);
        treeSticks = new TreeStickSearch(dog);
        anticipation = new FetchAnticipation(dog);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    Goal playerAttention() { return playerAttention; }

    private boolean directedAttention() {
        return soundSource instanceof Player || soundSource instanceof SqueakyToyProjectile;
    }

    private boolean soundInRange() {
        int range = soundSource instanceof SqueakyToyProjectile ? 34 : 12;
        return soundSource != null && soundSource.isAlive() && dog.distanceToSqr(soundSource) <= range * range
                && dog.level().getGameTime() < watchUntil;
    }

    private boolean canNoticePlayer() {
        return !dog.isFrenchieSleeping() && !dog.isOrderedToSit() && !dog.isSitting()
                && dog.play().canWatch(true);
    }

    public boolean noticeThrow(SqueakyToyProjectile ball) {
        if (!CompanionOrders.of(dog).canStartPlay() || !canNoticePlayer() || !dog.getOffhandItem().isEmpty()) return false;
        soundSource = ball;
        watchUntil = dog.level().getGameTime() + 60;
        audience = false;
        dog.perkToyEars();
        return true;
    }

    boolean carrying() {
        return dog.getOffhandItem().is(FrenchieRegistry.SQUEAKY_TOY.get());
    }

    public boolean hasJob() {
        // Significant reactions and commands may preempt a spontaneous stick fetch.
        return carrying() || (!fetchingStick && liveThrow());
    }

    public boolean pursuingNearbyOwner() {
        return hasJob() && dog.getOwner() instanceof Player owner && dog.distanceToSqr(owner) < RETURN_RANGE_SQR;
    }

    public boolean canAnticipate() {
        return anticipation.owner() != null;
    }

    private boolean liveThrow() {
        return thrown != null && thrown.isAlive()
                && thrown.getItem().is(fetchingStick ? Items.STICK : FrenchieRegistry.SQUEAKY_TOY.get())
                && dog.level().getGameTime() < fetchUntil;
    }

    private boolean available(boolean allowWater) {
        return !dog.play().interruptedByOtherActivity() && dog.isAlive() && !dog.hasCompanionJob() && !dog.isOrderedToSit() && !dog.isPassenger()
                && !dog.isNoAi() && !dog.isInLove() && !dog.isOnFire() && dog.hurtTime == 0
                && dog.getTarget() == null && !dog.isInLava() && (allowWater || !dog.isInWater());
    }

    public boolean fetch(ItemEntity toy) {
        if (!CompanionOrders.of(dog).canStartPlay() || !available(true) || dog.play().dangerNearby() || dog.isFullyFrozen()
                || dog.delivery().isDialogOpen() || (dog.isFrenchieSleeping() && !dog.isRestingByPetBed())
                || (liveThrow() && !fetchingStick) || !dog.getOffhandItem().isEmpty()) return false;
        treeSticks.clear();
        beginFetch(toy, false);
        dog.setFrenchieSleeping(false);
        return true;
    }

    boolean noticeChoppedLog(BlockPos log) {
        return treeSticks.notice(log);
    }

    private void beginFetch(ItemEntity toy, boolean stick) {
        snow.stop();
        triedSnow = false;
        clearAnticipation();
        fetchingStick = stick;
        thrown = toy;
        pickupStand = null;
        fetchUntil = dog.level().getGameTime() + 240;
        clearAudience();
        pathTicks = 0;
        squeaked = false;
    }

    public boolean watching(Entity source) {
        return audience && soundSource == source && dog.level().getGameTime() < watchUntil;
    }

    /** Returns true only when filling a new audience place. Dog squeaks can turn heads, never recruit. */
    public boolean hear(Entity source, boolean space) {
        long now = dog.level().getGameTime();
        if (dog.isFrenchieSleeping() || !available(false) || hasJob()) return false;
        // An incidental dog squeak cannot mute a player's next cue.
        if (now < reactAgainAt && !(source instanceof Player && soundSource instanceof FrenchieEntity)) return false;
        if (source instanceof Player) {
            if (!canNoticePlayer() || soundSource instanceof SqueakyToyProjectile && soundInRange()) return false;
        } else if (liveThrow() || directedAttention() && soundInRange()) {
            return false;
        }
        boolean alreadyWatching = watching(source);
        if (audience && now < watchUntil && !alreadyWatching) return false;
        boolean recruit = source instanceof Player && space && source.getUUID().equals(lastPlayer)
                && now - lastPlayerSqueak <= 60 && (!dog.isTame() || dog.isOwnedBy((Player) source));
        if (source instanceof Player) {
            lastPlayer = source.getUUID();
            lastPlayerSqueak = now;
        }
        reactAgainAt = now + 16;
        soundSource = source;
        audience = alreadyWatching || recruit;
        watchUntil = now + (audience ? 70 : 13);
        dog.perkToyEars();
        return audience && !alreadyWatching;
    }

    private void clearAudience() {
        soundSource = null;
        audience = false;
    }

    void clearAnticipation() {
        anticipation.clear();
    }

    @Override
    public boolean canUse() {
        if (dog.isFrenchieSleeping() || !available(hasJob())) {
            thrown = null;
            clearAudience();
            clearAnticipation();
            return false;
        }
        if (!liveThrow()) {
            snow.stop();
            thrown = null;
        }
        if (playerAttention.canUse()) return false;
        if (thrown == null && canAnticipate()) return true;
        clearAnticipation();
        if (thrown == null && !carrying()) {
            ItemEntity stick = treeSticks.find();
            if (stick != null) beginFetch(stick, true);
        }
        return thrown != null || ((carrying() || returningStick()) && dog.getOwner() instanceof Player p && p.isAlive() && !p.isSpectator()
                && dog.distanceToSqr(p) < RETURN_RANGE_SQR)
                || (!directedAttention() && soundInRange());
    }

    private boolean returningStick() {
        if (!dog.getOffhandItem().is(Items.STICK) || !CompanionSettings.stickRetrieval() || !dog.canPlay()) return false;
        long now = dog.level().getGameTime();
        if (now < offerStickAgain) return false;
        if (returnStickUntil == 0) returnStickUntil = now + 240;
        if (now < returnStickUntil) return true;
        restFromStickReturn(now);
        return false;
    }

    private void restFromStickReturn(long now) {
        returnStickUntil = 0;
        offerStickAgain = now + 600;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        running = true;
    }

    public boolean swimmingForToy() {
        return running && dog.isInWater() && hasJob();
    }

    public boolean steeringInWater() {
        return swimmingForToy() && steeringInWater;
    }

    @Override
    public void tick() {
        if (thrown != null) {
            if (!liveThrow() || fetchingStick && !treeSticks.availableStick(thrown)) {
                stop();
                return;
            }
            BlockPos water = fetchingStick ? null : waterAt(thrown);
            boolean groundToy = !fetchingStick && thrown.onGround() && water == null && !dog.isInWater();
            boolean inReach = groundToy
                    ? dog.distanceToSqr(thrown) <= GROUND_TOY_REACH_SQR && seesToyFrom(dog.getEyePosition(), thrown)
                    : dog.distanceToSqr(thrown) < 2.25 && (thrown.onGround() || water != null) && dog.hasLineOfSight(thrown);
            if (snow.active()) {
                if (groundToy && snow.stillAtToy(thrown.position())
                        && dog.getOffhandItem().isEmpty() && !dog.play().dangerNearby()) {
                    snow.tick();
                    return;
                }
                snow.stop();
            }
            if (inReach && dog.getOffhandItem().isEmpty()) {
                if (groundToy && !triedSnow) {
                    triedSnow = true;
                    if (!dog.play().dangerNearby() && snow.startAtToy(thrown.position())) return;
                }
                ItemStack stack = thrown.getItem();
                dog.setItemSlot(EquipmentSlot.OFFHAND, stack.split(1));
                dog.setGuaranteedDrop(EquipmentSlot.OFFHAND);
                if (stack.isEmpty()) thrown.discard();
                else thrown.setItem(stack.copy());
                if (fetchingStick) {
                    treeSticks.clear();
                    returnStickUntil = dog.level().getGameTime() + 240;
                    offerStickAgain = 0;
                }
                thrown = null;
                resetSwim();
                pathTicks = 0;
            } else {
                approach(thrown, fetchingStick ? 1.15 : 1.35, water);
            }
        } else if ((carrying() || returningStick()) && dog.getOwner() instanceof Player owner) {
            BlockPos water = carrying() ? waterAt(owner) : null;
            // Finish climbing onto a reachable bank even when the owner's feet are already in reach.
            if (dog.distanceToSqr(owner) > 3.2 || carrying() && dog.isInWater() && water == null) {
                approach(owner, carrying() ? 1.25 : 1.15, water);
            } else {
                resetSwim();
                dog.getNavigation().stop();
            }
            dog.getLookControl().setLookAt(owner, 20, 20);
            if (dog.getOffhandItem().is(Items.STICK)) {
                if (dog.distanceToSqr(owner) <= 3.2 && dog.hasLineOfSight(owner)) offerStick(owner);
            } else if (!squeaked && dog.getRandom().nextInt(120) == 0) {
                squeaked = true;
                SqueakyToyItem.squeak((ServerLevel) dog.level(), dog);
            }
        } else {
            Player owner = anticipation.owner();
            if (owner != null) anticipation.tick(owner);
            else if (soundSource != null) watchSound();
        }
    }

    private void watchSound() {
        dog.getLookControl().setLookAt(soundSource, 25, 22);
        if (audience && dog.distanceToSqr(soundSource) > 14 && pathTicks-- <= 0) {
            // Stop outside the player's space and spread dogs around the source.
            double angle = dog.getUUID().hashCode() * 2.399963;
            Vec3 spot = soundSource.position().add(Math.cos(angle) * 2.8, 0, Math.sin(angle) * 2.8);
            dog.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
            pathTicks = 12;
        } else if (dog.distanceToSqr(soundSource) <= 14) {
            dog.getNavigation().stop();
        }
    }

    private void offerStick(Player owner) {
        var inventory = owner.getInventory();
        ItemStack held = dog.getOffhandItem();
        ItemStack offered = held.copyWithCount(1);
        // Creative Inventory.add may consume overflow. Require a real destination on both game modes.
        if ((inventory.getSlotWithRemainingSpace(offered) >= 0 || inventory.getFreeSlot() >= 0)
                && inventory.add(offered) && offered.isEmpty()) {
            dog.setItemSlot(EquipmentSlot.OFFHAND, held.copyWithCount(held.getCount() - 1));
        }
        restFromStickReturn(dog.level().getGameTime());
    }

    private static @Nullable BlockPos waterAt(Entity target) {
        BlockPos feet = target.blockPosition();
        if (target.level().getFluidState(feet).is(FluidTags.WATER)) return feet;
        // An item can bob just above its water cell. A dry player's feet belong to the shore.
        if (target instanceof ItemEntity && target.getY() - feet.getY() < 0.25
                && target.level().getFluidState(feet.below()).is(FluidTags.WATER)) return feet.below();
        return null;
    }

    private void resetSwim() {
        steeringInWater = false;
        swim.reset();
    }

    private void approach(Entity target, double speed, @Nullable BlockPos water) {
        dog.getLookControl().setLookAt(target, 30, 25);
        if (water != null && dog.isInWater() && (steeringInWater
                || dog.level().getFluidState(dog.blockPosition()).is(FluidTags.WATER)
                || dog.getNavigation().isDone())) {
            if (!steeringInWater) {
                dog.getNavigation().stop();
                dog.setSpeed(0);
                steeringInWater = true;
            }
            swim.swimTo(water);
            return;
        }
        if (steeringInWater) {
            resetSwim();
            pathTicks = 0;
        }
        // Ground navigation can finish within waypoint tolerance, just outside the toy's reach.
        if (pickupStand != null && target == thrown && water == null && dog.onGround()
                && dog.position().distanceToSqr(pickupStand) <= 1.25 * 1.25
                && pickupStand.distanceToSqr(thrown.position()) <= GROUND_TOY_REACH_SQR
                && seesToyFrom(pickupStand.add(0, dog.getEyeHeight(), 0), thrown)
                && PlaySafety.clearGroundSegment(dog, dog.position(), pickupStand)) {
            dog.getNavigation().stop();
            dog.getMoveControl().setWantedPosition(pickupStand.x, pickupStand.y, pickupStand.z, speed);
            return;
        }
        if (pathTicks-- <= 0) {
            if (water == null && !fetchingStick && target instanceof ItemEntity toy && toy.onGround() && !dog.isInWater()) {
                approachGroundToy(toy, speed);
            } else if (water == null) {
                dog.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), speed);
            } else {
                var route = dog.getNavigation().createPath(water, 0);
                if (route == null || !route.canReach()) {
                    var entry = swim.findShorePath(true);
                    if (entry != null && entry.canReach()) route = entry;
                }
                dog.getNavigation().moveTo(route, speed);
            }
            pathTicks = 7;
        }
    }

    private boolean seesToyFrom(Vec3 eyes, ItemEntity toy) {
        return dog.level().clip(new ClipContext(eyes, toy.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dog)).getType() == HitResult.Type.MISS;
    }

    private void approachGroundToy(ItemEntity toy, double speed) {
        var navigation = dog.getNavigation();
        pickupStand = null;
        var direct = navigation.createPath(toy.blockPosition(), 0);
        // A path can end on the far side of a partial block even when it reports the target reached.
        if (direct != null && direct.canReach() && !direct.isDone()) {
            Vec3 end = direct.getEntityPosAtNode(dog, direct.getNodeCount() - 1);
            if (end.distanceToSqr(toy.position()) <= GROUND_TOY_REACH_SQR
                    && seesToyFrom(end.add(0, dog.getEyeHeight(), 0), toy)) {
                pickupStand = end;
                navigation.moveTo(direct, speed);
                return;
            }
        }
        var stands = new HashSet<BlockPos>();
        var level = (ServerLevel) dog.level();
        BlockPos center = toy.blockPosition();
        for (var pos : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
            if (Vec3.atBottomCenterOf(pos).distanceToSqr(toy.position()) > GROUND_TOY_REACH_SQR) continue;
            Vec3 feet = CompanionTravel.safeAt(level, pos, dog);
            if (feet != null && feet.distanceToSqr(toy.position()) <= GROUND_TOY_REACH_SQR
                    && seesToyFrom(feet.add(0, dog.getEyeHeight(), 0), toy)) stands.add(pos.immutable());
        }
        if (!stands.isEmpty()) {
            var route = navigation.createPath(stands, 0);
            if (route != null && route.canReach()) {
                pickupStand = route.getEntityPosAtNode(dog, route.getNodeCount() - 1);
                navigation.moveTo(route, speed);
                return;
            }
        }
        navigation.stop();
    }

    @Override
    public void stop() {
        snow.stop();
        running = false;
        resetSwim();
        dog.getNavigation().stop();
        // The selector stops passive toy play before starting a newly accepted player cue.
        if (!directedAttention()) clearAudience();
        clearAnticipation();
        treeSticks.clear();
        thrown = null;
        fetchingStick = false;
        pickupStand = null;
        pathTicks = 0;
    }
}
