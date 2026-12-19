package net.j40climb.frenchies.common.entity.frenchie.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FrenchieRenderStateTest {
    @Test
    void wheelMotionSurvivesStationaryVanillaGaitAndStopsAtRest() {
        var state = new FrenchieRenderState();
        state.wheelRpm = 8;
        state.walkAnimationPos = state.walkAnimationSpeed = 0;
        state.ageInTicks = 10;
        float first = state.gaitPhase();
        state.ageInTicks++;
        assertTrue(state.gaitPhase() > first && state.gaitSpeed() > 0);
        state.wheelRpm = 16;
        assertEquals(2 * 11 * 0.58F, state.gaitPhase(), 0.001F);
        state.wheelRpm = 0;
        assertEquals(0, state.gaitSpeed());
        state.walkAnimationPos = 3;
        state.extraRunPhase = 1;
        assertEquals(4, state.gaitPhase());
        state.isSitting = true;
        assertEquals(3, state.gaitPhase());
    }
}
