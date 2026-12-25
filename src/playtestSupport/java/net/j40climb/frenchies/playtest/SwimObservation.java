package net.j40climb.frenchies.playtest;

import java.util.function.BooleanSupplier;

/** One visitor watching one client entity from its first tick through resurfacing. */
final class SwimObservation {
    enum Step { WAIT, FIRST, BLEND, CAPTAIN }

    private Object tracked;
    private boolean blended;
    private int riseTicks;
    private int airTicks;

    Step observe(Object dog, int tick, boolean swimming, Runnable checkDiver,
                 BooleanSupplier checkBlend, BooleanSupplier checkCaptain) {
        if (tracked == null) {
            if (dog == null || tick == 0) return Step.WAIT;
            if (tick != 1 || !swimming) {
                throw new AssertionError("Expected a swimming diver on the first visitor tick, got tick="
                        + tick + ", swimming=" + swimming);
            }
            checkDiver.run();
            tracked = dog;
            return Step.FIRST;
        }
        if (dog != tracked) throw new AssertionError("Visitor lost the original swimmer");
        if (++riseTicks > 240) throw new AssertionError("No return to nose-up captain within 240 visitor ticks");

        // Bobbing above the waterline consumes time but provides no evidence of either pose.
        if (!swimming) {
            airTicks++;
            return Step.WAIT;
        }
        if (!blended && checkBlend.getAsBoolean()) {
            blended = true;
            return Step.BLEND;
        }
        if (!checkCaptain.getAsBoolean()) return Step.WAIT;
        if (!blended) throw new AssertionError("Visitor reached captain without interpolated dive amount and pitch");
        return Step.CAPTAIN;
    }

    String progress() {
        return "blended=" + blended + ", ticks out of water=" + airTicks;
    }
}
