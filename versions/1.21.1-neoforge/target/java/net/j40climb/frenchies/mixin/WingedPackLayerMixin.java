package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ElytraLayer.class)
abstract class WingedPackLayerMixin {
    @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
    private void frenchies$showWings(ItemStack stack, LivingEntity wearer, CallbackInfoReturnable<Boolean> result) {
        if (stack.is(FrenchieRegistry.WINGED_FRONT_PACK.get())) result.setReturnValue(true);
    }
}
