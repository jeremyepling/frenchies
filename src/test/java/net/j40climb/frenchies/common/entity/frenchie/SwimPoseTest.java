package net.j40climb.frenchies.common.entity.frenchie;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SwimPoseTest {
    @Test
    void newlyTrackedDiverStartsLevelAndCanResurface() {
        var pose = new SwimPose();
        pose.startSubmerged();
        assertEquals(1F, pose.amount(0));
        assertEquals(1F, pose.amount(1));
        pose.tick(true, false);
        assertEquals(1F, pose.amount(0));
        assertTrue(pose.amount(1) < 1F);
    }

    @Test
    void interpolatesAndReversesFromTheCurrentStroke() {
        var pose = new SwimPose();
        for (int i = 0; i < 4; i++) pose.tick(true, true);
        assertEquals(0.5F, pose.amount(1));
        float midFrame = pose.amount(0.5F);
        assertTrue(pose.amount(0) < midFrame && midFrame < 0.5F);
        pose.tick(true, false);
        assertEquals(0.5F, pose.amount(0));
        assertEquals(midFrame, pose.amount(0.5F));
        for (int i = 0; i < 10; i++) pose.tick(true, true);
        assertEquals(1F, pose.amount(1));
        for (int i = 0; i < 8; i++) pose.tick(true, false);
        assertEquals(0F, pose.amount(1));
    }

    @Test
    void bobbingDoesNotFlickerGearAndLeavingWaterClearsTheDive() {
        var pose = new SwimPose();
        for (int i = 0; i < 5; i++) pose.tick(true, true);
        assertFalse(pose.useScuba(false));
        pose.tick(true, true);
        assertTrue(pose.useScuba(false));
        for (int i = 0; i < 3; i++) pose.tick(true, false);
        assertTrue(pose.useScuba(true));
        pose.tick(true, false);
        assertFalse(pose.useScuba(true));
        for (int i = 0; i < 8; i++) pose.tick(true, true);
        pose.tick(false, true);
        assertEquals(0F, pose.amount(0));
        assertEquals(0F, pose.amount(1));
        assertFalse(pose.useScuba(true));
    }
}
