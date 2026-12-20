package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.frenchies.Frenchies;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

final class FlotationVestLayer extends RenderLayer<FrenchieRenderState, FrenchieModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
            "textures/entity/frenchie/flotation_vest.png");

    private final ModelPart vest;

    FlotationVestLayer(RenderLayerParent<FrenchieRenderState, FrenchieModel> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3.5F, -4.25F, -4.5F, 7, 7, 7, new CubeDeformation(0.20F)), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("handle", CubeListBuilder.create()
                .texOffs(0, 9).addBox(-0.4F, -5.15F, -2.10F, 0.8F, 0.82F, 0.55F)
                .texOffs(0, 9).addBox(-0.4F, -5.15F, 0.35F, 0.8F, 0.82F, 0.55F)
                .texOffs(0, 7).addBox(-0.4F, -5.60F, -2.10F, 0.8F, 0.45F, 3.0F), PartPose.ZERO);
        vest = LayerDefinition.create(mesh, 32, 16).bakeRoot();
        // Keep the top against the back and stop the panels halfway down the ribs.
        ModelPart jacket = vest.getChild("jacket");
        jacket.yScale = 4.2F / 7;
        jacket.y = -4.31F + 4.25F * jacket.yScale;
        jacket.zScale = 7.6F / 7;
        jacket.z = -4.86F + 4.5F * jacket.zScale;
    }

    //? if >=26.1 {
    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light, FrenchieRenderState state,
                       float yaw, float pitch) {
    //?} else {
    /*@Override public void render(PoseStack poses, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                 net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity entity, float walk, float speed,
                                 float partialTick, float age, float yaw, float pitch) {
        var state = getParentModel().state;
        var collector = new net.j40climb.frenchies.compat.client.ModelBuffers(buffers);
    *///?}
        if (!state.hasVest || state.isInvisible || state.hasBackpack) return;
        poses.pushPose();
        getParentModel().setupAnim(state);
        getParentModel().translateToChest(poses);
        collector.order(1).submitModelPart(vest, poses, RenderTypes.entityCutout(TEXTURE),
                light, LivingEntityRenderer.getOverlayCoords(state, 0F), null);
        poses.popPose();
    }
}
