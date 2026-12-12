package net.j40climb.frenchies.setup;

import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenuPayload;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? if <26.4 {
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
//?} else {
/*import net.j40climb.frenchies.common.entity.frenchie.frontpack.client.FrenchieClientRegistries;
*///?}
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
*///?}
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieModel;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.client.PlayBubbleRenderer;
import net.j40climb.frenchies.common.entity.frenchie.client.SqueakyToyChargeHud;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryPopupPayload;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryScreen;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.client.FabricFrontpackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public final class FabricFrenchieClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(FrenchieModel.FRENCHIE, FrenchieModel::createBodyLayer);
        //? if <26.4 {
        EntityRendererRegistry.register(FrenchieRegistry.FRENCHIE.get(), FrenchieRenderer::new);
        EntityRendererRegistry.register(FrenchieRegistry.PLAY_BUBBLE.get(), PlayBubbleRenderer::new);
        EntityRendererRegistry.register(FrenchieRegistry.THROWN_SQUEAKY_TOY.get(), ThrownItemRenderer::new);
        //?} else {
        /*FrenchieClientRegistries.registerRenderers();
        *///?}
        ClientPlayNetworking.registerGlobalReceiver(DeliveryPopupPayload.TYPE, (payload, context) ->
                Minecraft.getInstance().setScreen(new DeliveryScreen(payload)));
        ClientPlayNetworking.registerGlobalReceiver(OwnerMenuPayload.TYPE, (payload, context) ->
                Minecraft.getInstance().setScreen(new OwnerScreen(payload)));
        FabricFrontpackClient.register();
        //? if >=26.1 {
        HudElementRegistry.addLast(SqueakyToyChargeHud.ID, SqueakyToyChargeHud::draw);
        //?} else {
        /*HudRenderCallback.EVENT.register(SqueakyToyChargeHud::draw);
        *///?}
    }
}
