package net.j40climb.frenchies.playtest;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class PlaytestPlatform implements ClientModInitializer {
    static void use(Minecraft mc) {
        //? if >=26.1 {
        KeyMapping.click(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(mc.options.keyUse));
        //?} else {
        /*KeyMapping.click(net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(mc.options.keyUse));
        *///?}
    }

    static boolean isLoaded(String id) { return FabricLoader.getInstance().isModLoaded(id); }

    static String loadedVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse(null);
    }

    public static void afterFrame() {
        Playtest.afterFrame();
        CompanionIconsPlaytest.afterFrame();
        ToyChargePlaytest.afterFrame();
    }

    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> Playtest.tick());
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            //? if <26.4 {
            client.getSoundManager().addListener((sound, event, range) -> RestPosePlaytest.hearSnore(sound));
            //?} else {
            /*client.getSoundManager().addListener((sound, event, range, relative) -> RestPosePlaytest.hearSnore(sound));
            *///?}
        });
    }
}
