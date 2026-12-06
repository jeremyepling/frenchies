package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.networking.PutDownFrenchiePayload;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FrontpackClientEvents {
    @SubscribeEvent public static void warningHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(FrontpackClient.WARNING_HUD, FrontpackClient::drawWarning);
    }

    @SubscribeEvent public static void models(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FrontpackModel.LAYER_LOCATION, FrontpackModel::createBodyLayer);
    }

    @SubscribeEvent public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            PlayerRenderer player = event.getSkin(skin);
            if (player != null) player.addLayer(new FrontpackLayer(player, event.getEntityModels()));
        }
    }

    @SubscribeEvent public static void itemRenderer(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private final BlockEntityWithoutLevelRenderer renderer = new BlockEntityWithoutLevelRenderer(
                    Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()) {
                @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
                    FrontpackItemRenderer.render(stack, context, poses, buffers, light, overlay);
                }
            };
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return renderer; }
        }, FrenchieRegistry.FRONT_PACK.get(), FrenchieRegistry.WINGED_FRONT_PACK.get());
    }

    @EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT)
    static final class Input {
        @SubscribeEvent public static void emptyHand(PlayerInteractEvent.RightClickEmpty event) {
            if (FrontpackClient.shouldPutDown(event.getEntity())) PacketDistributor.sendToServer(PutDownFrenchiePayload.INSTANCE);
        }
    }
}
