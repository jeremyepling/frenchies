package net.j40climb.frenchies.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsPlatform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

import java.util.List;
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
        boolean backpacks = expected.get("sophisticatedbackpacks").getAsBoolean();
        boolean create = expected.get("create").getAsBoolean();
        helper.assertTrue(DogBackpackIntegration.enabled() == backpacks,
                "Dog backpack availability must match Sophisticated Backpacks");
        helper.assertTrue(LogisticsPlatform.available() == create,
                "Frenchie logistics availability must match Create");
        var server = helper.getLevel().getServer();
        //? if >=26.4 {
        /*var source = net.minecraft.commands.ParseContext.of(server.createCommandSourceStack(helper.getLevel()));
        var box = server.getCommands().parseBox();
        var children = box.getSmartUsage(box.parse("frenchie", source), source).keySet();
        *///?} else {
        var source = server.createCommandSourceStack();
        var children = server.getCommands().getDispatcher().getRoot().getChild("frenchie").getChildren();
        //?}
        var owner = children.stream().filter(node -> node.getName().equals("owner")).findFirst().orElseThrow();
        var logistics = children.stream().filter(node -> node.getName().equals("logistics")).findFirst().orElse(null);
        var dog = owner.getChild("dog");
        helper.assertTrue(dog != null && dog.canUse(source) && dog.getChild("follow") != null,
                "Missing base Frenchie owner commands");
        for (String action : List.of("open_backpack", "remove_backpack", "pause_job", "resume_job")) {
            boolean available = action.endsWith("_backpack") ? backpacks : create;
            var node = dog.getChild(action);
            helper.assertTrue(available ? node != null && node.canUse(source) && node.getCommand() != null : node == null,
                    "Unexpected /frenchie owner <dog> " + action + " registration, expected available=" + available);
        }
        if (create) {
            var ownerClear = dog.getChild("clear_route").getChild("route");
            var logisticsClear = logistics.getChild("clear").getChild("dog").getChild("route");
            helper.assertTrue(ownerClear != null && ownerClear.getCommand() != null
                            && dog.getChild("clear_route").canUse(source)
                            && logisticsClear != null && logisticsClear.getCommand() != null
                            && logistics.canUse(source),
                    "Create must expose both Frenchie route clearing commands");
            helper.assertTrue(dog.getChild("recover") == null, "Retired cargo command visible with Create");
        } else {
            helper.assertTrue(dog.getChild("clear_route") == null
                            && logistics == null,
                    "Create route commands visible without Create");
            var recover = dog.getChild("recover").getChild("route");
            helper.assertTrue(recover != null && recover.getCommand() != null && dog.getChild("recover").canUse(source),
                    "Missing generic owner recovery command for retired cargo");
        }
        var wheel = Identifier.fromNamespaceAndPath("frenchies", "exercise_wheel");
        helper.assertTrue(BuiltInRegistries.BLOCK.getOptional(wheel).isPresent() == create,
                "Exercise wheel block registration must match Create");
        helper.assertTrue(BuiltInRegistries.ITEM.getOptional(wheel).isPresent() == create,
                "Exercise wheel item registration must match Create");
        helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(wheel).isPresent() == create,
                "Exercise wheel block entity registration must match Create");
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
