package net.j40climb.frenchies.common.entity.frenchie.delivery;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.Journal;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Optional;

/** A small journal page that leaves the dog and its surroundings visible. */
public final class DeliveryScreen extends Screen {
    private static final int PAD = 10;
    private static final int ROW = 19;

    private final DeliveryPopupPayload data;
    private final Optional<Address> address;
    private final Component description;
    private int left, top, cardWidth, cardHeight, footer, inset;
    private int addressWidth, dimensionY, arrivalY;
    private int page, pages;
    private boolean brindle;

    private record Address(Component recipient, Component dimension, Component arrival) {}

    public DeliveryScreen(DeliveryPopupPayload data) {
        super(label(data.preview().isPresent() ? "confirm_title" : "title"));
        this.data = data;
        address = data.preview().map(preview -> {
            // On 1.21.1 Screen.minecraft is assigned later, when the screen is initialized.
            var locale = Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-'));
            var clock = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale);
            String arrival = clock.format(ZonedDateTime.now().plusSeconds(preview.seconds()));
            var name = preview.destination().label().copy().withStyle(ChatFormatting.BOLD);
            var dimension = preview.dimension();
            return new Address(label("address", name),
                    Component.translatableWithFallback(dimension.toLanguageKey("dimension"), dimension.toString()),
                    label("eta", duration(preview.seconds()), arrival));
        });
        description = address.<Component>map(a -> Component.empty().append(a.recipient()).append("\n")
                .append(a.dimension()).append("\n").append(a.arrival()))
                .orElseGet(() -> label(data.choices().isEmpty() ? "no_destinations" : "instructions"));
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("frenchie.frenchies.delivery." + key, args);
    }

    private static Component duration(int seconds) {
        if (seconds < 60) return label("seconds", seconds);
        int minutes = seconds / 60;
        if (minutes < 60) return label("minutes", minutes, seconds % 60);
        return label("hours", minutes / 60, minutes % 60, seconds % 60);
    }

    @Override
    protected void init() {
        if (minecraft.level != null) {
            for (var entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof FrenchieEntity dog && dog.getUUID().equals(data.dog())) {
                    brindle = dog.getVariant() == FrenchieVariant.BRINDLE;
                    break;
                }
            }
        }
        cardWidth = Math.min(address.isPresent() ? 232 : 212, width - 12);
        left = (width - cardWidth) / 2;
        inset = address.isPresent() ? 16 : PAD;
        int inside = cardWidth - inset * 2;
        int x = left + inset;
        if (address.isPresent()) {
            Address lines = address.get();
            addressWidth = inside;
            dimensionY = 37 + font.wordWrapHeight(lines.recipient(), addressWidth) + 5;
            arrivalY = dimensionY + font.wordWrapHeight(lines.dimension(), addressWidth) + 18;
            int actionsY = arrivalY + font.wordWrapHeight(lines.arrival(), inside) + 20;
            cardHeight = actionsY + 20 + 14;
            top = (height - cardHeight) / 2;
            footer = top + actionsY;
            var send = label("confirm");
            int limit = (inside - 6) / 2;
            int cancelWidth = Math.min(limit, Math.max(58, font.width(CommonComponents.GUI_CANCEL) + 16));
            int sendWidth = Math.min(limit, Math.max(58, font.width(send) + 16));
            button(x, footer, cancelWidth, 20, CommonComponents.GUI_CANCEL, this::onClose);
            button(x + cancelWidth + 6, footer, sendWidth, 20, send.copy().withStyle(ChatFormatting.BOLD),
                    () -> respond("send " + data.preview().orElseThrow().destination().address()));
            return;
        }
        int bodyEnd = 37 + font.wordWrapHeight(description, inside) + 5;
        int perPage = Math.clamp((height - bodyEnd - 37) / ROW, 1, 4);
        int count = data.choices().size();
        pages = Math.max(1, (count + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        int first = page * perPage;
        int last = Math.min(count, first + perPage);
        cardHeight = bodyEnd + Math.min(perPage, count) * ROW + (pages > 1 ? 31 : 10);
        top = (height - cardHeight) / 2;
        int y = top + bodyEnd;
        for (int i = first; i < last; i++) {
            var choice = data.choices().get(i);
            button(x, y, inside, 16, choice.label(), () -> respond("choose " + choice.address()));
            y += ROW;
        }
        footer = top + cardHeight - 24;
        if (pages > 1) {
            int end = left + cardWidth - PAD;
            var prev = button(end - 38, footer, 17, 16, Component.literal("<"), () -> changePage(-1));
            prev.active = page > 0;
            prev.setTooltip(Tooltip.create(Component.translatable("gui.recipebook.previous_page")));
            var next = button(end - 17, footer, 17, 16, Component.literal(">"), () -> changePage(1));
            next.active = page < pages - 1;
            next.setTooltip(Tooltip.create(Component.translatable("gui.recipebook.next_page")));
        }
    }

    private void changePage(int delta) {
        page += delta;
        rebuildWidgets();
    }

    private Button button(int x, int y, int w, int h, Component message, Runnable action) {
        return addRenderableWidget(Journal.button(font, x, y, w, h, message, action));
    }

    @Override
    public Component getNarrationMessage() {
        return Component.empty().append(title).append(". ").append(description);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        int right = left + cardWidth;
        var journal = Journal.current();
        journal.page(g, left, top, cardWidth, cardHeight);
        int stampX = right - inset - 22, stampY = top + 7;
        g.fill(stampX + 1, stampY, stampX + 21, stampY + 21, journal.accent);
        g.fill(stampX, stampY + 1, stampX + 22, stampY + 20, journal.accent);
        for (int i = 3; i < 20; i += 4) {
            g.fill(stampX + i, stampY, stampX + i + 2, stampY + 1, journal.paper);
            g.fill(stampX + i, stampY + 20, stampX + i + 2, stampY + 21, journal.paper);
            g.fill(stampX, stampY + i, stampX + 1, stampY + i + 2, journal.paper);
            g.fill(stampX + 21, stampY + i, stampX + 22, stampY + i + 2, journal.paper);
        }
        g.fill(stampX + 3, stampY + 3, stampX + 19, stampY + 18, 0xFFF6E3CA);
        Journal.face(g, stampX + 3, stampY + 2, brindle);
        int x = left + inset;
        int inside = cardWidth - 2 * inset;
        journal.heading(g, font, title, left + cardWidth / 2, top + 10, inside - 50, false, brindle);
        journal.rule(g, x, top + 32, inside);
        if (address.isPresent()) {
            Address lines = address.get();
            g.textWithWordWrap(font, lines.recipient(), x, top + 37, addressWidth, journal.ink, false);
            g.textWithWordWrap(font, lines.dimension(), x, top + dimensionY, addressWidth, journal.accent, false);
            g.textWithWordWrap(font, lines.arrival(), x, top + arrivalY, inside, journal.ink, false);
        } else {
            g.textWithWordWrap(font, description, x, top + 37, inside, journal.ink, false);
        }
        if (address.isPresent() || pages > 1) {
            journal.rule(g, x, footer - (address.isPresent() ? 10 : 4), inside);
        }
        if (pages > 1) {
            String number = (page + 1) + "/" + pages;
            g.text(font, number, right - PAD - 42 - font.width(number), footer + 4, journal.ink, false);
        }
    }

    private void respond(String command) {
        if (minecraft.player != null) minecraft.player.connection.sendCommand("frenchiedelivery " + data.dog() + " " + command);
        minecraft.setScreen(null);
    }

    @Override
    public void onClose() {
        respond("dismiss");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
