package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class FrenchieMouthLayer extends RenderLayer<FrenchieRenderState, FrenchieModel> {
    FrenchieMouthLayer(RenderLayerParent<FrenchieRenderState, FrenchieModel> parent) {
        super(parent);
    }

    //? if >=26.1 {
    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, FrenchieRenderState state,
                       float yaw, float pitch) {
    //?} else {
    /*@Override public void render(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                 net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity entity, float walk, float speed,
                                 float partialTick, float age, float yaw, float pitch) {
        var state = getParentModel().state;
        var collector = new net.j40climb.frenchies.compat.client.ModelBuffers(buffers);
    *///?}
        if (state.isInvisible || (state.mouthItem.isEmpty() && state.noseBubbleFacing == null)) return;
        pose.pushPose();
        getParentModel().setupAnim(state);
        getParentModel().translateToMouth(pose);
        if (state.noseBubbleFacing != null) {
            // Use the animated muzzle for position, retaining the same camera-facing film as a free bubble.
            pose.translate(0, -4.25 / 16, -0.65 / 16);
            var center = pose.last().pose().getTranslation(new org.joml.Vector3f());
            //? if >=26.1 {
            pose.last().set(state.noseBubbleFacing);
            //?} else {
            /*pose.last().pose().set(state.noseBubbleFacing.pose());
            pose.last().normal().set(state.noseBubbleFacing.normal());
            *///?}
            pose.last().pose().setTranslation(center);
            PlayBubbleRenderer.submitFilm(pose, collector, light, state.isBaby ? 0.04F : 0.08F);
        } else {
            if (state.carryingParcel) {
                // Grip the cinch at the lower jaw and let the bundle hang away from the chest.
                pose.translate(0, 1.45F / 16, 0.22F / 16);
                AdventureOutfitModels.rotateX(pose, -0.23F);
            }
            //? if <26.3 {
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            //?} else {
            /*pose.rotateDegrees(Axis.ZP, 180F);
            *///?}
            if (state.carryingParcel) {
                pose.scale(0.46F, 0.46F, 0.46F);
            } else if (state.toyStick) {
                // Present the reusable prop crosswise so it reads as a stick, not a dot at the muzzle.
                //? if <26.3 {
                pose.mulPose(Axis.YP.rotationDegrees(90));
                //?} else {
                /*pose.rotateDegrees(Axis.YP, 90F);
                *///?}
                pose.scale(1.2F, 1.2F, 1.2F);
            } else {
                pose.scale(0.72F, 0.72F, 0.72F);
            }
            //? if >=26.1 {
            state.mouthItem.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            //?} else {
            /*net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(state.mouthItem,
                    net.minecraft.world.item.ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                    entity.level(), entity.getId());
            *///?}
        }
        pose.popPose();
    }
}
