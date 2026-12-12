package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackMenuContext;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext$Item", remap = false)
abstract class DogBackpackContextMixin implements DogBackpackMenuContext {
    @Shadow @Final protected String handlerName;
    @Shadow @Final protected String identifier;

    @Override
    public String frenchies$handler() {
        return handlerName;
    }

    @Override
    public String frenchies$key() {
        return identifier;
    }

    @Inject(method = "canInteractWith", at = @At("HEAD"), cancellable = true)
    private void frenchies$validateDogMenu(Player player, CallbackInfoReturnable<Boolean> result) {
        if (DogBackpackIntegration.HANDLER.equals(handlerName)) {
            result.setReturnValue(DogBackpackMenuContext.isValid(player, identifier));
        }
    }
}
