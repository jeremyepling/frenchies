package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.Frenchies;
//? if >=26.3 {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;
import java.util.Set;
//? if <26.3 {
import java.util.UUID;
//?}
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
//? if >=26.1 {
import net.minecraft.data.AtlasIds;
//?}
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.network.chat.contents.ObjectContents;
//?}
//? if >=26.1 {
import net.minecraft.network.chat.contents.objects.AtlasSprite;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.clock.ClockTimeMarkers;
//?}
import net.minecraft.world.entity.EntitySpawnReason;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;

final class CompanionIconsPlaytest {
    private static final BlockPos START = new BlockPos(0, 201, 0);
    private static String flashScreenshot;
    private static Predicate<Minecraft> flashVisible;

    static void steps(Playtest t) {
        //? if <26.3 {
        UUID[] dogId = new UUID[1];
        //?} else {
        /*int[] dogId = new int[1];
        *///?}
        int[] creeperId = new int[1];
        t.server("Give the owner a compass and record a death at the end of the path", p -> {
            var level = PlaytestLevel.of(p);
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            level.getServer().clockManager().moveToTimeMarker(level.dimensionType().defaultClock().orElseThrow(), ClockTimeMarkers.NOON);
            for (var floor : BlockPos.betweenClosed(START.offset(-4, -1, -4), START.offset(30, -1, 4))) {
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
                for (int height = 1; height <= 3; height++) level.setBlockAndUpdate(floor.above(height), Blocks.AIR.defaultBlockState());
            }
            p.teleportTo(level, 0.5, START.getY(), 2.5, Set.of(), 180, 15, true);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COMPASS));
            p.setLastDeathLocation(Optional.of(GlobalPos.of(level.dimension(), START.east(26))));
        //? if <26.3 {
        });
        t.awaitClient("Arrive at the arena and load the dog's chunk", mc -> mc.player.blockPosition().equals(START.south(2))
                && mc.level.getBlockState(START.below()).is(Blocks.SMOOTH_STONE));
        t.server("Spawn and tame Pip in the tracked arena", p -> {
            var level = PlaytestLevel.of(p);
        //?}
            var dog = FrenchieRegistry.FRENCHIE.get().spawn(level, START, EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Frenchie did not spawn");
            dog.tame(p);
            dog.sitDown();
            dog.setCustomName(Component.literal("Pip"));
            //? if <26.3 {
            dogId[0] = dog.getUUID();
            //?} else {
            /*dogId[0] = dog.getId();
            *///?}
        });
        t.client("Frame the dog in first person", mc -> {
            //? if <26.3 {
            mc.options.hideGui = false;
            //?} else {
            /*if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            *///?}
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        clickDog(t, dogId, false);
        t.awaitServer("Watch Pip lead, then wait for the owner with the compass still in hand", p ->
                PlaytestLevel.of(p).getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.isDeathTracking()
                        && p.getMainHandItem().is(Items.COMPASS) && dog.distanceToSqr(p) > 100 && dog.getNavigation().isDone());
        t.awaitClient("Read the compass before Pip's name while waiting", mc -> {
            if (!(mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return shows(mc, dog, "compass");
        });
        t.screenshot("compass-named-waiting");
        captureFlash(t, "creeper-named-tracking", mc -> mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog
                && dog.isDeathTracking() && shows(mc, dog, "creeper"));
        t.server("Expose a visible creeper to the waiting dog", p ->
                creeperId[0] = spawnCreeper(PlaytestLevel.of(p), PlaytestLevel.of(p).getEntity(dogId[0]).blockPosition().north(3)));
        awaitFlash(t, "creeper-named-tracking");
        t.server("Remove the creeper", p -> PlaytestLevel.of(p).getEntity(creeperId[0]).discard());
        t.awaitClient("Verify the same active trail restored the compass before Pip", mc ->
                mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.isDeathTracking() && shows(mc, dog, "compass"));
        t.server("Remove the test name from the waiting dog", p -> {
            var dog = (FrenchieEntity)PlaytestLevel.of(p).getEntity(dogId[0]);
            Playtest.require(Component.literal("Pip").equals(dog.getCustomName()), "Displaying status changed the dog's name");
            dog.setCustomName(null);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        t.awaitClient("Frame the standalone compass above the unnamed dog", mc -> {
            if (!(mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return mc.player.getMainHandItem().isEmpty() && !dog.hasCustomName() && shows(mc, dog, "compass");
        });
        t.screenshot("compass-unnamed");
        t.server("Catch up to the companion to cancel the trail", p -> {
            var dog = (FrenchieEntity)PlaytestLevel.of(p).getEntity(dogId[0]);
            p.teleportTo(PlaytestLevel.of(p), dog.getX() + 1.8, dog.getY(), dog.getZ() + 0.8, Set.of(), 90, 20, true);
        });
        clickDog(t, dogId, false);
        t.awaitClient("Check the sitting unnamed dog has no nameplate", mc ->
                mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.isSitting()
                        && mc.getEntityRenderDispatcher().getRenderer(dog).createRenderState(dog, 1).nameTag == null);
        t.server("Give Pip the compass for a second trip", p -> {
            var dog = (FrenchieEntity)PlaytestLevel.of(p).getEntity(dogId[0]);
            dog.setCustomName(Component.literal("Pip"));
            p.setLastDeathLocation(Optional.of(GlobalPos.of(PlaytestLevel.of(p).dimension(), START.west(30))));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COMPASS));
        });
        t.awaitClient("Wait for the compass to reach the owner's hand", mc -> mc.player.getMainHandItem().is(Items.COMPASS));
        clickDog(t, dogId, false);
        t.awaitClient("Wait for Pip to follow the new trail", mc ->
                mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.isDeathTracking());
        t.server("Equip the carrier and approach Pip with an empty hand", p -> {
            var dog = (FrenchieEntity)PlaytestLevel.of(p).getEntity(dogId[0]);
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.teleportTo(PlaytestLevel.of(p), dog.getX() - 1.5, dog.getY(), dog.getZ() + 1, Set.of(), 100, 15, true);
        });
        t.awaitClient("See the equipped carrier, empty hand, and active trail", mc ->
                mc.player.getItemBySlot(EquipmentSlot.CHEST).is(FrenchieRegistry.FRONT_PACK.get())
                        && mc.player.getMainHandItem().isEmpty()
                        && mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.isDeathTracking());
        clickDog(t, dogId, true);
        t.awaitClient("Choose Carry in Pip's owner menu", mc -> DeliveryPlaytest.pressOwnerAction(mc, "carry"));
        t.awaitClient("Verify the packed dog kept its tracking icon and name", mc -> {
            var pack = FrontpackAttachments.pack(mc.player);
            return mc.screen == null && mc.level.getEntity(dogId[0]) == null
                    && pack.hasCarriedFrenchie() && pack.frenchieNBT().contains("FrenchieDeathTrail")
                    && pack.frenchieNBT().contains("CustomName");
        });
        t.client("Frame the carried dog's nameplate", mc -> {
            mc.options.keyShift.setDown(false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.player.setXRot(0);
        });
        t.awaitClient("Wait for the carrier to stand", mc -> !mc.player.isCrouching());
        t.screenshot("compass-frontpack");
        t.client("Face the sky above the path for a clear HUD view", mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setXRot(-70);
        });
        captureFlash(t, "creeper-frontpack", mc -> {
            var warning = FrontpackAttachments.warningOrNull(mc.player);
            return warning != null && warning.visible(mc.level.getGameTime());
        });
        t.server("Bring a second creeper within sight of the carried dog", p -> spawnCreeper(PlaytestLevel.of(p), p.blockPosition().north(3)));
        awaitFlash(t, "creeper-frontpack");
        t.awaitClient("Check for the green sprite in the first-person hotbar region", CompanionIconsPlaytest::hudPixels);
    }

    static boolean shows(Minecraft mc, FrenchieEntity dog, String sprite) {
        //? if >=26.1 {
        var tag = mc.getEntityRenderDispatcher().getRenderer(dog).createRenderState(dog, 1).nameTag;
        var id = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "frenchie/" + sprite);
        var atlas = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        if (tag == null || !(tag.getContents() instanceof ObjectContents icon)
                || !icon.contents().equals(new AtlasSprite(AtlasIds.GUI, id)) || atlas.getSprite(id) == atlas.missingSprite()) return false;
        return dog.hasCustomName()
                ? tag.getSiblings().equals(java.util.List.of(Component.literal(" "), dog.getDisplayName()))
                : tag.getSiblings().isEmpty();
        //?} else {
        /*var icon = net.j40climb.frenchies.common.entity.frenchie.FrenchieStatusIcon.of(dog);
        if (icon == null || !icon.name().equalsIgnoreCase(sprite)) return false;
        var label = icon.label(dog.hasCustomName() ? dog.getDisplayName() : null);
        var glyph = label.getSiblings().getFirst();
        var font = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "status");
        if (!font.equals(glyph.getStyle().getFont()) || glyph.getString().codePointAt(0) != 0xE000 + icon.ordinal()) return false;
        return !dog.hasCustomName() || label.getSiblings().getLast().equals(dog.getDisplayName());
        *///?}
    }

    //? if <26.3 {
    private static void clickDog(Playtest t, UUID[] id, boolean crouch) {
    //?} else {
    /*private static void clickDog(Playtest t, int[] id, boolean crouch) {
    *///?}
        t.client("Set the owner's crouch state", mc -> mc.options.keyShift.setDown(crouch));
        t.awaitClient("Aim at the Frenchie within interaction reach", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return mc.player.isShiftKeyDown() == crouch && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == dog;
        });
        if (crouch) t.awaitServer("Synchronize crouch before opening the owner menu", p -> p.isShiftKeyDown());
        t.client("Press use on the dog", mc -> PlaytestPlatform.use(mc));
    }

    private static int spawnCreeper(ServerLevel level, BlockPos pos) {
        var creeper = EntityType.CREEPER.spawn(level, pos, EntitySpawnReason.COMMAND);
        Playtest.require(creeper != null, "Creeper did not spawn");
        creeper.setNoAi(true);
        return creeper.getId();
    }

    // Catch a completed frame from a short bark pulse, even if several ticks run before the next frame.
    private static void captureFlash(Playtest t, String name, Predicate<Minecraft> when) {
        t.client("Watch for " + name, mc -> {
            flashScreenshot = name;
            flashVisible = when;
        });
    }

    static void afterFrame() {
        if (flashVisible == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (flashVisible.test(mc)) {
            //? if <26.3 {
            Screenshot.grab(mc.gameDirectory, flashScreenshot + ".png", mc.getMainRenderTarget(), 1, ignored -> {});
            //?} else {
            /*Screenshot.grab(mc.gameDirectory, flashScreenshot + ".png", mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
            *///?}
            flashVisible = null;
        }
    }

    private static void awaitFlash(Playtest t, String name) {
        t.awaitClient("Save " + name, mc -> Files.isRegularFile(mc.gameDirectory.toPath().resolve("screenshots/" + name + ".png")));
    }

    private static boolean hudPixels(Minecraft mc) {
        BufferedImage image;
        try {
            image = ImageIO.read(mc.gameDirectory.toPath().resolve("screenshots/creeper-frontpack.png").toFile());
        } catch (IOException e) {
            return false;
        }
        if (image == null) return false;
        int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
        int green = 0;
        for (int y = height - 51; y < height - 35; y++) {
            for (int x = width / 2 - 8; x < width / 2 + 8; x++) {
                int rgb = image.getRGB(x * image.getWidth() / width, y * image.getHeight() / height);
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                if (g > 100 && g > r + 35 && g > b + 35) green++;
            }
        }
        Playtest.require(green >= 28, "Expected green creeper pixels over the hotbar, found " + green);
        return true;
    }
}
