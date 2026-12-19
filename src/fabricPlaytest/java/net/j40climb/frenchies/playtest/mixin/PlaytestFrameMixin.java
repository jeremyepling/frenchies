package net.j40climb.frenchies.playtest.mixin;

import net.j40climb.frenchies.playtest.PlaytestPlatform;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class PlaytestFrameMixin {
    @Inject(method = "runTick", at = @At("RETURN"))
    private void frenchies$afterFrame(boolean render, CallbackInfo ci) {
        PlaytestPlatform.afterFrame();
    }
}
