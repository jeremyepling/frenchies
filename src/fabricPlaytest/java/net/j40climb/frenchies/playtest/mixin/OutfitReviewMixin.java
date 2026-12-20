package net.j40climb.frenchies.playtest.mixin;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderState;
import net.j40climb.frenchies.playtest.OutfitReviewPlaytest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FrenchieRenderer.class, remap = false)
abstract class OutfitReviewMixin {
    @Inject(method = "extractRenderState(Lnet/j40climb/frenchies/common/entity/frenchie/FrenchieEntity;Lnet/j40climb/frenchies/common/entity/frenchie/client/FrenchieRenderState;F)V", at = @At("TAIL"))
    private void frenchies$applyOutfitReview(FrenchieEntity dog, FrenchieRenderState state, float partialTick, CallbackInfo ci) {
        OutfitReviewPlaytest.applyPortraitPose(dog, state);
    }
}
