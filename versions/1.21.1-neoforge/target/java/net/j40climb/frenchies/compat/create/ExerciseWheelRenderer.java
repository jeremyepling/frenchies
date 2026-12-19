package net.j40climb.frenchies.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class ExerciseWheelRenderer implements BlockEntityRenderer<ExerciseWheelEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("frenchies", "textures/entity/exercise_wheel.png");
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

    @Override public void render(ExerciseWheelEntity wheel, float partialTick, PoseStack pose,
                                 MultiBufferSource buffer, int light, int overlay) {
        var facing = wheel.getBlockState().getValue(ExerciseWheelBlock.HORIZONTAL_FACING);
        pose.pushPose();
        pose.translate(0.5, 18 / 16d, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(-wheel.renderAngle(partialTick)));
        drum.render(pose, buffer.getBuffer(RenderType.entityCutout(TEXTURE)), light, overlay);
        pose.popPose();
    }
}
