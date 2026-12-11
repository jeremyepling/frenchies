package net.j40climb.frenchies.setup;

import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieModel;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.client.PlayBubbleRenderer;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryPopupPayload;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryScreen;
import net.minecraft.client.Minecraft;
//? if >=26.4 {
/*import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayBubbleEntity;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
//? if >=26.1 {
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
//?}

//? if >=26.1 {
@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT)
//?} else {
/*@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
*///?}
public final class FrenchieClient {
    @SubscribeEvent
    public static void models(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FrenchieModel.FRENCHIE, FrenchieModel::createBodyLayer);
    }

    //? if <26.4 {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FrenchieRegistry.FRENCHIE.get(), FrenchieRenderer::new);
        event.registerEntityRenderer(FrenchieRegistry.PLAY_BUBBLE.get(), PlayBubbleRenderer::new);
    }
    //?} else {
    /*@SubscribeEvent
    public static void renderers(RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            EntityRendererProvider<FrenchieEntity> frenchie = FrenchieRenderer::new;
            EntityRendererProvider<PlayBubbleEntity> bubble = PlayBubbleRenderer::new;
            helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(FrenchieRegistry.FRENCHIE.get()), frenchie);
            helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(FrenchieRegistry.PLAY_BUBBLE.get()), bubble);
        });
    }
    *///?}

    //? if >=26.1 {
    @SubscribeEvent
    public static void networking(RegisterClientPayloadHandlersEvent event) {
        event.register(DeliveryPopupPayload.TYPE, (data, context) ->
                Minecraft.getInstance().setScreen(new DeliveryScreen(data)));
    }
    //?} else {
    /*public static void openDelivery(DeliveryPopupPayload data) { Minecraft.getInstance().setScreen(new DeliveryScreen(data)); }
    *///?}
}
