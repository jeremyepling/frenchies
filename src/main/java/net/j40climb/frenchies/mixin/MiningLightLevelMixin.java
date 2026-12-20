package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.client.MiningLight;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class MiningLightLevelMixin implements MiningLight.View {
    @Unique private final MiningLight frenchies$light = new MiningLight();

    @Override
    public MiningLight frenchies$miningLight() {
        return frenchies$light;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void frenchies$updateMiningLight(CallbackInfo callback) {
        frenchies$light.tick((ClientLevel) (Object) this);
    }
}
