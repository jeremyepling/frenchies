package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class FrontpackItemRenderer {
    private static ModelPart carrier;

    static void invalidateModel() {
        carrier = null;
    }

    private static ModelPart bakeCarrier() {
        var carrier = Minecraft.getInstance().getEntityModels().bakeLayer(FrontpackModel.LAYER_LOCATION).getChild("root").getChild("carrier");
        var pouch = carrier.getChild("pouch");
        pouch.xScale = 7.3F / 7;
        pouch.yScale = 6.75F / 6;
        pouch.zScale = 5F / 3;
        return carrier;
    }

    public static void render(ItemStack stack, ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (carrier == null) carrier = bakeCarrier();
        Integer tint = FrontpackTint.dyedFabric(stack);
        var type = RenderType.entityCutout(tint == null ? FrontpackLayer.FAWN_TEXTURE : FrontpackLayer.FABRIC);
        poses.pushPose();
        poses.translate(0.5, 0.5, 0.5);
        poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180));
        poses.translate(-0.16875, 0.28125, 0.06875);
        carrier.render(poses, ItemRenderer.getFoilBufferDirect(buffers, type, false, stack.hasFoil()), light, overlay, tint == null ? -1 : tint);
        poses.popPose();
    }
}
