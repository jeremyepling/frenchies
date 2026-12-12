package net.j40climb.frenchies.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class CopyUpgradePrompt {
    private Screen lastUpgradePrompt;

    /** Follow vanilla's backup and file migration only for the runner's disposable copy. */
    void handle(Minecraft mc, Runnable verifyCopy) {
        Screen screen = mc.gui.screen();
        if (screen == null || screen == lastUpgradePrompt) return;
        Component label;
        if (screen instanceof BackupConfirmScreen && (screen.getTitle().equals(Component.translatable("selectWorld.backupQuestion.file_fixing_required"))
                || screen.getTitle().equals(Component.translatable("selectWorld.backupQuestion.experimental")))) {
            label = BackupConfirmScreen.BACKUP_AND_JOIN;
        } else if (screen instanceof ConfirmScreen && screen.getTitle().equals(Component.translatable("upgradeWorld.done"))) {
            label = CommonComponents.GUI_YES;
        } else {
            return;
        }
        verifyCopy.run();
        for (var child : screen.children()) {
            if (child instanceof Button button && button.isActive() && label.equals(button.getMessage())) {
                var click = new MouseButtonEvent(button.getX() + button.getWidth() / 2.0,
                        button.getY() + button.getHeight() / 2.0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
                Playtest.require(screen.mouseClicked(click, false), "World upgrade button did not accept click");
                lastUpgradePrompt = screen;
                return;
            }
        }
    }
}
