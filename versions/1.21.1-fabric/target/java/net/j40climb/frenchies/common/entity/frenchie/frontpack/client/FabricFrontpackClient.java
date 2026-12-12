package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

public final class FabricFrontpackClient {
    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(FrontpackModel.LAYER_LOCATION, FrontpackModel::createBodyLayer);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, layers, context) -> {
            if (renderer instanceof PlayerRenderer player) layers.register(new FrontpackLayer(player, context.getModelSet()));
        });
        BuiltinItemRendererRegistry.INSTANCE.register(FrenchieRegistry.FRONT_PACK.get(), FrontpackItemRenderer::render);
        BuiltinItemRendererRegistry.INSTANCE.register(FrenchieRegistry.WINGED_FRONT_PACK.get(), FrontpackItemRenderer::render);
        HudRenderCallback.EVENT.register(FrontpackClient::drawWarning);
    }
}
