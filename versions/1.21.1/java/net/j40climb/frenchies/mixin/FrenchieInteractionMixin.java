package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class FrenchieInteractionMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void frenchies$interact(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callback) {
        if ((Object) this instanceof FrenchieEntity dog) {
            var result = dog.beforeVanillaInteract(player, hand);
            if (result != null) callback.setReturnValue(result);
        }
    }
}
