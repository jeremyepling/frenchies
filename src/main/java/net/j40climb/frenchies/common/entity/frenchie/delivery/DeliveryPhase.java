package net.j40climb.frenchies.common.entity.frenchie.delivery;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The phase belongs to the dog. CourierTrips owns the timer while the dog is in transit. */
enum DeliveryPhase {
    IDLE, RETAINED,
    OUTBOUND, AT_HANDOFF, LOOKING_UP, GLANCING,
    GOING_HOME, AT_HOME,
    RETURNING_HOME, RETURNING_PARCEL, COMPLETED, AWAITING_COLLECTION;

    boolean active() {
        // Older live dogs can carry only the completed marker after an owner cancellation.
        // That marker permits an arrival celebration but must never start another trip.
        return this != IDLE && this != RETAINED && this != COMPLETED;
    }

    boolean homeOrder() {
        return this == GOING_HOME || this == AT_HOME || this == RETURNING_HOME;
    }

    boolean returning() {
        return this == RETURNING_HOME || this == RETURNING_PARCEL;
    }

    boolean waiting() {
        return this == AT_HANDOFF || this == AT_HOME || this == AWAITING_COLLECTION;
    }

    int reaction() {
        return switch (this) {
            case LOOKING_UP -> 2;
            case GLANCING -> 4;
            default -> 0;
        };
    }

    boolean delivered() {
        return reaction() != 0 || this == COMPLETED;
    }

    DeliveryPhase beginReturn() {
        if (homeOrder()) return RETURNING_HOME;
        if (delivered()) return COMPLETED;
        return RETURNING_PARCEL;
    }

    DeliveryPhase arrived(boolean back) {
        // A recall or a failed landing can reverse an outbound trip without editing the dog save.
        if (!active()) return this == RETAINED ? RETAINED : IDLE;
        if (back) return homeOrder() || delivered() ? IDLE : AWAITING_COLLECTION;
        return homeOrder() ? AT_HOME : AT_HANDOFF;
    }

    static DeliveryPhase cancelled(boolean hasParcel) {
        return hasParcel ? RETAINED : IDLE;
    }

    // Preserve the original wire and save values, including pre-phase courier trips.
    void save(ValueOutput output) {
        if (this == RETAINED) output.putBoolean("FrenchieParcelRetained", true);
        if (delivered()) output.putBoolean("FrenchieCompletedDelivery", true);
        if (!active()) return;
        if (homeOrder()) output.putBoolean("FrenchieGoingHome", true);
        if (reaction() != 0) output.putInt("FrenchieHandoffReaction", reaction());
        output.putBoolean("FrenchieReturning", returning() || this == AWAITING_COLLECTION);
        output.putBoolean("FrenchieAtHandoff", waiting() || reaction() != 0);
    }

    static DeliveryPhase load(ValueInput input, boolean hasParcel) {
        boolean back = input.getBooleanOr("FrenchieReturning", false);
        boolean waiting = input.getBooleanOr("FrenchieAtHandoff", false);
        if (hasParcel) {
            if (input.getBooleanOr("FrenchieParcelRetained", false)) return RETAINED;
            if (back) return waiting ? AWAITING_COLLECTION : RETURNING_PARCEL;
            return waiting ? AT_HANDOFF : OUTBOUND;
        }
        if (input.getBooleanOr("FrenchieGoingHome", false)) {
            if (back) return RETURNING_HOME;
            return waiting ? AT_HOME : GOING_HOME;
        }
        return switch (input.getIntOr("FrenchieHandoffReaction", 0)) {
            case 2 -> LOOKING_UP;
            case 4 -> GLANCING;
            default -> input.getBooleanOr("FrenchieCompletedDelivery", false) ? COMPLETED : IDLE;
        };
    }
}
