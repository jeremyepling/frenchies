package net.j40climb.frenchies.common.entity.frenchie.owner;

import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.client.gui.screens.Screen;
import net.j40climb.frenchies.common.entity.frenchie.Journal;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class OwnerScreen extends Screen {
    private final OwnerMenuPayload data;
    private final List<OwnerMenu.Action> actions;
    private final Component status;
    private int left, top, panelWidth, panelHeight, statusY, ruleY;
    private boolean showPortrait;

    public OwnerScreen(OwnerMenuPayload data) {
        super(data.name());
        this.data = data;
        actions = (data.actions() & OwnerMenu.Action.PUT_DOWN.bit()) != 0 ? List.of(OwnerMenu.Action.PUT_DOWN)
                : Arrays.stream(OwnerMenu.Action.values()).filter(action ->
                        (data.actions() & action.bit()) != 0 || switch (action) {
                            case FOLLOW, SIT, STAY, CARRY -> true;
                            default -> false;
                        }).toList();
        status = data.status();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 14, 260);
        int rows = (actions.size() + 1) / 2;
        int statusHeight = font.wordWrapHeight(status, panelWidth - 24);
        int baseHeight = 70 + statusHeight + rows * 23;
        showPortrait = actions.get(0) != OwnerMenu.Action.PUT_DOWN && baseHeight + 26 <= height - 4;
        panelHeight = baseHeight + (showPortrait ? 26 : 0);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int buttonWidth = actions.size() == 1 ? panelWidth - 16 : (panelWidth - 20) / 2;
        statusY = top + (showPortrait ? 52 : 26);
        ruleY = statusY + statusHeight + 4;
        int y = ruleY + 5;
        for (int i = 0; i < actions.size(); i++) {
            var action = actions.get(i);
            var button = Journal.button(font, left + 8 + i % 2 * (buttonWidth + 4), y + i / 2 * 23,
                    buttonWidth, 20, OwnerMenu.label(action.key()), () -> choose(action));
            button.active = (data.actions() & action.bit()) != 0;
            addRenderableWidget(button);
        }
        addRenderableWidget(Journal.button(font, left + 8, y + rows * 23, panelWidth - 16, 20,
                CommonComponents.GUI_DONE, this::onClose));
    }

    private void choose(OwnerMenu.Action action) {
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand("frenchie owner " + data.dog() + " " + action.key());
        }
        onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        Journal.page(g, left, top, panelWidth, panelHeight);
        int center = left + panelWidth / 2;
        if (showPortrait) {
            // A brindle dog offers the action to switch back to fawn.
            Journal.portrait(g, center, top + 7, (data.actions() & OwnerMenu.Action.FAWN.bit()) != 0);
        }
        Journal.label(g, font, title, center, statusY - 19, panelWidth - 20);
        int x = left + Math.max(12, (panelWidth - font.width(status)) / 2);
        Journal.rule(g, left + 9, ruleY, panelWidth - 18);
        //? if >=26.1 {
        g.textWithWordWrap(font, status, x, statusY, panelWidth - 24, Journal.INK, false);
        //?} else {
        /*g.drawWordWrap(font, status, x, statusY, panelWidth - 24, Journal.INK);
        *///?}
    }

    @Override public Component getNarrationMessage() { return title.copy().append(". ").append(status); }
    @Override public boolean isPauseScreen() { return false; }
}
