package net.j40climb.frenchies.common.entity.frenchie.logistics;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Give a detour time to make progress, then let other stacks take a turn. */
final class PickupAttempts {
    private static final int STALL_TICKS = 60;
    private static final int RETRY_TICKS = 100;
    private final Map<UUID, Long> deferred = new HashMap<>();
    private double bestDistance;
    private long deadline;

    void startSearch(long now) {
        deferred.values().removeIf(until -> now >= until);
        bestDistance = Double.POSITIVE_INFINITY;
    }

    boolean available(UUID id) {
        return !deferred.containsKey(id);
    }

    boolean keepTrying(UUID id, double distance, long now) {
        if (distance <= bestDistance - 0.25) {
            bestDistance = distance;
            deadline = now + STALL_TICKS;
        }
        if (now < deadline) return true;
        deferred.put(id, now + RETRY_TICKS);
        return false;
    }
}
