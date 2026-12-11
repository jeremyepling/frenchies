package net.j40climb.frenchies.common.entity.frenchie;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

/** Loaded at startup. Companion behavior choices are made on the logical server. */
public final class CompanionSettings {
    private static Properties options = new Properties();

    private CompanionSettings() {}

    public static void load(Path directory) {
        var file = directory.resolve("frenchies.properties");
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(directory);
                Files.writeString(file, """
                        # Frenchie companion behaviors. Restart the server or game after editing.
                        automaticAdventureOutfits=true
                        miningHelmetDynamicLight=true
                        snowAccumulation=true
                        weatherReactions=true
                        visibleSnow=true
                        thunderFear=true
                        automaticHerding=true
                        fallReactions=true
                        ambientCompanionship=true
                        sideSleeping=true
                        lavaReactions=true
                        stickRetrieval=true
                        villageDoghouses=true
                        toyBasketInteractions=true
                        agilityEquipment=true
                        exerciseWheelRpm=8
                        exerciseWheelCapacity=64
                        tetherPost=true
                        """, StandardOpenOption.CREATE_NEW);
            }
            var loaded = new Properties();
            try (var reader = Files.newBufferedReader(file)) {
                loaded.load(reader);
            }
            options = loaded;
        } catch (IOException | IllegalArgumentException ex) {
            options = new Properties();
            LogUtils.getLogger().warn("Could not load Frenchie settings from {}. Using defaults.", file, ex);
        }
    }

    private static int positiveInt(String key, int fallback, int maximum) {
        try {
            return Math.clamp(Integer.parseInt(options.getProperty(key, Integer.toString(fallback)).trim()), 1, maximum);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public static int exerciseWheelRpm() { return positiveInt("exerciseWheelRpm", 8, 256); }
    public static int exerciseWheelCapacity() { return positiveInt("exerciseWheelCapacity", 64, 65536); }

    private static boolean enabled(String key) {
        return !"false".equalsIgnoreCase(options.getProperty(key, "true").trim());
    }

    public static boolean automaticAdventureOutfits() { return enabled("automaticAdventureOutfits"); }
    public static boolean miningHelmetDynamicLight() { return enabled("miningHelmetDynamicLight"); }
    public static boolean snowAccumulation() { return enabled("snowAccumulation"); }
    public static boolean weatherReactions() { return enabled("weatherReactions"); }
    public static boolean visibleSnow() { return enabled("visibleSnow"); }
    public static boolean thunderFear() { return enabled("thunderFear"); }
    public static boolean automaticHerding() { return enabled("automaticHerding"); }
    public static boolean fallReactions() { return enabled("fallReactions"); }
    public static boolean ambientCompanionship() { return enabled("ambientCompanionship"); }
    public static boolean sideSleeping() { return enabled("sideSleeping"); }
    public static boolean lavaReactions() { return enabled("lavaReactions"); }
    public static boolean stickRetrieval() { return enabled("stickRetrieval"); }
    public static boolean villageDoghouses() { return enabled("villageDoghouses"); }
    public static boolean toyBasketInteractions() { return enabled("toyBasketInteractions"); }
    public static boolean agilityEquipment() { return enabled("agilityEquipment"); }
    public static boolean tetherPost() { return enabled("tetherPost"); }
}
