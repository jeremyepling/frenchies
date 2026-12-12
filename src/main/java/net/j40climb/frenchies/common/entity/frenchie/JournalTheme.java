package net.j40climb.frenchies.common.entity.frenchie;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Local preference shared by the owner and delivery screens. */
public final class JournalTheme {
    private enum Mode { AUTO, LIGHT, DARK }

    private final Path file;
    private Mode mode = Mode.AUTO;

    JournalTheme(Path directory) {
        file = directory.resolve("frenchies-journal.txt");
        try {
            if (Files.isRegularFile(file)) {
                mode = Mode.valueOf(Files.readString(file).strip().toUpperCase(Locale.ROOT));
            }
        } catch (IOException | IllegalArgumentException ex) {
            LogUtils.getLogger().warn("Could not read {}. Using automatic journal colors.", file, ex);
        }
    }

    public String key() {
        return mode.name().toLowerCase(Locale.ROOT);
    }

    public void cycle() {
        mode = switch (mode) {
            case AUTO -> Mode.LIGHT;
            case LIGHT -> Mode.DARK;
            case DARK -> Mode.AUTO;
        };
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, key());
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Could not save journal colors to {}", file, ex);
        }
    }

    boolean dark(long time) {
        long tick = Math.floorMod(time, 24000L);
        return switch (mode) {
            case AUTO -> tick >= 13000 && tick < 23000;
            case LIGHT -> false;
            case DARK -> true;
        };
    }
}
