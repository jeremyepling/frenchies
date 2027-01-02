package net.j40climb.frenchies.test;

import java.util.Arrays;
import net.j40climb.frenchies.Frenchies;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

//? if >=26.1 {
@EventBusSubscriber(modid = Frenchies.MOD_ID)
//?} else {
/*@EventBusSubscriber(modid = Frenchies.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
*///?}
public final class GameTestRegistration {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        var namespaces = System.getProperty("neoforge.enabledGameTestNamespaces", "").split(",");
        if (!Arrays.asList(namespaces).contains(Frenchies.MOD_ID)) return;
        //? if >=26.1 {
        new CompanionTests(event::registerEnvironment, event::registerTest).register();
        //?} else {
        /*event.register(CompanionTests.Generator.class);
        *///?}
    }
}
