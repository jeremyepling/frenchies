package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.Frenchies;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
//? if >=26.1 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Shared field journal paper, labels and controls for the owner and courier. */
public final class Journal {
    public static final int INK = 0xFF392633;
    public static final int ACCENT = 0xFF724037;
    private static final int THREAD = 0xFFFFF0D5;
    private static final Identifier PAPER = sprite("owner_panel");
    private static final Identifier LABEL = sprite("journal_label");
    private static final Identifier BUTTON = sprite("journal_button");
    private static final Identifier FOCUS = sprite("journal_focus");
    private static final Identifier DISABLED = sprite("journal_disabled");
    private static final Identifier FAWN = sprite("journal_fawn");
    private static final Identifier BRINDLE = sprite("journal_brindle");

    private Journal() {}

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "frenchie/" + name);
    }

    public static void page(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        // Extend the binding beyond the page to keep the available text area symmetric.
        g.blitSprite(RenderPipelines.GUI_TEXTURED, PAPER, x - 5, y, w + 5, h);
    }

    public static void face(GuiGraphicsExtractor g, int x, int y, boolean brindle) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, brindle ? BRINDLE : FAWN, x, y, 16, 16);
    }

    public static void portrait(GuiGraphicsExtractor g, int center, int y, boolean brindle) {
        face(g, center - 8, y + 2, brindle);
        stitch(g, center - 10, y, 20, 20);
    }

    public static void label(GuiGraphicsExtractor g, Font font, Component title, int center, int y, int width) {
        String text = font.plainSubstrByWidth(title.getString(), width - 12);
        int w = font.width(text);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, LABEL, center - w / 2 - 6, y, w + 12, 15);
        g.text(font, text, center - w / 2, y + 4, INK, false);
    }

    public static void rule(GuiGraphicsExtractor g, int x, int y, int width) {
        int middle = x + width / 2;
        g.fill(x, y, middle - 2, y + 1, INK);
        g.fill(middle + 2, y, x + width, y + 1, INK);
    }

    private static void stitch(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        for (int i = 1; i < w - 1; i += 5) {
            int end = x + Math.min(i + 3, w - 1);
            g.fill(x + i, y, end, y + 1, THREAD);
            g.fill(x + i, y + h - 1, end, y + h, THREAD);
        }
        for (int i = 2; i < h - 1; i += 5) {
            int end = y + Math.min(i + 3, h - 1);
            g.fill(x, y + i, x + 1, end, THREAD);
            g.fill(x + w - 1, y + i, x + w, end, THREAD);
        }
    }

    public static Button button(Font font, int x, int y, int w, int h, Component message, Runnable action) {
        String full = message.getString();
        boolean truncate = font.width(message) > w - 6;
        Component text = truncate ? Component.literal(font.plainSubstrByWidth(full, w - 6 - font.width("…")) + "…") : message;
        var button = new Button(x, y, w, h, message, b -> action.run(), narration -> narration.get()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
                boolean focus = active && (isHovered() || isFocused());
                var background = !active ? DISABLED : focus ? FOCUS : BUTTON;
                g.blitSprite(RenderPipelines.GUI_TEXTURED, background, x, y, w, h);
                if (focus) stitch(g, x - 1, y - 1, w + 2, h + 2);
                g.text(font, text, x + (w - font.width(text)) / 2, y + (h - font.lineHeight + 1) / 2,
                        active ? INK : 0xFF674A43, false);
            }
        };
        if (truncate) button.setTooltip(Tooltip.create(message));
        return button;
    }
}
