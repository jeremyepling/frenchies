package net.j40climb.frenchies;

import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenuPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryDialog;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryPopupPayload;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.networking.PutDownFrenchiePayload;
import net.j40climb.frenchies.common.entity.frenchie.recall.FrenchieCommands;
import net.j40climb.frenchies.setup.FabricGameplayEvents;
import net.j40climb.frenchies.setup.FrenchieRegistry;
//? if >=26.1 {
import net.j40climb.frenchies.setup.WaystonesCompat;
//?}
import net.minecraft.world.item.CreativeModeTabs;

public final class FabricFrenchies implements ModInitializer {
    @Override
    public void onInitialize() {
        var loader = FabricLoader.getInstance();
        CompanionSettings.load(loader.getConfigDir());
        FrenchieRegistry.bootstrap();
        //? if <26.1 {
        /*FrenchieRegistry.registerCauldronWashing();
        *///?}
        //? if >=26.1 {
        if (loader.isModLoaded("waystones")) {
            WaystonesCompat.register();
        }
        //?}
        FabricDefaultAttributeRegistry.register(FrenchieRegistry.FRENCHIE.get(), FrenchieEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(
                output -> FrenchieRegistry.creativeItems(CreativeModeTabs.SPAWN_EGGS, output::accept));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(
                output -> FrenchieRegistry.creativeItems(CreativeModeTabs.TOOLS_AND_UTILITIES, output::accept));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(
                output -> FrenchieRegistry.creativeItems(CreativeModeTabs.FOOD_AND_DRINKS, output::accept));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, selection) -> {
            DeliveryDialog.register(dispatcher);
            FrenchieCommands.register(dispatcher);
        });
        PayloadTypeRegistry.serverboundPlay().register(PutDownFrenchiePayload.TYPE, PutDownFrenchiePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DeliveryPopupPayload.TYPE, DeliveryPopupPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OwnerMenuPayload.TYPE, OwnerMenuPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PutDownFrenchiePayload.TYPE,
                (payload, context) -> PutDownFrenchiePayload.handle(context.player()));
        FabricGameplayEvents.register();
    }
}
