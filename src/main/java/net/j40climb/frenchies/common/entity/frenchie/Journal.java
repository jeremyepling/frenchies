package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.Frenchies;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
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
public enum Journal {
    LIGHT("", 0xFF392633, 0xFF724037, 0xFF674A43, 0xFFDBB995),
    DARK("_dark", 0xFFFFE8CA, 0xFFE3A576, 0xFFB59D99, 0xFF302630);

    public final int ink, accent, paper;
    private final int muted;
    private final Identifier panel, button, focus, disabled;
    private static final Identifier FAWN = sprite("journal_fawn");
    private static final Identifier BRINDLE = sprite("journal_brindle");

    Journal(String suffix, int ink, int accent, int muted, int paper) {
        this.ink = ink;
        this.accent = accent;
        this.muted = muted;
        this.paper = paper;
        panel = sprite("owner_panel" + suffix);
        button = sprite("journal_button" + suffix);
        focus = sprite("journal_focus" + suffix);
        disabled = sprite("journal_disabled" + suffix);
    }

    public static final JournalTheme THEME = new JournalTheme(Minecraft.getInstance().gameDirectory.toPath().resolve("config"));

    public static Journal current() {
        var level = Minecraft.getInstance().level;
        return THEME.dark(level == null ? 0 : level.getDefaultClockTime()) ? DARK : LIGHT;
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "frenchie/" + name);
    }

    public void page(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        // Extend the binding beyond the page to keep the available text area symmetric.
        g.blitSprite(RenderPipelines.GUI_TEXTURED, panel, x - 5, y, w + 5, h);
    }

    public static void face(GuiGraphicsExtractor g, int x, int y, boolean brindle) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, brindle ? BRINDLE : FAWN, x, y, 16, 16);
    }

    /** Reserve room for the optional portrait and center the entire header as one unit. */
    public void heading(GuiGraphicsExtractor g, Font font, Component title, int center, int y, int width,
                        boolean portrait, boolean brindle) {
        int gap = portrait ? 22 : 0;
        int available = width - gap;
        var text = Component.literal(title.getString()).withStyle(ChatFormatting.BOLD);
        if (font.width(text) > available) {
            var dots = Component.literal("…").withStyle(ChatFormatting.BOLD);
            var clipped = font.substrByWidth(text, available - font.width(dots));
            //? if >=26.4 {
            /*String prefix = clipped.getString(text.getString().length());
            *///?} else {
            String prefix = clipped.getString();
            //?}
            text = Component.literal(prefix).withStyle(ChatFormatting.BOLD).append(dots);
        }
        float scale = Math.min(1.5F, (float) available / Math.max(1, font.width(text)));
        int left = center - (gap + Math.round(font.width(text) * scale)) / 2;
        if (portrait) face(g, left, y, brindle);
        int top = y + (16 - Math.round(8 * scale)) / 2;
        var pose = g.pose();
        //? if >=26.1 {
        pose.pushMatrix();
        pose.translate(left + gap, top);
        pose.scale(scale, scale);
        //?} else {
        /*pose.pushPose();
        pose.translate(left + gap, top, 0);
        pose.scale(scale, scale, 1);
        *///?}
        g.text(font, text, 0, 0, ink, false);
        //? if >=26.1 {
        pose.popMatrix();
        //?} else {
        /*pose.popPose();
        *///?}
    }

    public void rule(GuiGraphicsExtractor g, int x, int y, int width) {
        int middle = x + width / 2;
        g.fill(x, y, middle - 2, y + 1, accent);
        g.fill(middle + 2, y, x + width, y + 1, accent);
    }

    public static Button button(Font font, int x, int y, int w, int h, Component message, Runnable action) {
        String full = message.getString();
        boolean truncate = font.width(message) > w - 6;
        Component text = truncate ? Component.literal(font.plainSubstrByWidth(full, w - 6 - font.width("…")) + "…") : message;
        var button = new Button(x, y, w, h, message, b -> action.run(), narration -> narration.get()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
                boolean focus = active && (isHovered() || isFocused());
                var journal = current();
                var background = !active ? journal.disabled : focus ? journal.focus : journal.button;
                g.blitSprite(RenderPipelines.GUI_TEXTURED, background, x, y, w, h);
                if (focus) g.outline(x - 1, y - 1, w + 2, h + 2, journal.ink);
                g.text(font, text, x + (w - font.width(text)) / 2, y + (h - font.lineHeight + 1) / 2,
                        active ? journal.ink : journal.muted, false);
            }
        };
        if (truncate) button.setTooltip(Tooltip.create(message));
        return button;
    }
}
