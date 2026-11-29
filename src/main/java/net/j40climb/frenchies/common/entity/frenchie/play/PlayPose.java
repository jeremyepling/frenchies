package net.j40climb.frenchies.common.entity.frenchie.play;

/** Transient server-selected activity, shared with every tracking client. */
public enum PlayPose {
    NONE,
    BUBBLE_WATCH, BUBBLE_APPROACH, BUBBLE_BOW, BUBBLE_POUNCE, BUBBLE_NOSE,
    SLIME_NOTICE, SLIME_APPROACH, SLIME_BOW, SLIME_HOP, SLIME_CIRCLE,
    AMBIENT_SIT, AMBIENT_REST,
    FETCH_RUN, FETCH_REAR, FETCH_READY,
    BOWL_DIP, BASKET_CARRY, BASKET_WAIT;

    public static final int FETCH_REAR_TICKS = 14;
    private static final PlayPose[] POSES = values();

    public static PlayPose byId(byte id) {
        return id >= 0 && id < POSES.length ? POSES[id] : NONE;
    }

    public boolean isFetchAnticipation() {
        return this == FETCH_RUN || this == FETCH_REAR || this == FETCH_READY;
    }
}
