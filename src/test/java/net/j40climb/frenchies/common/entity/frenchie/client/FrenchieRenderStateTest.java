package net.j40climb.frenchies.common.entity.frenchie.client;

import net.minecraft.client.animation.Keyframe;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FrenchieRenderStateTest {
    @Test
    void quickerGroundStepsPreserveStrengthAndWheelTiming() {
        var state = new FrenchieRenderState();
        state.walkAnimationSpeed = 0.38F;
        assertEquals(2.5F * 1.15F, state.gaitRate(), 0.0001F);
        assertEquals(0.38F, state.gaitSpeed());
        state.wheelRpm = 8;
        assertEquals(2.5F, state.gaitRate());
    }

    @Test
    void walkLoopsWithMatchedDiagonalPaws() {
        var walk = FrenchieAnimations.ANIM_WALK;
        var legs = walk.boneAnimations();
        var left = legs.get("leg_front_left").getFirst().keyframes();
        var right = legs.get("leg_front_right").getFirst().keyframes();
        var rearLeft = legs.get("leg_back_left").getFirst().keyframes();
        var rearRight = legs.get("leg_back_right").getFirst().keyframes();
        assertEquals(0F, left[0].timestamp());
        assertEquals(walk.lengthInSeconds(), left[left.length - 1].timestamp());
        assertEquals(pitch(left[0]), pitch(left[left.length - 1]));
        assertTrue(pitch(left[1]) < 0 && pitch(right[1]) > 0);
        for (int i = 0; i < left.length; i++) {
            assertEquals(pitch(left[i]), pitch(rearRight[i]));
            assertEquals(pitch(right[i]), pitch(rearLeft[i]));
            assertEquals(-pitch(left[i]), pitch(right[i]), 0.0001F);
        }
    }

    private static float pitch(Keyframe frame) {
        //? if >=26.1 {
        return frame.postTarget().x();
        //?} else {
        /*return frame.target().x();
        *///?}
    }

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
