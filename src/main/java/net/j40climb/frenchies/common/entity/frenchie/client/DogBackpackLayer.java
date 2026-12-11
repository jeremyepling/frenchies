package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

final class DogBackpackLayer extends RenderLayer<FrenchieRenderState, FrenchieModel> {
    DogBackpackLayer(RenderLayerParent<FrenchieRenderState, FrenchieModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light, FrenchieRenderState state,
                       float yaw, float pitch) {
        if (state.isInvisible || state.backpack.isEmpty()) return;
        poses.pushPose();
        getParentModel().setupAnim(state);
        getParentModel().translateToChest(poses);
        poses.translate(0, -6.1 / 16, 1.9 / 16);
        // Place the pack flat against the back, with its front facing out and its top toward the ears.
        //? if <26.3 {
        poses.mulPose(Axis.XP.rotationDegrees(-90));
        //?} else {
        /*poses.rotateDegrees(Axis.XP, -90F);
        *///?}
        poses.scale(0.52F, 0.52F, 0.52F);
        state.backpack.submit(poses, collector, light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
        poses.popPose();
    }
}
