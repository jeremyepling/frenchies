package net.j40climb.frenchies.common.entity.frenchie.rest;

import java.util.EnumSet;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.reaction.CompanionPaths;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

/** Holds movement priority while the dog stays home. Emergency goals can interrupt it. */
public final class PetBedStayGoal extends Goal {
    private final FrenchieEntity dog;
    private final PetBedGoal nap;
    private final FurnitureVisitGoal toys;
    private boolean playing;
    private boolean napping;
    private long nextWalk;

    public PetBedStayGoal(FrenchieEntity dog) {
        this.dog = dog;
        this.nap = new PetBedGoal(dog);
        this.toys = new FurnitureVisitGoal(dog);
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dog.isStayingAtPetBed();
    }

    public boolean requestBasket() {
        return !playing && toys.requestBasket();
    }

    @Override
    public void tick() {
        if (playing) {
            if (toys.canContinueToUse()) {
                toys.tick();
                return;
            }
            toys.stop();
            playing = false;
        }
        if (napping) {
            if (!toys.hasRequest() && nap.canContinueToUse()) {
                nap.tick();
                return;
            }
            nap.stop();
            napping = false;
        }
        if (toys.canUse()) {
            toys.start();
            playing = true;
            return;
        }
        if (nap.canUse()) {
            nap.start();
            napping = true;
            return;
        }
        long now = dog.level().getGameTime();
        if (now < nextWalk || !dog.getNavigation().isDone()) return;
        nextWalk = now + 30 + dog.getRandom().nextInt(50);
        BlockPos bed = dog.petBed().pos();
        // A dog can initially be up to twelve blocks away, or get displaced by a hazard.
        boolean returning = !dog.isWithinHome(dog.blockPosition());
        int spread = returning ? 2 : FrenchieEntity.PET_BED_ROAM_RADIUS - 1;
        for (int attempt = 0; attempt < 8; attempt++) {
            BlockPos candidate = bed.offset(dog.getRandom().nextInt(2 * spread + 1) - spread, 0,
                    dog.getRandom().nextInt(2 * spread + 1) - spread);
            if (!dog.isWithinHome(candidate) || CompanionRoster.safeAt((ServerLevel) dog.level(), candidate) == null) continue;
            var path = dog.getNavigation().createPath(candidate, 0);
            if (!CompanionPaths.safeToWalk(dog, path)) continue;
            boolean inside = true;
            int limit = Math.max(FrenchieEntity.PET_BED_ROAM_RADIUS * FrenchieEntity.PET_BED_ROAM_RADIUS,
                    (int) bed.distSqr(dog.blockPosition()));
            for (int i = 0; i < path.getNodeCount(); ++i) {
                if (bed.distSqr(path.getNodePos(i)) > limit) {
                    inside = false;
                    break;
                }
            }
            if (inside && dog.getNavigation().moveTo(path, 1.0)) return;
        }
    }

    public boolean isResting() {
        return napping && nap.isResting();
    }

    @Override
    public void stop() {
        if (playing || toys.hasRequest()) toys.stop();
        playing = false;
        if (napping) nap.stop();
        napping = false;
        dog.getNavigation().stop();
    }
}
