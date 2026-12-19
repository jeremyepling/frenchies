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

    //? if >=26.1 {
    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light, FrenchieRenderState state,
                       float yaw, float pitch) {
        if (state.isInvisible || state.backpack.isEmpty()) return;
        poses.pushPose();
        getParentModel().setupAnim(state);
    //?} else {
    /*@Override public void render(PoseStack poses, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                 net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity dog, float walk, float speed,
                                 float partialTick, float age, float yaw, float pitch) {
        if (dog.isInvisible() || dog.backpackAppearance().isEmpty()) return;
        poses.pushPose();
    *///?}
        getParentModel().translateToChest(poses);
        poses.translate(0, -6.1 / 16, 1.9 / 16);
        // Place the pack flat against the back, with its front facing out and its top toward the ears.
        //? if <26.3 {
        poses.mulPose(Axis.XP.rotationDegrees(-90));
        //?} else {
        /*poses.rotateDegrees(Axis.XP, -90F);
        *///?}
        poses.scale(0.52F, 0.52F, 0.52F);
        //? if >=26.1 {
        state.backpack.submit(poses, collector, light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
        //?} else {
        /*net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(dog.backpackAppearance(),
                net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpack.displayContext(), light,
                LivingEntityRenderer.getOverlayCoords(dog, 0), poses, buffers, dog.level(), dog.getId());
        *///?}
        poses.popPose();
    }
}
