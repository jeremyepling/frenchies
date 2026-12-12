package net.j40climb.frenchies.setup;

import com.mojang.logging.LogUtils;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;

import java.lang.reflect.Method;

@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT)
public final class CreateAdaptedClientCompat {
    private CreateAdaptedClientCompat() {}

    @SubscribeEvent
    public static void registerTrainHatInfo(AddClientReloadListenersEvent event) {
        var create = ModList.get().getModContainerById("create");
        if (create.isEmpty() || !create.get().getModInfo().getVersion().toString().equals("6.0.11-adapted-1.31")) return;

        // These Create: Adapted builds ship the native loader without registering it.
        try {
            var hatState = Class.forName("com.simibubi.create.content.equipment.hats.CreateHatRenderState");
            var hatType = hatState.getMethod("create$getHatType");
            FrenchieRenderState.setConductorHatCheck(state -> isConductorHat(hatType, state));

            var loader = Class.forName("com.simibubi.create.content.trains.schedule.hat.TrainHatInfoReloadListener");
            var listener = (ResourceManagerReloadListener) loader.getField("LISTENER").get(null);
            if (event.getRegistry().containsValue(listener)) return;

            ResourceManagerReloadListener frenchieHatInfo = resources -> {
                // The port's imported vanilla placements use older model paths. Load the Frenchie placement only.
                var frenchieResources = new FallbackResourceManager(PackType.CLIENT_RESOURCES, Frenchies.MOD_ID);
                resources.listPacks().forEach(frenchieResources::push);
                listener.onResourceManagerReload(frenchieResources);
            };
            event.addListener(Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "create_train_hat_info"), frenchieHatInfo);
        } catch (ReflectiveOperationException | LinkageError error) {
            LogUtils.getLogger().warn("Could not load Create train hat placements", error);
        }
    }

    private static boolean isConductorHat(Method hatType, FrenchieRenderState state) {
        if (!hatType.getDeclaringClass().isInstance(state)) return false;
        try {
            return (int) hatType.invoke(state) == 1;
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
}
