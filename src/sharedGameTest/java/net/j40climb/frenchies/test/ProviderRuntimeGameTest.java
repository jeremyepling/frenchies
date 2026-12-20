package net.j40climb.frenchies.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.Optional;

/** Verify installed mod metadata independently of test registration gates. */
final class ProviderRuntimeGameTest {
    static void verify(GameTestHelper helper) {
        var expected = JsonParser.parseString(System.getenv("FRENCHIES_PROVIDER_EXPECTATIONS")).getAsJsonObject();
        var loaded = new JsonObject();
        for (var entry : expected.entrySet()) {
            String id = entry.getKey();
            Optional<String> version = loadedVersion(id);
            helper.assertTrue(version.isPresent() == entry.getValue().getAsBoolean(),
                    "Unexpected " + id + " runtime: " + version.orElse("absent"));
            version.ifPresent(value -> loaded.addProperty(id, value));
        }
        LogUtils.getLogger().info("Frenchies optional provider runtime: {}", loaded);
        helper.succeed();
    }

    private static Optional<String> loadedVersion(String id) {
        //? if neoforge {
        return net.neoforged.fml.ModList.get().getModContainerById(id)
                .map(mod -> mod.getModInfo().getVersion().toString());
        //?} else {
        /*return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(id)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString());
        *///?}
    }
}
