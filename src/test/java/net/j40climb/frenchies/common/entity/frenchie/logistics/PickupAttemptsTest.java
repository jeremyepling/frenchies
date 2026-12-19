package net.j40climb.frenchies.common.entity.frenchie.logistics;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PickupAttemptsTest {
    @Test
    void smallMovementsCannotStarveTheNextStackAndTheFirstCanRetry() {
        var attempts = new PickupAttempts();
        var blocked = UUID.randomUUID();
        var other = UUID.randomUUID();
        attempts.startSearch(0);
        assertTrue(attempts.keepTrying(blocked, 3, 0));
        assertTrue(attempts.keepTrying(blocked, 2.9, 50));
        assertFalse(attempts.keepTrying(blocked, 2.8, 60));
        attempts.startSearch(70);
        assertFalse(attempts.available(blocked));
        assertTrue(attempts.available(other));
        assertTrue(attempts.keepTrying(other, 4, 70));
        attempts.startSearch(160);
        assertTrue(attempts.available(blocked));
    }

    @Test
    void progressRenewsTheDetourBudget() {
        var attempts = new PickupAttempts();
        var id = UUID.randomUUID();
        attempts.startSearch(0);
        assertTrue(attempts.keepTrying(id, 10, 0));
        assertTrue(attempts.keepTrying(id, 9, 50));
        assertTrue(attempts.keepTrying(id, 10, 100));
        assertFalse(attempts.keepTrying(id, 9, 110));
    }
}
