package net.j40climb.frenchies.playtest.mixin;

import net.j40climb.frenchies.playtest.FrontpackCloseups;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla hides the local player when a different entity owns the camera. */
@Mixin(Camera.class)
abstract class PortraitCameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    //? if >=26.1 {
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void frenchies$framePortrait(float partialTick, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "setup", at = @At("TAIL"))
    private void frenchies$framePortrait(net.minecraft.world.level.BlockGetter level,
                                         net.minecraft.world.entity.Entity entity, boolean detached,
                                         boolean mirror, float partialTick, CallbackInfo ci) {
    *///?}
        var view = FrontpackCloseups.portraitView(partialTick);
        if (view != null) {
            setRotation(view.yaw(), view.pitch());
            setPosition(view.position());
        }
    }
}
