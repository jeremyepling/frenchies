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

    /** Shared envelope for the animated jump and its server-side muzzle contact. */
    public float bubbleLift(float age) {
        if (this != BUBBLE_POUNCE && this != BUBBLE_NOSE) return 0;
        // A bubble can stick partway through the ascent. Finish the same arc as the dog lands.
        float tick = this == BUBBLE_NOSE ? age + 3 : age;
        return Math.clamp(Math.min(tick / 2F, (8F - tick) / 3F), 0F, 1F);
    }

    public boolean isFetchAnticipation() {
        return this == FETCH_RUN || this == FETCH_REAR || this == FETCH_READY;
    }
}
