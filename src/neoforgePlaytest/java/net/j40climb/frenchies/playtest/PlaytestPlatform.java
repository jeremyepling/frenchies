package net.j40climb.frenchies.playtest;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.j40climb.frenchies.Frenchies;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;

@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT)
public final class PlaytestPlatform {
    static void use(Minecraft mc) {
        KeyMapping.click(mc.options.keyUse.getKey());
    }

    static boolean isLoaded(String id) { return ModList.get().isLoaded(id); }

    static String loadedVersion(String id) {
        return ModList.get().getModContainerById(id)
                .map(mod -> mod.getModInfo().getVersion().toString()).orElse(null);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) { Playtest.tick(); }

    @SubscribeEvent
    public static void afterFrame(RenderFrameEvent.Post event) {
        Playtest.afterFrame();
        CompanionIconsPlaytest.afterFrame();
        ToyChargePlaytest.afterFrame();
    }

    @SubscribeEvent
    public static void sound(PlaySoundSourceEvent event) { RestPosePlaytest.hearSnore(event.getSound()); }
}
