package net.j40climb.frenchies.common.entity.frenchie.owner;

import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.1 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
import net.j40climb.frenchies.Frenchies;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class OwnerScreen extends Screen {
    private static final Identifier PANEL = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "frenchie/owner_panel");
    private static final int LABEL = 0xFF404040;
    private final OwnerMenuPayload data;
    private final List<OwnerMenu.Action> actions;
    private final Component status;
    private int left, top, panelWidth, panelHeight;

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
        panelWidth = Math.min(width - 8, 260);
        int rows = (actions.size() + 1) / 2;
        int statusHeight = font.wordWrapHeight(status, panelWidth - 24);
        panelHeight = 60 + statusHeight + rows * 21;
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int buttonWidth = actions.size() == 1 ? panelWidth - 16 : (panelWidth - 18) / 2;
        int y = top + 30 + statusHeight;
        for (int i = 0; i < actions.size(); i++) {
            var action = actions.get(i);
            var button = Button.builder(OwnerMenu.label(action.key()), b -> choose(action))
                    .bounds(left + 8 + i % 2 * (buttonWidth + 2), y + i / 2 * 21, buttonWidth, 20).build();
            button.active = (data.actions() & action.bit()) != 0;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + 8, y + rows * 21 + 1, panelWidth - 16, 20).build());
    }

    private void choose(OwnerMenu.Action action) {
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand("frenchie owner " + data.dog() + " " + action.key());
        }
        onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, left, top, panelWidth, panelHeight);
        int statusTop = top + 19;
        int statusBottom = statusTop + font.wordWrapHeight(status, panelWidth - 24) + 7;
        int right = left + panelWidth - 8;
        g.fill(left + 8, statusTop, right, statusBottom, 0xFFFFFFFF);
        g.fill(left + 8, statusTop, right - 1, statusBottom - 1, 0xFF555555);
        g.fill(left + 9, statusTop + 1, right - 1, statusBottom - 1, 0xFF8B8B8B);
        g.text(font, title, left + 8, top + 7, LABEL, false);
        //? if >=26.1 {
        g.textWithWordWrap(font, status, left + 12, statusTop + 3, panelWidth - 24, 0xFF151515, false);
        //?} else {
        /*g.drawWordWrap(font, status, left + 12, statusTop + 3, panelWidth - 24, 0xFF151515);
        *///?}
    }

    @Override public Component getNarrationMessage() { return title.copy().append(". ").append(status); }
    @Override public boolean isPauseScreen() { return false; }
}
