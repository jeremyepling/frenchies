package net.j40climb.frenchies.common.entity.frenchie.delivery;

import org.junit.jupiter.api.Test;

import static net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryPhase.*;
import static org.junit.jupiter.api.Assertions.*;

class DeliveryPhaseTest {
    @Test
    void returnedParcelStaysCollectableEvenWhenOutboundTripReversesBeforeArrival() {
        assertEquals(AT_HANDOFF, OUTBOUND.arrived(false));
        assertEquals(AWAITING_COLLECTION, OUTBOUND.arrived(true));
        assertEquals(AWAITING_COLLECTION, AT_HANDOFF.beginReturn().arrived(true));
        assertTrue(AWAITING_COLLECTION.active());
        assertTrue(AWAITING_COLLECTION.waiting());
        assertEquals(RETAINED, cancelled(true));
        assertFalse(RETAINED.active());
        assertEquals(RETAINED, RETAINED.arrived(false));
    }

    @Test
    void homeOrdersNeverRequireAParcelOnReturn() {
        assertEquals(AT_HOME, GOING_HOME.arrived(false));
        assertEquals(IDLE, GOING_HOME.arrived(true));
        assertEquals(RETURNING_HOME, AT_HOME.beginReturn());
        assertEquals(IDLE, RETURNING_HOME.arrived(true));
    }

    @Test
    void signedDeliveryCanReturnOrCancelWithoutEverWaitingForCollection() {
        assertEquals(2, LOOKING_UP.reaction());
        assertEquals(4, GLANCING.reaction());
        for (var signed : new DeliveryPhase[]{LOOKING_UP, GLANCING, COMPLETED}) {
            assertTrue(signed.delivered());
            assertEquals(COMPLETED, signed.beginReturn());
            assertEquals(IDLE, signed.arrived(true));
        }
        assertFalse(COMPLETED.active(), "An old completion marker cannot send a live dog away");
        var cancelled = cancelled(false);
        assertFalse(cancelled.active());
        assertFalse(cancelled.delivered());
        assertEquals(0, cancelled.reaction());
    }
}
