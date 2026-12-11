package net.j40climb.frenchies.common.entity.frenchie.rest;

import java.util.EnumSet;
import net.j40climb.frenchies.common.block.ToyBasketBlock;
import net.j40climb.frenchies.common.block.ToyBasketBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayBubbleEntity;
import net.j40climb.frenchies.common.entity.frenchie.reaction.CompanionPaths;
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** A short local visit. The basket prop lives only in the synchronized pose. */
public final class FurnitureVisitGoal extends Goal {
    private final FrenchieEntity dog;
    private final boolean requestedOnly;
    private long requestUntil;
    private int toySlot = -1;
    private BlockPos target;
    private Block furniture;
    private Path path;
    private long nextVisit = Long.MIN_VALUE;
    private long deadline;
    private long phaseEnd;
    private Vec3 bowlCenter;
    private PlayPose pose = PlayPose.NONE;

    public FurnitureVisitGoal(FrenchieEntity dog) {
        this(dog, false);
    }

    public FurnitureVisitGoal(FrenchieEntity dog, boolean requestedOnly) {
        this.dog = dog;
        this.requestedOnly = requestedOnly;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    private boolean available() {
        if (!dog.canRespondToOwner() || dog.agility().isActive() || dog.isFrenchieSleeping()
                || dog.isOnFire() || dog.reactions().keepsAwake() || !dog.getOffhandItem().isEmpty()
                || !dog.getParcel().isEmpty() || dog.isShowingToyStick()) return false;
        if (dog.isStayingAtPetBed()) return dog.isWithinHome(dog.blockPosition());
        if (!dog.isTame()) return dog.petBed() != null;
        var owner = dog.getOwner();
        return owner != null && !owner.isSprinting() && dog.distanceToSqr(owner) <= 100;
    }

    public boolean hasNearbyToy() {
        if (!CompanionSettings.toyBasketInteractions()) return false;
        for (BlockPos pos : BlockPos.withinManhattan(dog.blockPosition(), 5, 1, 5)) {
            if (!dog.level().hasChunkAt(pos) || !dog.isWithinHome(pos)) continue;
            var state = dog.level().getBlockState(pos);
            if (state.is(FrenchieRegistry.TOY_BASKET.get())
                    && (state.getValue(ToyBasketBlock.HAS_BALL) || state.getValue(ToyBasketBlock.HAS_BUBBLES))) return true;
        }
        return false;
    }

    public boolean requestBasket() {
        if (target != null || !available() || !choose(true)) return false;
        requestUntil = dog.level().getGameTime() + 30;
        return true;
    }

    public boolean hasRequest() {
        return requestUntil > dog.level().getGameTime();
    }

    @Override
    public boolean canUse() {
        long now = dog.level().getGameTime();
        if (hasRequest()) return available() && target != null;
        if (requestUntil != 0) {
            requestUntil = 0;
            target = null;
        }
        if (requestedOnly) return false;
        // Client spawn packets assign the entity ID after construction. Goals run on the server.
        if (nextVisit == Long.MIN_VALUE) {
            nextVisit = now + 80 + Math.floorMod(dog.getId(), 100);
            return false;
        }
        if (now < nextVisit || !available() || dog.playPose() != PlayPose.NONE) return false;
        nextVisit = now + 240 + Math.floorMod(dog.getId(), 140);
        return choose(dog.isStayingAtPetBed());
    }

    private boolean choose(boolean toysOnly) {
        // A bounded local scan, and at most one navigation request per attempt.
        BlockPos chosen = null;
        Block furnitureBlock = null;
        int seen = 0;
        for (BlockPos pos : BlockPos.withinManhattan(dog.blockPosition(), 5, 1, 5)) {
            if (!dog.level().hasChunkAt(pos) || !dog.isWithinHome(pos)) continue;
            Block found = dog.level().getBlockState(pos).getBlock();
            if (found == FrenchieRegistry.TOY_BASKET.get()) {
                if (!CompanionSettings.toyBasketInteractions() || !(dog.level().getBlockEntity(pos) instanceof ToyBasketBlockEntity basket)
                        || !basket.hasToy(ToyBasketBlockEntity.BALL) && !basket.hasToy(ToyBasketBlockEntity.BUBBLES)) continue;
            } else if (toysOnly || found != FrenchieRegistry.FEEDING_STATION.get() && found != FrenchieRegistry.FOOD_BOWL.get()
                    && found != FrenchieRegistry.WATER_BOWL.get()) continue;
            if (dog.getRandom().nextInt(++seen) == 0) {
                chosen = pos.immutable();
                furnitureBlock = found;
            }
        }
        if (chosen == null) return false;
        path = null;
        if (!chosen.closerToCenterThan(dog.position(), 1.7)) {
            var approaches = Direction.Plane.HORIZONTAL.stream().map(chosen::relative)
                    .filter(next -> dog.level().hasChunkAt(next) && dog.isWithinHome(next)
                            && dog.level().getBlockState(next).isAir());
            path = dog.getNavigation().createPath(approaches, 0);
            if (path == null || !path.canReach()) return false;
            if (dog.isStayingAtPetBed()) {
                if (!CompanionPaths.safeToWalk(dog, path)) return false;
                for (int i = 0; i < path.getNodeCount(); i++)
                    if (!dog.isWithinHome(path.getNodePos(i))) return false;
            }
        }
        target = chosen;
        furniture = furnitureBlock;
        return true;
    }

    @Override
    public void start() {
        requestUntil = 0;
        nextVisit = dog.level().getGameTime() + 800 + dog.getRandom().nextInt(1000);
        deadline = dog.level().getGameTime() + 100;
        if (path != null) dog.getNavigation().moveTo(path, 1.05);
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && available() && dog.playPose() == pose
                && dog.level().hasChunkAt(target) && dog.level().getBlockState(target).is(furniture)
                && (furniture != FrenchieRegistry.TOY_BASKET.get()
                    || dog.level().getBlockEntity(target) instanceof ToyBasketBlockEntity basket
                        && (toySlot < 0 ? basket.hasToy(ToyBasketBlockEntity.BALL) || basket.hasToy(ToyBasketBlockEntity.BUBBLES) : basket.hasToy(toySlot)))
                && dog.level().getGameTime() < deadline;
    }

    @Override
    public void tick() {
        long now = dog.level().getGameTime();
        var owner = dog.getOwner();
        if (pose == PlayPose.NONE) {
            if (!target.closerToCenterThan(dog.position(), 1.7)) {
                if (dog.getNavigation().isDone()) deadline = now;
                return;
            }
            dog.getNavigation().stop();
            if (furniture == FrenchieRegistry.TOY_BASKET.get()) {
                if (!(dog.level().getBlockEntity(target) instanceof ToyBasketBlockEntity basket)) {
                    deadline = now;
                    return;
                }
                boolean ball = basket.hasToy(ToyBasketBlockEntity.BALL);
                boolean bubbles = basket.hasToy(ToyBasketBlockEntity.BUBBLES);
                if (!ball && !bubbles) {
                    deadline = now;
                    return;
                }
                if (bubbles && (!ball || dog.getRandom().nextBoolean())) {
                    toySlot = ToyBasketBlockEntity.BUBBLES;
                    if (PlayBubbleEntity.basketBubble(dog)) {
                        show(PlayPose.BUBBLE_NOSE);
                        deadline = now + 18;
                    } else {
                        deadline = now;
                    }
                    return;
                }
                toySlot = ToyBasketBlockEntity.BALL;
                show(PlayPose.BASKET_CARRY);
                phaseEnd = now + 55;
                if (!dog.isStayingAtPetBed() && owner != null && dog.distanceToSqr(owner) > 4) dog.getNavigation().moveTo(owner, 1.1);
                dog.playSound(FrenchieRegistry.TOY_SQUEAK.get(), 0.5F, 1.15F);
            } else {
                show(PlayPose.BOWL_DIP);
                phaseEnd = now + 28;
                boolean paired = furniture == FrenchieRegistry.FEEDING_STATION.get();
                boolean drink = paired ? dog.getRandom().nextBoolean() : furniture == FrenchieRegistry.WATER_BOWL.get();
                double bowlX = paired ? (drink ? 12.5 : 3.5) / 16.0 : 0.5;
                bowlCenter = Vec3.atLowerCornerOf(target).add(bowlX, 0.17, 0.5);
                dog.playSound(drink
                        ? SoundEvents.GENERIC_DRINK.value() : SoundEvents.GENERIC_EAT.value(), 0.42F, 1.25F);
            }
            deadline = phaseEnd + 25;
        }
        if (pose == PlayPose.BOWL_DIP) {
            dog.getLookControl().setLookAt(bowlCenter);
            if (now >= phaseEnd) deadline = now;
        } else if (pose == PlayPose.BASKET_CARRY && (now >= phaseEnd
                || now >= phaseEnd - 35 && owner != null && dog.distanceToSqr(owner) < 3.1)) {
            dog.getNavigation().stop();
            show(PlayPose.BASKET_WAIT);
            deadline = now + 24;
        } else if (pose == PlayPose.BASKET_WAIT && owner != null) {
            dog.getLookControl().setLookAt(owner);
        }
    }

    private void show(PlayPose newPose) {
        pose = newPose;
        dog.setPlayPose(pose);
    }

    @Override
    public void stop() {
        if (target == null) return;
        dog.getNavigation().stop();
        if (pose != PlayPose.NONE && dog.playPose() == pose) dog.setPlayPose(PlayPose.NONE);
        pose = PlayPose.NONE;
        requestUntil = 0;
        toySlot = -1;
        target = null;
        path = null;
    }
}
