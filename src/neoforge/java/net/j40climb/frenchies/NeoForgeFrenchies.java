package net.j40climb.frenchies;

import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenuPayload;
//? if >=26.1 {
import net.j40climb.frenchies.compat.create.CreateFarmersDelightCompat;
//?}
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryDialog;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryPopupPayload;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.networking.PutDownFrenchiePayload;
import net.j40climb.frenchies.common.entity.frenchie.recall.FrenchieCommands;
import net.j40climb.frenchies.setup.FrenchieRegistry;
//? if >=26.1 {
import net.j40climb.frenchies.setup.WaystonesCompat;
//?}
import net.j40climb.frenchies.test.CompanionTests;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Arrays;

@Mod(Frenchies.MOD_ID)
public final class NeoForgeFrenchies {
    public NeoForgeFrenchies(IEventBus bus) {
        CompanionSettings.load(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get());
        FrenchieRegistry.bootstrap();
        FrenchieRegistry.bind(bus);
        //? if <26.1 {
        /*bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(FrenchieRegistry::registerCauldronWashing));
        *///?}
        //? if >=26.1 {
        if (ModList.get().isLoaded("waystones")) {
            WaystonesCompat.register();
        }
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            net.j40climb.frenchies.compat.create.ExerciseWheel.register(bus);
        }
        bus.addListener(CreateFarmersDelightCompat::addRecipePack);
        //?}
        bus.addListener(NeoForgeFrenchies::networking);
        bus.addListener(NeoForgeFrenchies::attributes);
        bus.addListener(NeoForgeFrenchies::creativeTabs);
        //? if >=26.1 {
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(DogBackpackIntegration::initialize));
        //?}
        NeoForge.EVENT_BUS.addListener(NeoForgeFrenchies::commands);
        if (Arrays.asList(System.getProperty("neoforge.enabledGameTestNamespaces", "").split(",")).contains(Frenchies.MOD_ID)) {
            //? if >=26.1 {
            bus.addListener((RegisterGameTestsEvent event) ->
                    new CompanionTests(event::registerEnvironment, event::registerTest).register());
            //?} else {
            /*bus.addListener((RegisterGameTestsEvent event) -> event.register(CompanionTests.Generator.class));
            *///?}
        }
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(FrenchieRegistry.FRENCHIE.get(), FrenchieEntity.createAttributes().build());
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        FrenchieRegistry.creativeItems(event.getTabKey(), event::accept);
    }

    private static void commands(RegisterCommandsEvent event) {
        DeliveryDialog.register(event.getDispatcher());
        FrenchieCommands.register(event.getDispatcher());
    }

    private static void networking(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(PutDownFrenchiePayload.TYPE, PutDownFrenchiePayload.STREAM_CODEC,
                (payload, context) -> PutDownFrenchiePayload.handle((ServerPlayer) context.player()));
        //? if >=26.1 {
        registrar.versioned("2").playToClient(DeliveryPopupPayload.TYPE, DeliveryPopupPayload.STREAM_CODEC);
        registrar.playToClient(OwnerMenuPayload.TYPE, OwnerMenuPayload.STREAM_CODEC);
        //?} else {
        /*registrar.versioned("2").playToClient(DeliveryPopupPayload.TYPE, DeliveryPopupPayload.STREAM_CODEC,
                (packet, context) -> net.j40climb.frenchies.setup.FrenchieClient.openDelivery(packet));
        registrar.playToClient(OwnerMenuPayload.TYPE, OwnerMenuPayload.STREAM_CODEC,
                (packet, context) -> net.j40climb.frenchies.setup.FrenchieClient.openOwnerMenu(packet));
        *///?}
    }
}
