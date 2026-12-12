package net.j40climb.frenchies.playtest;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Set;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.item.SqueakyToyItem;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT)
final class ToyChargePlaytest {
    private static final BlockPos START = new BlockPos(0, 240, 0);
    private static final Component TOY_NAME = Component.literal("Charge test squeaker");
    private static final int WIDTH = 26;
    private static final int AMBER = 0xF4AD4B;
    private static final int GREEN = 0x6BE868;
    private static final int TROUGH = 0x392E24;
    private static final int WHITE_RIM = 0xF4FFF1;
    private static Capture pending;

    static void steps(Playtest t) {
        t.server("Prepare a flat throw lane and give the player one named toy", player -> {
            var level = player.level();
            for (var floor : BlockPos.betweenClosed(START.offset(-3, -1, -3), START.offset(3, -1, 25))) {
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
                for (int y = 1; y <= 3; y++) level.setBlockAndUpdate(floor.above(y), Blocks.AIR.defaultBlockState());
            }
            player.teleportTo(level, 0.5, START.getY(), 0.5, Set.of(), 0, -8, true);
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            var toy = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
            toy.set(DataComponents.CUSTOM_NAME, TOY_NAME);
            player.setItemInHand(InteractionHand.MAIN_HAND, toy);
        });
        t.awaitClient("Wait for the lane and the named toy", mc -> mc.player.blockPosition().equals(START)
                && mc.level.getBlockState(START.below()).is(Blocks.SMOOTH_STONE)
                && namedToy(mc.player.getMainHandItem()));
        t.client("Show the first-person HUD", mc -> {
            //? if <26.3 {
            mc.options.hideGui = false;
            //?} else {
            /*if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            *///?}
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        t.client("Press use for a standing quick tap", mc -> {
            mc.options.keyUse.setDown(true);
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        t.client("Release the quick tap", mc -> mc.options.keyUse.setDown(false));
        t.awaitServer("Confirm the squeak cooldown and the original toy in hand", player -> {
            var toy = player.getMainHandItem();
            return !player.isShiftKeyDown() && namedToy(toy) && player.getCooldowns().isOnCooldown(toy);
        });
        t.awaitClient("See the squeak cooldown on the client", mc -> {
            var toy = mc.player.getMainHandItem();
            return namedToy(toy) && mc.player.getCooldowns().isOnCooldown(toy);
        });
        t.awaitClient("Wait for the toy to be ready again", mc -> {
            var toy = mc.player.getMainHandItem();
            return namedToy(toy) && !mc.player.isUsingItem() && !mc.player.getCooldowns().isOnCooldown(toy);
        });

        var partial = new Capture("toycharge-partial", mc -> charging(mc) && mc.player.getTicksUsingItem() >= 5
                && mc.player.getTicksUsingItem() < SqueakyToyItem.MAX_CHARGE_TICKS);
        var full = new Capture("toycharge-full", mc -> charging(mc)
                && mc.player.getTicksUsingItem() >= SqueakyToyItem.MAX_CHARGE_TICKS);
        var released = new Capture("toycharge-released", mc -> !mc.player.isUsingItem() && mc.player.getMainHandItem().isEmpty());
        t.client("Press and hold use while standing", mc -> {
            pending = partial;
            mc.options.keyUse.setDown(true);
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        t.awaitClient("Capture the partially charged frame", mc -> partial.scale > 0);
        t.client("Watch for the meter to reach full charge", mc -> pending = full);
        t.awaitClient("Capture the fully charged frame", mc -> full.scale > 0);
        t.client("Release the full throw", mc -> {
            pending = released;
            mc.options.keyUse.setDown(false);
        });
        t.awaitServer("Confirm the thrown toy left the player's hand", player -> !player.isUsingItem()
                && player.getMainHandItem().isEmpty());
        t.awaitClient("Capture the HUD after release", mc -> released.scale > 0);
        t.awaitClient("Check the amber fill is partial", mc -> {
            BufferedImage image = partial.read(mc);
            if (image == null) return false;
            int fill = partial.interiorPixels(image, AMBER);
            Playtest.require(fill > 0 && fill < WIDTH && partial.interiorPixels(image, TROUGH) == WIDTH - fill,
                    "Expected partial amber fill and an unfilled trough, found " + fill + " amber pixels");
            return true;
        });
        t.awaitClient("Check the full-width green fill and white rim", mc -> {
            BufferedImage image = full.read(mc);
            if (image == null) return false;
            Playtest.require(full.interiorPixels(image, GREEN) == WIDTH && full.pixel(image, WIDTH / 2, -1) == WHITE_RIM,
                    "Expected a full green meter with a white rim");
            return true;
        });
        t.awaitClient("Check the meter is gone after release", mc -> {
            BufferedImage image = released.read(mc);
            if (image == null) return false;
            Playtest.require(released.interiorPixels(image, AMBER) == 0 && released.interiorPixels(image, GREEN) == 0
                            && released.interiorPixels(image, TROUGH) == 0 && released.pixel(image, WIDTH / 2, -1) != WHITE_RIM,
                    "Found the toy charge meter after release");
            return true;
        });
    }

    private static boolean charging(Minecraft mc) {
        return mc.player.isUsingItem() && namedToy(mc.player.getUseItem());
    }

    private static boolean namedToy(ItemStack stack) {
        return stack.is(FrenchieRegistry.SQUEAKY_TOY.get()) && TOY_NAME.equals(stack.get(DataComponents.CUSTOM_NAME));
    }

    // Read the rendered frame while the charge state is visible, even if several ticks run before the next frame.
    @SubscribeEvent
    public static void afterFrame(RenderFrameEvent.Post event) {
        if (pending == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (pending.when.test(mc)) {
            pending.take(mc);
            pending = null;
        }
    }

    private static final class Capture {
        private final String filename;
        private final Predicate<Minecraft> when;
        private int scale;
        private int left;
        private int top;

        private Capture(String name, Predicate<Minecraft> when) {
            this.filename = name + ".png";
            this.when = when;
        }

        private void take(Minecraft mc) {
            var window = mc.getWindow();
            scale = window.getGuiScale();
            left = (window.getGuiScaledWidth() - WIDTH) / 2;
            top = window.getGuiScaledHeight() / 2 + 22;
            //? if <26.3 {
            Screenshot.grab(mc.gameDirectory, filename, mc.getMainRenderTarget(), 1, ignored -> {});
            //?} else {
            /*Screenshot.grab(mc.gameDirectory, filename, mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
            *///?}
        }

        private BufferedImage read(Minecraft mc) {
            try {
                return ImageIO.read(mc.gameDirectory.toPath().resolve("screenshots").resolve(filename).toFile());
            } catch (IOException e) {
                return null;
            }
        }

        private int interiorPixels(BufferedImage image, int color) {
            int count = 0;
            for (int x = 0; x < WIDTH; x++) {
                if (pixel(image, x, 1) == color) count++;
            }
            return count;
        }

        private int pixel(BufferedImage image, int x, int y) {
            return image.getRGB((left + x) * scale + scale / 2, (top + y) * scale + scale / 2) & 0xFFFFFF;
        }
    }
}
