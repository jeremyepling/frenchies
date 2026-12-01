package net.j40climb.frenchies.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class ExerciseWheelRenderer implements BlockEntityRenderer<ExerciseWheelEntity, ExerciseWheelRenderer.State> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("frenchies", "textures/entity/exercise_wheel.png");
    private final ModelPart drum;

    public ExerciseWheelRenderer(BlockEntityRendererProvider.Context context) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        for (int i = 0; i < 16; i++) {
            var slat = CubeListBuilder.create().texOffs((i % 3) * 9, 0).addBox(-2.8F, -14.8F, -7F, 5.6F, 1.3F, 14F)
                    .texOffs(0, 22).addBox(-2.9F, -15.2F, -7.2F, 5.8F, 1.9F, 1.3F)
                    .texOffs(0, 22).addBox(-2.9F, -15.2F, 5.9F, 5.8F, 1.9F, 1.3F);
            root.addOrReplaceChild("tread" + i, slat, PartPose.rotation(0, 0, i * (float) Math.PI / 8));
        }
        for (int i = 0; i < 6; i++) {
            root.addOrReplaceChild("spoke" + i, CubeListBuilder.create().texOffs(0, 30)
                    .addBox(-0.75F, -14.2F, 6.3F, 1.5F, 14.2F, 1.4F),
                    PartPose.rotation(0, 0, i * (float) Math.PI / 3));
        }
        root.addOrReplaceChild("hub", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-2.1F, -2.1F, 5.4F, 4.2F, 4.2F, 3.2F), PartPose.ZERO);
        drum = LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    public static final class State extends BlockEntityRenderState {
        float facing, angle;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(ExerciseWheelEntity wheel, State state, float partialTick, Vec3 camera,
                                             ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(wheel, state, partialTick, camera, overlay);
        state.facing = 180 - wheel.getBlockState().getValue(ExerciseWheelBlock.HORIZONTAL_FACING).toYRot();
        state.angle = -wheel.renderAngle(partialTick);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, 18 / 16d, 0.5);
        //? if <26.3 {
        pose.mulPose(Axis.YP.rotationDegrees(state.facing));
        pose.mulPose(Axis.ZP.rotationDegrees(state.angle));
        //?} else {
        /*pose.rotate(Axis.YP.rotationDegrees(state.facing));
        pose.rotate(Axis.ZP.rotationDegrees(state.angle));
        *///?}
        collector.submitModelPart(drum, pose, RenderTypes.entityCutout(TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }
}
