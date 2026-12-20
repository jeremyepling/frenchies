package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Marker;
//? if >=26.3 {
/*import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.EntityType;
//?}
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.util.Locale;

final class CourierMedia {
    static FrenchieEntity dog(Minecraft mc) {
        return mc.level.getEntity(DeliveryPlaytest.DOG_ID) instanceof FrenchieEntity dog ? dog : null;
    }

    static void clip(Playtest t, String name, int frameCount, int collectAt) {
        int[] frame = {0};
        t.client("Frame the courier at ground level", mc -> camera(mc, dog(mc), name));
        t.settleFrames(2);
        t.awaitClient("Capture the courier " + name + " sequence", mc -> {
            FrenchieEntity dog = dog(mc);
            if (dog == null) {
                return collectAt < 0 && frame[0] >= 12;
            }
            int index = frame[0]++;
            camera(mc, dog, name);
            String file = filename(name, index);
            //? if >=26.3 {
            /*Screenshot.grab(mc.gameDirectory, file, mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
            *///?} else {
            Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), 1, ignored -> {});
            //?}
            if (index == collectAt) {
                mc.gameMode.interact(mc.player, dog,
                        new EntityHitResult(dog, dog.getBoundingBox().getCenter()), InteractionHand.MAIN_HAND);
            }
            return frame[0] >= frameCount;
        });
        t.awaitClient("Write the last framebuffer of " + name, mc ->
                Files.isRegularFile(mc.gameDirectory.toPath().resolve("screenshots").resolve(filename(name, frame[0] - 1))));
    }

    private static String filename(String clip, int index) {
        return String.format(Locale.ROOT, "courier-%s-%03d.png", clip, index);
    }

    private static void camera(Minecraft mc, FrenchieEntity dog, String shot) {
        if (dog == null) return;
        var marker = mc.getCameraEntity() instanceof Marker existing && existing.level() == mc.level
                ? existing
                : new Marker(
                        //? if >=26.3 {
                        /*EntityTypes.MARKER,
                        *///?} else {
                        EntityType.MARKER,
                        //?}
                        mc.level);
        Vec3 target = dog.position().add(0, 0.69, 0);
        Vec3 eye = target.add(shot.equals("dispatch") ? 2.05 : 1.66, 0.31, 2.04);
        Vec3 aim = target.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance()));
        marker.snapTo(eye.subtract(0, marker.getEyeHeight(), 0), yaw, pitch);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.fov().set(52);
        //? if >=26.3 {
        /*if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        *///?} else {
        mc.options.hideGui = true;
        //?}
        mc.getToastManager().clear();
        if (mc.getCameraEntity() != marker) mc.setCameraEntity(marker);
    }
}
