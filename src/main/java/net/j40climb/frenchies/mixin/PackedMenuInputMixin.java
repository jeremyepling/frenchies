package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.frontpack.client.FrontpackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class PackedMenuInputMixin {
    // Claim the air gesture after vanilla's use guards and delay, before either hand can use an item.
    @Inject(method = "startUseItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/InteractionHand;values()[Lnet/minecraft/world/InteractionHand;"), cancellable = true)
    private void frenchies$openPackedMenu(CallbackInfo ci) {
        var mc = (Minecraft) (Object) this;
        if (mc.player != null && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.MISS
                && FrontpackClient.shouldOpenPackedMenu(mc.player)) {
            mc.player.connection.sendCommand("frenchie packed");
            ci.cancel();
        }
    }
}
