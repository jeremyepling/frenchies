package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;

/** Explicit orders take precedence over play. A voluntary nap is still Follow. */
public record CompanionOrders(Mode mode, Job job, boolean leashed) {
    public enum Mode { FOLLOW, SIT, STAY, PASSENGER }
    public enum Job { IDLE, DELIVERY, HOME, TRACKING, EXPLORING, WHEEL, AGILITY, FETCH, PARCEL, LOGISTICS }

    public static CompanionOrders of(FrenchieEntity dog) {
        Mode mode = dog.isPassenger() ? Mode.PASSENGER : dog.isStayingAtPetBed() ? Mode.STAY
                : dog.isOrderedToSit() ? Mode.SIT : Mode.FOLLOW;
        return new CompanionOrders(mode, currentJob(dog), dog.mayBeLeashed());
    }

    private static Job currentJob(FrenchieEntity dog) {
        if (dog.isGoingHome()) return Job.HOME;
        if (dog.isDelivering()) return Job.DELIVERY;
        if (dog.isDeathTracking()) return Job.TRACKING;
        if (dog.explorerOutfit() != ExplorerOutfit.NONE) return Job.EXPLORING;
        if (dog.exerciseWheel() != null) return Job.WHEEL;
        if (dog.agility().isActive()) return Job.AGILITY;
        if (dog.hasToyJob()) return Job.FETCH;
        if (dog.delivery().hasParcel()) return Job.PARCEL;
        if (dog.isLogisticsWorking()) return Job.LOGISTICS;
        return Job.IDLE;
    }

    /** A direct owner order can replace Sit or Stay. */
    public boolean free() {
        return mode != Mode.PASSENGER && job == Job.IDLE;
    }

    public boolean canStartPlay() {
        return mode == Mode.FOLLOW && !leashed && job == Job.IDLE;
    }

    public boolean canCatchUp() {
        // A map guide can resume in the same dimension. A dog bringing an item must still rejoin its owner.
        return mode == Mode.FOLLOW && !leashed && switch (job) {
            case IDLE, EXPLORING, FETCH, PARCEL -> true;
            default -> false;
        };
    }
}
