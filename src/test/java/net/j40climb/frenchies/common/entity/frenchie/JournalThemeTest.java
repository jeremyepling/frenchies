package net.j40climb.frenchies.common.entity.frenchie;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class JournalThemeTest {
    @Test
    void automaticUsesTheWorldClockEveryDay(@TempDir Path config) {
        var theme = new JournalTheme(config);
        assertEquals("auto", theme.key());
        assertFalse(theme.dark(12999));
        assertTrue(theme.dark(13000));
        assertTrue(theme.dark(22999));
        assertFalse(theme.dark(23000));
        assertTrue(theme.dark(24000 + 18000));
    }

    @Test
    void manualChoicesSurviveRestartAndOverrideTime(@TempDir Path config) {
        var theme = new JournalTheme(config);
        theme.cycle();
        assertFalse(new JournalTheme(config).dark(18000));
        theme.cycle();
        assertTrue(new JournalTheme(config).dark(6000));
        theme.cycle();
        assertEquals("auto", new JournalTheme(config).key());
    }
}
