package net.j40climb.frenchies.playtest;

import org.junit.jupiter.api.Test;

import static net.j40climb.frenchies.playtest.SwimObservation.Step.*;
import static org.junit.jupiter.api.Assertions.*;

class SwimObservationTest {
    private final SwimObservation visitor = new SwimObservation();
    private final Object dog = new Object();

    @Test
    void interruptionBeforeAndAfterBlendPreservesTheRequiredSequence() {
        first();
        assertEquals(WAIT, airborne(dog, 2));
        assertEquals(BLEND, visitor.observe(dog, 3, true, this::unexpectedDiver, () -> true, () -> false));
        assertEquals(WAIT, airborne(dog, 4));
        assertEquals(CAPTAIN, captain(5));
    }

    @Test
    void interruptionCannotStandInForInterpolation() {
        first();
        assertEquals(WAIT, airborne(dog, 2));
        var failure = assertThrows(AssertionError.class, () -> captain(3));
        assertTrue(failure.getMessage().contains("without interpolated dive amount and pitch"));
    }

    @Test
    void neverWaitsForASettledFirstPose() {
        assertEquals(WAIT, airborne(dog, 0));
        assertThrows(AssertionError.class,
                () -> visitor.observe(dog, 2, true, () -> {}, () -> false, () -> false));
        assertThrows(AssertionError.class,
                () -> visitor.observe(dog, 1, false, () -> {}, () -> false, () -> false));
    }

    @Test
    void losingOrReplacingTheDogDuringInterruptionFails() {
        first();
        for (Object other : new Object[]{null, new Object()}) {
            var failure = assertThrows(AssertionError.class, () -> airborne(other, 2));
            assertEquals("Visitor lost the original swimmer", failure.getMessage());
        }
    }

    @Test
    void interruptionCannotExtendTheDeadline() {
        first();
        for (int tick = 2; tick <= 241; tick++) assertEquals(WAIT, airborne(dog, tick));
        var failure = assertThrows(AssertionError.class, () -> airborne(dog, 242));
        assertTrue(failure.getMessage().contains("within 240 visitor ticks"));
    }

    private void first() {
        boolean[] checked = {false};
        assertEquals(FIRST, visitor.observe(dog, 1, true, () -> checked[0] = true, () -> false, () -> false));
        assertTrue(checked[0], "The visitor must check the diver on tick one");
    }

    private SwimObservation.Step airborne(Object entity, int tick) {
        return visitor.observe(entity, tick, false, this::unexpectedDiver,
                () -> fail("Sampled a blend out of water"), () -> fail("Sampled a captain out of water"));
    }

    private SwimObservation.Step captain(int tick) {
        return visitor.observe(dog, tick, true, this::unexpectedDiver, () -> false, () -> true);
    }

    private void unexpectedDiver() {
        fail("Restarted the dive");
    }
}
