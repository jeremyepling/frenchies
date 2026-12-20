package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.client.MiningLight;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium samples a separate terrain snapshot on modern clients. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
abstract class MiningLightSodiumMixin {
    @Unique private MiningLight frenchies$light;

    @Inject(method = {"<init>(Lnet/minecraft/client/multiplayer/ClientLevel;)V", "<init>(Lnet/minecraft/class_638;)V"},
            at = @At("TAIL"), require = 0)
    private void frenchies$attachMiningLight(ClientLevel level, CallbackInfo callback) {
        frenchies$light = ((MiningLight.View) level).frenchies$miningLight();
    }

    @Inject(method = {"getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I",
            "method_8314(Lnet/minecraft/class_1944;Lnet/minecraft/class_2338;)I"},
            at = @At("RETURN"), cancellable = true, require = 0)
    private void frenchies$sampleMiningLight(LightLayer layer, BlockPos sample, CallbackInfoReturnable<Integer> callback) {
        if (layer == LightLayer.BLOCK && frenchies$light != null) {
            callback.setReturnValue(frenchies$light.brightness(sample, callback.getReturnValueI()));
        }
    }
}
