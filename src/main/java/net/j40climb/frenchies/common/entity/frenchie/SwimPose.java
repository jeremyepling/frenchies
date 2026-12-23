package net.j40climb.frenchies.common.entity.frenchie;

/** Per-dog transition. The server picks the outfit and the client interpolates the stroke. */
final class SwimPose {
    private static final int DURATION = 8;
    private int previous;
    private int ticks;

    void startSubmerged() {
        previous = ticks = DURATION;
    }

    void tick(boolean swimming, boolean eyesUnderwater) {
        if (!swimming) {
            previous = ticks = 0;
            return;
        }
        previous = ticks;
        ticks = Math.clamp(ticks + (eyesUnderwater ? 1 : -1), 0, DURATION);
    }

    float amount(float partialTick) {
        float t = (previous + (ticks - previous) * partialTick) / DURATION;
        return t * t * (3 - 2 * t);
    }

    boolean useScuba(boolean wearingScuba) {
        // Leave a gap between thresholds so bobbing can't swap hats every tick.
        return wearingScuba ? ticks > 2 : ticks >= 6;
    }
}
