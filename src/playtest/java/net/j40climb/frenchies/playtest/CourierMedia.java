//? if fabric && >=26.3 && <26.4 {
/*package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.util.Locale;

final class CourierMedia {
    static FrenchieEntity dog(Minecraft mc) {
        return mc.level.getEntity(DeliveryPlaytest.DOG_ID) instanceof FrenchieEntity dog ? dog : null;
    }

    static void clip(Playtest t, String name, int firstFrame, int endFrame) {
        int[] frame = {firstFrame};
        t.client("Frame the courier at ground level", mc -> camera(mc, dog(mc), name));
        t.settleFrames(2);
        t.awaitClient("Capture the courier " + name + " sequence", mc -> {
            FrenchieEntity dog = dog(mc);
            if (dog == null) {
                return name.equals("dispatch") && frame[0] >= 12;
            }
            int index = frame[0]++;
            camera(mc, dog, name);
            String file = filename(name, index);
            Screenshot.grab(mc.gameDirectory, file, mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
            return frame[0] >= endFrame;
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
                : new Marker(EntityTypes.MARKER, mc.level);
        Vec3 target = dog.position().add(0, 0.46, 0);
        Vec3 eye = target.add(shot.equals("dispatch") ? 1.56 : 1.35, 0.43, 1.62);
        Vec3 aim = target.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance()));
        marker.snapTo(eye.subtract(0, marker.getEyeHeight(), 0), yaw, pitch);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.fov().set(44);
        if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        mc.getToastManager().clear();
        if (mc.getCameraEntity() != marker) mc.setCameraEntity(marker);
    }
}
*///?}
