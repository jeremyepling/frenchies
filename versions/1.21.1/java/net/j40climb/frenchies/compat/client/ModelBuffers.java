package net.j40climb.frenchies.compat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BiConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Draws the shared layer meshes and translucent faces into the current 1.21.1 buffers. */
public record ModelBuffers(MultiBufferSource buffers) {
    public void submitModelPart(ModelPart part, PoseStack poses, RenderType type, int light, int overlay, Void unusedSprite) {
        part.render(poses, buffers.getBuffer(type), light, overlay);
    }
    public void submitCustomGeometry(PoseStack poses, RenderType type, BiConsumer<PoseStack.Pose, VertexConsumer> draw) {
        draw.accept(poses.last(), buffers.getBuffer(type));
    }
}
