package net.j40climb.frenchies.setup;

import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenuPayload;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerScreen;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieModel;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.client.PlayBubbleRenderer;
import net.j40climb.frenchies.common.entity.frenchie.client.SqueakyToyChargeHud;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryPopupPayload;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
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

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        //? if >=26.1 {
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            net.j40climb.frenchies.compat.create.ExerciseWheelClient.register(event);
        }
        //?}
        event.registerEntityRenderer(FrenchieRegistry.FRENCHIE.get(), FrenchieRenderer::new);
        event.registerEntityRenderer(FrenchieRegistry.PLAY_BUBBLE.get(), PlayBubbleRenderer::new);
        event.registerEntityRenderer(FrenchieRegistry.THROWN_SQUEAKY_TOY.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void toyChargeHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(SqueakyToyChargeHud.ID, SqueakyToyChargeHud::draw);
    }

    //? if >=26.1 {
    @SubscribeEvent
    public static void networking(RegisterClientPayloadHandlersEvent event) {
        event.register(DeliveryPopupPayload.TYPE, (data, context) ->
                Minecraft.getInstance().setScreen(new DeliveryScreen(data)));
        event.register(OwnerMenuPayload.TYPE, (data, context) ->
                Minecraft.getInstance().setScreen(new OwnerScreen(data)));
    }
    //?} else {
    /*public static void openOwnerMenu(OwnerMenuPayload data) { Minecraft.getInstance().setScreen(new OwnerScreen(data)); }
    public static void openDelivery(DeliveryPopupPayload data) { Minecraft.getInstance().setScreen(new DeliveryScreen(data)); }
    *///?}
}
