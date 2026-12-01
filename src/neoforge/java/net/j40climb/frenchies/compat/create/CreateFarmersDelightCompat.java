package net.j40climb.frenchies.compat.create;

import net.j40climb.frenchies.Frenchies;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class CreateFarmersDelightCompat {
    private static final Identifier RECIPE_PACK =
            Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "datapacks/create_farmers_delight");
    private static final String CREATE_VERSION = "6.0.11-adapted-1.31";
    private static final String FARMERS_DELIGHT_VERSION = "1.3.4-3";

    private CreateFarmersDelightCompat() {}

    public static void addRecipePack(AddPackFindersEvent event) {
        String minecraft = SharedConstants.getCurrentVersion().id();
        if (event.getPackType() != PackType.SERVER_DATA
                || !(minecraft.equals("26.1.2") || minecraft.equals("26.3"))
                || !hasVersion("create", CREATE_VERSION)
                || !hasVersion("farmersdelight", FARMERS_DELIGHT_VERSION)) {
            return;
        }

        // Keep the provider recipe IDs and give the corrected data priority over the original mod packs.
        event.addPackFinders(RECIPE_PACK, PackType.SERVER_DATA,
                Component.literal("Create and Farmer's Delight recipe compatibility"),
                PackSource.BUILT_IN, true, Pack.Position.TOP);
    }

    private static boolean hasVersion(String modId, String exactVersion) {
        return ModList.get().getModContainerById(modId)
                .filter(mod -> exactVersion.equals(mod.getModInfo().getVersion().toString()))
                .isPresent();
    }
}
