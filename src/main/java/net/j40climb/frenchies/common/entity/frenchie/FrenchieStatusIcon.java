package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.Frenchies;
//? if >=26.1 {
import net.minecraft.data.AtlasIds;
//?}
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.network.chat.contents.objects.AtlasSprite;
//?}
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public enum FrenchieStatusIcon {
    COMPASS("compass"), PARCEL("parcel"), CREEPER("creeper"), SLEEP("sleep");

    //? if >=26.1 {
    private final AtlasSprite sprite;

    FrenchieStatusIcon(String path) {
        sprite = new AtlasSprite(AtlasIds.GUI, Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "frenchie/" + path));
    }
    //?} else {
    /*private static final Identifier FONT = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "status");
    private final String glyph;
    FrenchieStatusIcon(String path) {
        glyph = Character.toString(0xE000 + ordinal());
    }
    *///?}

    public static @Nullable FrenchieStatusIcon of(FrenchieEntity dog) {
        if (dog.isWarningFlash()) return CREEPER;
        if (dog.isDeathTracking()) return COMPASS;
        if (dog.isDelivering()) return PARCEL;
        if (dog.isBedtimeBuddy()) return SLEEP;
        return null;
    }

    public Component label(@Nullable Component name) {
        //? if >=26.1 {
        var label = Component.object(sprite);
        //?} else {
        /*var label = Component.empty().append(Component.literal(glyph).withStyle(style -> style.withFont(FONT)));
        *///?}
        if (name != null) label.append(" ").append(name);
        return label;
    }
}
