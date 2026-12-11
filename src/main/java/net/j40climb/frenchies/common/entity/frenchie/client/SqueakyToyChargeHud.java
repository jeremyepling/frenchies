package net.j40climb.frenchies.common.entity.frenchie.client;

import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.item.SqueakyToyItem;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class SqueakyToyChargeHud {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "toy_charge");
    private static final int WIDTH = 26;

    private SqueakyToyChargeHud() {}

    public static void draw(GuiGraphicsExtractor gui, DeltaTracker delta) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        //? if <26.3 {
        boolean hidden = minecraft.options.hideGui;
        //?} else {
        /*boolean hidden = minecraft.gui.hud.isHidden();
        *///?}
        if (hidden || player == null || !player.isUsingItem()
                || !player.getUseItem().is(FrenchieRegistry.SQUEAKY_TOY.get())) return;

        int ticks = player.getTicksUsingItem();
        if (ticks < SqueakyToyItem.MIN_THROW_TICKS) return;
        float charge = SqueakyToyItem.throwCharge(ticks);
        boolean full = charge == 1;
        int filled = (int) (charge * WIDTH);
        int left = (gui.guiWidth() - WIDTH) / 2;
        int top = gui.guiHeight() / 2 + 22;
        gui.fill(left - 1, top - 1, left + WIDTH + 1, top + 4, full ? 0xFFF4FFF1 : 0xE0020304);
        gui.fill(left, top, left + WIDTH, top + 3, 0xFF392E24);
        if (filled > 0) gui.fill(left, top, left + filled, top + 3, full ? 0xFF6BE868 : 0xFFF4AD4B);
    }
}
