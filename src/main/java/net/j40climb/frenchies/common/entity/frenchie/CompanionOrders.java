package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;

/** Explicit orders take precedence over play. A voluntary nap is still Follow. */
public record CompanionOrders(Mode mode, Job job, boolean leashed) {
    /** Survival temporarily preempts the route. Explicit orders suspend it until the owner resumes. */
    public enum Interruption {
        SURVIVAL, SIT, FOLLOW, WHISTLE, NEW_OWNER_ORDER, FRONT_PACK, RESTRAINT, DIMENSION_CHANGE, DEATH;

        public boolean pausesRoute() { return this != SURVIVAL; }

        public boolean replacesMovement() {
            return this == SIT || this == FOLLOW || this == WHISTLE || this == NEW_OWNER_ORDER;
        }
    }

    public enum Mode { FOLLOW, SIT, STAY, PASSENGER }
    public enum Job { IDLE, DELIVERY, HOME, TRACKING, EXPLORING, WHEEL, AGILITY, FETCH, PARCEL, LOGISTICS }

    public static CompanionOrders of(FrenchieEntity dog) {
        Mode mode = dog.isPassenger() ? Mode.PASSENGER : dog.isStayingAtPetBed() ? Mode.STAY
                : dog.isOrderedToSit() ? Mode.SIT : Mode.FOLLOW;
        return new CompanionOrders(mode, currentJob(dog), dog.mayBeLeashed());
    }

    private static Job currentJob(FrenchieEntity dog) {
        Job work = persistentJob(dog);
        if (work != Job.IDLE) return work;
        if (dog.agility().isActive()) return Job.AGILITY;
        if (dog.hasToyJob()) return Job.FETCH;
        return dog.delivery().hasParcel() ? Job.PARCEL : Job.IDLE;
    }

    static Job persistentJob(FrenchieEntity dog) {
        if (dog.isGoingHome()) return Job.HOME;
        if (dog.isDelivering()) return Job.DELIVERY;
        if (dog.isDeathTracking()) return Job.TRACKING;
        if (dog.explorerOutfit() != ExplorerOutfit.NONE) return Job.EXPLORING;
        if (dog.assignedToWheel()) return Job.WHEEL;
        return dog.isLogisticsWorking() ? Job.LOGISTICS : Job.IDLE;
    }

    /** A direct owner order can replace Sit or Stay. */
    public boolean free() {
        return mode != Mode.PASSENGER && job == Job.IDLE;
    }

    public boolean canStartPlay() {
        return mode == Mode.FOLLOW && !leashed && job == Job.IDLE;
    }

    // A nearby item or automatic travel must yield to a committed task.
    public boolean canAutoBoard() {
        return mode == Mode.FOLLOW && !leashed && (job == Job.IDLE || job == Job.EXPLORING);
    }

    public boolean canWarp() {
        // Waystones handles its own leash setting.
        return mode == Mode.FOLLOW && job == Job.IDLE;
    }

    public boolean canStartTrail(boolean map) {
        return (map || mode != Mode.PASSENGER) && switch (job) {
            case IDLE, LOGISTICS, EXPLORING -> true;
            case TRACKING -> map;
            default -> false;
        };
    }

    public boolean canClearRoute() {
        return job == Job.IDLE || job == Job.LOGISTICS;
    }

    public boolean canCatchUp() {
        // A map guide can resume in the same dimension. A dog bringing an item must still rejoin its owner.
        return mode == Mode.FOLLOW && !leashed && switch (job) {
            case IDLE, EXPLORING, FETCH, PARCEL -> true;
            default -> false;
        };
    }
}
