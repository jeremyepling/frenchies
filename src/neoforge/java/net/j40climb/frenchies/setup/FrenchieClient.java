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
//? if >=26.4 {
/*import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayBubbleEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.SqueakyToyProjectile;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}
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

    //? if <26.4 {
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

    //?} else {
    /*@SubscribeEvent
    public static void renderers(RegisterEvent event) {
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            net.j40climb.frenchies.compat.create.ExerciseWheelClient.register(event);
        }
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            EntityRendererProvider<FrenchieEntity> frenchie = FrenchieRenderer::new;
            EntityRendererProvider<PlayBubbleEntity> bubble = PlayBubbleRenderer::new;
            EntityRendererProvider<SqueakyToyProjectile> toy = ThrownItemRenderer::new;
            helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(FrenchieRegistry.THROWN_SQUEAKY_TOY.get()), toy);
            helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(FrenchieRegistry.FRENCHIE.get()), frenchie);
            helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(FrenchieRegistry.PLAY_BUBBLE.get()), bubble);
        });
    }
    *///?}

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
