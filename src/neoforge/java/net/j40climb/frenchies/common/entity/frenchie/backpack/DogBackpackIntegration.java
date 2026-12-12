package net.j40climb.frenchies.common.entity.frenchie.backpack;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.fml.ModList;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
//?}

public final class DogBackpackIntegration {
    //? if >=26.1 {
    public static final String HANDLER = "frenchies:dog_backpack";
    private static final String BACKPACKS = "sophisticatedbackpacks";
    private static final String CORE = "sophisticatedcore";
    private static boolean enabled;
    private static ItemDisplayContext displayContext = ItemDisplayContext.NONE;

    private DogBackpackIntegration() {}

    public static void initialize() {
        enabled = supports(BACKPACKS, "3.26.23") && supports(CORE, "1.5.44");
        if (enabled) {
            displayContext = ItemDisplayContext.valueOf("SOPHISTICATEDBACKPACKS_WORN");
            SophisticatedDogBackpack.register();
        }
    }

    private static boolean supports(String modId, String minimum) {
        return ModList.get().getModContainerById(modId)
                .filter(mod -> mod.getModInfo().getVersion().compareTo(new DefaultArtifactVersion(minimum)) >= 0)
                .isPresent();
    }

    public static boolean enabled() {
        return enabled;
    }

    static boolean isBackpack(ItemStack stack) {
        return enabled && SophisticatedDogBackpack.isBackpack(stack);
    }

    static ItemDisplayContext displayContext() {
        return displayContext;
    }

    static void open(ServerPlayer owner, FrenchieEntity dog) {
        if (enabled) SophisticatedDogBackpack.open(owner, dog);
    }

    static void close(ServerPlayer owner, FrenchieEntity dog) {
        if (enabled) SophisticatedDogBackpack.close(owner, dog);
    }

    public static boolean isProviderPayload(CustomPacketPayload payload) {
        if (!enabled) return false;
        String namespace = payload.type().id().getNamespace();
        return namespace.equals(BACKPACKS) || namespace.equals(CORE);
    }

    public static boolean shouldHandle(CustomPacketPayload payload, ServerPlayer player) {
        return SophisticatedDogBackpack.shouldHandle(payload, player);
    }
    //?} else {
    /*private DogBackpackIntegration() {}

    static boolean enabled() { return false; }
    static boolean isBackpack(ItemStack stack) { return false; }
    static ItemDisplayContext displayContext() { return ItemDisplayContext.NONE; }
    static void open(ServerPlayer owner, FrenchieEntity dog) {}
    static void close(ServerPlayer owner, FrenchieEntity dog) {}
    *///?}
}
