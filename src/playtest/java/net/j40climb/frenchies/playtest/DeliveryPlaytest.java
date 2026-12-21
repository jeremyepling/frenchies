package net.j40climb.frenchies.playtest;

//? if >=26.3 {
/*import net.minecraft.world.phys.Vec3;
*///?}
import com.mojang.blaze3d.platform.InputConstants;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryScreen;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.1 {
import net.minecraft.client.input.KeyEvent;
//?}
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static net.j40climb.frenchies.playtest.CourierParcel.parcel;

final class DeliveryPlaytest {
    static final UUID DOG_ID = UUID.fromString("268d4bee-c265-442c-b07b-562099a21a79");
    private static final BlockPos START = new BlockPos(0, 240, 0);
    private static final BlockPos BED = START.east(6);
    private static final BlockPos DISPATCH = START.west(96);

    static void steps(Playtest t, int phase) {
        if (phase == 1) {
            t.server("Set out a named bundle, a Frenchie and an ordinary blue bed", DeliveryPlaytest::prepare);
            OwnerMenuPlaytest.captureAt(t, OwnerMenuPlaytest.NOON_TICKS, "noon");
            selectSlot(t, 1);
            t.awaitClient("Aim an empty hand at the blue bed", mc -> {
                //? if <26.3 {
                mc.player.lookAt(Anchor.EYES, BED.getBottomCenter().add(0, 0.5, 0));
                //?} else {
                /*mc.player.lookAt(Anchor.EYES, Vec3.atBottomCenterOf(BED).add(0, 0.5, 0));
                *///?}
                return mc.player.getMainHandItem().isEmpty() && mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(BED);
            });
            t.client("Right-click the bed to set the vanilla respawn point", mc -> PlaytestPlatform.use(mc));
            t.awaitServer("The blue bed is the owner's respawn point", p -> p.getRespawnConfig() != null
                    && BED.equals(p.getRespawnConfig().respawnData().pos()) && !p.getRespawnConfig().forced());
            selectSlot(t, 0);
            t.server("Take the dog well outside the original delivery radius", p -> {
                dog(p).snapTo(DISPATCH, 0, 0);
                standBesideDog(p);
            });
            previewMailbox(t);
            useDog(t, true);
            openChooser(t);
            requireNoButton(t, CommonComponents.GUI_CANCEL);
            closeWithEscape(t, DeliveryScreen.class);
            t.awaitServer("Escape left the exact bundle with the sender", p ->
                    !dog(p).isDelivering() && ItemStack.matches(p.getMainHandItem(), parcel()));
            OwnerMenuPlaytest.captureAt(t, OwnerMenuPlaytest.MIDNIGHT_TICKS, "midnight");
            useDog(t, true);
            openChooser(t);
            t.screenshot("delivery-choose-destination-night");
            chooseHome(t, 14);
            t.screenshot("delivery-confirm-destination-night");
            OwnerMenuPlaytest.captureAt(t, OwnerMenuPlaytest.NOON_TICKS, "noon");
            press(t, "confirm");
            t.awaitServer("Confirmation transfers the one filled bundle out of the owner's inventory", p ->
                    dog(p) != null && dog(p).isDelivering() && p.getInventory().countItem(Items.BUNDLE) == 0);
            t.awaitServer("Save with the courier off-world and the owner's hand empty", p ->
                    dog(p) == null && p.getInventory().countItem(Items.BUNDLE) == 0);
            return;
        }

        t.server("Rejoin and wait by the bed for the timed courier", p ->
                p.teleportTo(PlaytestLevel.of(p), BED.getX() + 0.5, BED.getY(), BED.getZ() + 2.5, Set.of(), 180, 15, true));
        t.awaitServer("The original dog finishes its saved trip with the parcel", p -> PlaytestLevel.of(p).getEntity(DOG_ID)
                instanceof FrenchieEntity dog && dog.isOwnedBy(p) && dog.isDelivering()
                //? if <26.3 {
                && dog.position().distanceToSqr(BED.getBottomCenter()) <= 16
                //?} else {
                /*&& dog.position().distanceToSqr(Vec3.atBottomCenterOf(BED)) <= 16
                *///?}
                && p.getInventory().countItem(Items.BUNDLE) == 0);
        t.server("Stand within reach of the waiting dog", DeliveryPlaytest::standBesideDog);
        awaitParcelIcon(t);
        t.screenshot("delivery-parcel-at-bed");
        useDog(t, false);
        t.awaitServer("Claim the same named bundle and all seven shards once after restart", DeliveryPlaytest::hasReturnedParcel);

        t.server("Bring the owner and sitting dog back to the far end of the path", p -> {
            dog(p).snapTo(START.west(8), 0, 0);
            standBesideDog(p);
        });
        useDog(t, true);
        openChooser(t);
        chooseHome(t, 8);
        press(t, "confirm");
        t.server("Stay in interaction range to cancel during the walk-off", DeliveryPlaytest::standBesideDog);
        useDog(t, false);
        t.awaitServer("Cancel the second trip and recover the entire bundle before arrival", DeliveryPlaytest::hasReturnedParcel);
        selectSlot(t, 1);
        useDog(t, false);
        t.awaitServer("The next empty-hand order resumes follow with exactly one parcel", p ->
                !dog(p).isOrderedToSit() && !dog(p).isDelivering() && p.getInventory().countItem(Items.BUNDLE) == 1);
        selectSlot(t, 0);
        useDog(t, true);
        openChooser(t);
        chooseHome(t, 8);
        press(t, "confirm");
        t.awaitServer("The Frenchie leaves with the only parcel", p -> dog(p) == null && p.getInventory().countItem(Items.BUNDLE) == 0);
        t.client("Use the owner's recall command while the dog is off-world", mc -> mc.player.connection.sendCommand("frenchie recall"));
        t.awaitServer("The recalled courier lands beside its sender with the bundle", p ->
                dog(p) != null && dog(p).isDelivering() && dog(p).distanceToSqr(p) <= 36 && p.getInventory().countItem(Items.BUNDLE) == 0);
        t.server("Stand beside the recalled courier", DeliveryPlaytest::standBesideDog);
        useDog(t, false);
        t.awaitServer("Collect the original bundle once after recall", DeliveryPlaytest::hasReturnedParcel);
        t.server("Put the parcel away and stand beside the dog with an empty inventory", p -> {
            p.getInventory().clearContent();
            dog(p).snapTo(DISPATCH, 0, 0);
            standBesideDog(p);
        });
        t.client("Send the dog home without a bundle", mc -> mc.player.connection.sendCommand("frenchie home"));
        t.awaitServer("The unladen Frenchie leaves its owner", p -> dog(p) == null && p.getInventory().isEmpty());
        t.awaitServer("The same dog waits at the respawn bed without a parcel", p -> dog(p) != null
                //? if <26.3 {
                && dog(p).position().distanceToSqr(BED.getBottomCenter()) <= 16 && dog(p).isOrderedToSit() && p.getInventory().isEmpty());
                //?} else {
                /*&& dog(p).position().distanceToSqr(Vec3.atBottomCenterOf(BED)) <= 16 && dog(p).isOrderedToSit() && p.getInventory().isEmpty());
                *///?}
        t.client("Recall the Frenchie from its home bed", mc -> mc.player.connection.sendCommand("frenchie recall"));
        t.awaitServer("The unladen dog rejoins the sender and resumes follow", p -> dog(p) != null
                && dog(p).isOwnedBy(p) && !dog(p).isOrderedToSit() && dog(p).distanceToSqr(p) <= 36 && p.getInventory().isEmpty());
    }

    //? if fabric && >=26.3 && <26.4 {
    /*static void media(Playtest t) {
        BlockPos[] destination = new BlockPos[1];
        BlockPos[] dispatch = new BlockPos[1];
        t.server("Set two grassy locations and place the destination bed", p -> {
            var level = PlaytestLevel.of(p).getServer().overworld();
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 15, 8);
            destination[0] = new BlockPos(15, y, 8);
            int sendY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, -81, 8);
            dispatch[0] = new BlockPos(-81, sendY, 8);
            lawn(level, destination[0], 8, 8, 8);
            lawn(level, dispatch[0], 5, 24, 5);
            var bed = Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
            level.setBlock(destination[0].west(), bed.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
            level.setBlock(destination[0], bed.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.getInventory().setSelectedSlot(0);
            moveForMedia(p, destination[0], 2.4);
        });
        OwnerMenuPlaytest.captureAt(t, OwnerMenuPlaytest.NOON_TICKS, "noon");
        t.awaitClient("Focus the empty hand on the blue bed", mc -> {
            var pos = destination[0];
            mc.player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(pos.getX() + 0.5, pos.getY() + 0.36, pos.getZ() + 0.5));
            return mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos);
        });
        t.client("Set the blue bed as the player's respawn point", PlaytestPlatform::use);
        t.awaitServer("The server registered this bed", p -> p.getRespawnConfig() != null
                && destination[0].equals(p.getRespawnConfig().respawnData().pos()));
        t.server("Take the filled parcel and a tamed Frenchie to the dispatch clearing", p -> {
            FrenchieEntity dog = FrenchieRegistry.FRENCHIE.get().create(PlaytestLevel.of(p), EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not create the courier");
            dog.setUUID(DOG_ID);
            dog.setVariant(net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant.FAWN);
            dog.tame(p);
            dog.sitDown();
            dog.snapTo(dispatch[0], 0, 0);
            Playtest.require(PlaytestLevel.of(p).addFreshEntity(dog), "Could not spawn the courier");
            p.setItemInHand(InteractionHand.MAIN_HAND, parcel());
            moveForMedia(p, dispatch[0], 2.25);
        });
        useDog(t, true);
        openChooser(t);
        press(t, "home");
        t.awaitClient("See the bed delivery confirmation", mc -> isConfirmation(mc.screen));
        t.screenshot("courier-confirmation");
        press(t, "confirm");
        t.awaitClient("The Frenchie took the bundle and began its delivery", mc ->
                CourierMedia.dog(mc) != null && CourierMedia.dog(mc).isDelivering()
                        && mc.player.getMainHandItem().isEmpty());
        CourierMedia.clip(t, "dispatch", 0, 42);
        t.client("Restore the player camera before changing locations", mc -> mc.setCameraEntity(mc.player));
        t.awaitServer("The route took the Frenchie off-world", p -> dog(p) == null);
        t.server("Wait near the destination bed", p -> moveForMedia(p, destination[0], 2.4));
        t.awaitServer("The same Frenchie landed with the original filled parcel", p -> dog(p) != null
                && dog(p).isDelivering() && dog(p).distanceToSqr(p) <= 36
                && ItemStack.matches(dog(p).getParcel(), parcel()) && p.getInventory().isEmpty());
        t.server("Move the player into collection range", p -> {
            var dog = dog(p);
            p.teleportTo(PlaytestLevel.of(p), dog.getX(), dog.getY(), dog.getZ() + 1.85, Set.of(), 180, 15, true);
        });
        t.awaitClient("See the landed Frenchie on the client", mc -> CourierMedia.dog(mc) != null);
        CourierMedia.clip(t, "handoff", 0, 28);
        t.client("Return to first person to collect the parcel", mc -> mc.setCameraEntity(mc.player));
        useDog(t, false);
        t.awaitServer("The player's empty-hand interaction collected the same single bundle", DeliveryPlaytest::hasReturnedParcel);
        CourierMedia.clip(t, "handoff", 28, 55);
    }

    private static void moveForMedia(ServerPlayer p, BlockPos anchor, double south) {
        p.teleportTo(PlaytestLevel.of(p).getServer().overworld(), anchor.getX() + 0.5, anchor.getY(),
                anchor.getZ() + 0.5 + south, Set.of(), 180, 15, true);
    }

    private static void lawn(net.minecraft.server.level.ServerLevel level, BlockPos anchor, int west, int east, int side) {
        for (var pos : BlockPos.betweenClosed(anchor.offset(-west, -1, -side), anchor.offset(east, -1, side))) {
            level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int up = 1; up <= 4; up++) level.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        var leaves = Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int x = -west; x <= east; x++) {
            var hedge = anchor.offset(x, 0, -side);
            level.setBlockAndUpdate(hedge, leaves);
            if (x % 5 == 0) {
                for (int y = 0; y < 4; y++) level.setBlockAndUpdate(hedge.above(y), Blocks.OAK_LOG.defaultBlockState());
                for (var pos : BlockPos.betweenClosed(hedge.offset(-2, 3, -2), hedge.offset(2, 4, 2))) {
                    level.setBlockAndUpdate(pos, leaves);
                }
            } else if (x % 2 == 0) {
                level.setBlockAndUpdate(hedge.south(), (x % 4 == 0 ? Blocks.POPPY : Blocks.DANDELION).defaultBlockState());
            }
        }
        for (int z = -side; z <= side; z++) level.setBlockAndUpdate(anchor.offset(-west, 0, z), leaves);
    }
    *///?}

    private static void previewMailbox(Playtest t) {
        var pos = DISPATCH.east(2);
        t.server("Register a mailbox for the owner and move the parcel into their offhand", p -> {
            var level = PlaytestLevel.of(p);
            var mailbox = FrenchieRegistry.MAILBOX.get();
            level.setBlockAndUpdate(pos, mailbox.defaultBlockState().setValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            mailbox.setPlacedBy(level, pos, level.getBlockState(pos), p, new ItemStack(mailbox));
            var bundle = p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, bundle);
        });
        t.awaitClient("Aim at the placed mailbox with the owner's empty main hand", mc -> {
            mc.player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5));
            return mc.screen == null && mc.player.getMainHandItem().isEmpty()
                    && mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos);
        });
        t.screenshot("mailbox-at-dispatch");
        t.client("Right-click the mailbox", mc -> PlaytestPlatform.use(mc));
        t.awaitClient("The owner sees three rows of mailbox slots above their inventory", mc -> mc.screen != null
                && mc.screen.getTitle().equals(Component.translatable("block.frenchies.mailbox"))
                && mc.player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu chest
                && chest.getContainer().getContainerSize() == 27);
        t.screenshot("mailbox-storage");
        t.client("Close the mailbox", mc -> mc.screen.onClose());
        t.awaitClient("Crouch and point the empty main hand at the courier", mc -> {
            mc.options.keyShift.setDown(true);
            if (!(mc.level.getEntity(DOG_ID) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return mc.player.isShiftKeyDown() && mc.player.getMainHandItem().isEmpty()
                    && ItemStack.matches(mc.player.getOffhandItem(), parcel())
                    && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == dog;
        });
        t.awaitServer("The sender is crouching", ServerPlayer::isShiftKeyDown);
        t.client("Use the dog to open its owner menu", mc -> PlaytestPlatform.use(mc));
        t.awaitClient("Choose Send package from the owner menu", mc -> pressOwnerAction(mc, "send_package"));
        t.client("Release crouch", mc -> mc.options.keyShift.setDown(false));
        t.awaitClient("Choose the owner's registered mailbox from the destination list", mc ->
                mc.screen instanceof DeliveryScreen && pressLabel(mc, Component.translatable("frenchie.frenchies.delivery.mailbox",
                        mc.player.getName().getString()).getString()));
        t.awaitClient("The confirmation names the mailbox and leaves the exact bundle in the offhand", mc ->
                mc.screen instanceof DeliveryScreen && ItemStack.matches(mc.player.getOffhandItem(), parcel())
                        && mc.screen.getTitle().equals(Component.translatable("frenchie.frenchies.delivery.confirm_title"))
                        && mc.screen.getNarrationMessage().getString().contains(Component.translatable(
                                "frenchie.frenchies.delivery.mailbox", mc.player.getName().getString()).getString()));
        t.screenshot("delivery-mailbox-confirmation");
        t.awaitClient("Cancel the mailbox preview", mc -> pressLabel(mc, CommonComponents.GUI_CANCEL.getString()));
        t.awaitServer("Cancel left the parcel with the sender", p -> !dog(p).isDelivering()
                && ItemStack.matches(p.getOffhandItem(), parcel()) && p.getMainHandItem().isEmpty());
        t.server("Return the same parcel to the main hand for the bed delivery", p -> {
            var bundle = p.getOffhandItem();
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND, bundle);
        });
    }

    private static void selectSlot(Playtest t, int slot) {
        t.client("Select hotbar slot " + slot, mc -> {
            mc.player.getInventory().setSelectedSlot(slot);
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
        });
    }

    private static void prepare(ServerPlayer owner) {
        var level = PlaytestLevel.of(owner).getServer().overworld();
        for (var pos : BlockPos.betweenClosed(DISPATCH.offset(-4, -1, -4), BED.offset(4, -1, 4))) {
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        var bed = Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        level.setBlock(BED.west(), bed.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
        level.setBlock(BED, bed.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
        owner.teleportTo(level, BED.getX() + 0.5, START.getY(), BED.getZ() + 2.5, Set.of(), 180, 15, true);
        owner.setGameMode(GameType.SURVIVAL);
        owner.getInventory().clearContent();
        owner.getInventory().setSelectedSlot(0);
        owner.setItemInHand(InteractionHand.MAIN_HAND, parcel());
        var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
        Playtest.require(dog != null, "Could not create courier");
        dog.setUUID(DOG_ID);
        dog.snapTo(START, 0, 0);
        dog.tame(owner);
        dog.sitDown();
        Playtest.require(level.addFreshEntity(dog), "Could not add courier");
    }

    private static void standBesideDog(ServerPlayer owner) {
        var dog = dog(owner);
        owner.teleportTo(PlaytestLevel.of(owner), dog.getX(), START.getY(), dog.getZ() + 1.8, Set.of(), 180, 15, true);
    }

    private static FrenchieEntity dog(ServerPlayer owner) {
        return (FrenchieEntity) PlaytestLevel.of(owner).getEntity(DOG_ID);
    }

    private static boolean hasReturnedParcel(ServerPlayer owner) {
        var courier = dog(owner);
        return courier != null && courier.isOrderedToSit() && !courier.isDelivering() && owner.getInventory().countItem(Items.BUNDLE) == 1
                && ItemStack.matches(owner.getMainHandItem(), parcel());
    }

    private static void useDog(Playtest t, boolean withParcel) {
        t.awaitClient("Aim at the courier with " + (withParcel ? "the filled bundle" : "an empty hand"), mc -> {
            if (mc.screen != null || !(mc.level.getEntity(DOG_ID) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return (withParcel ? ItemStack.matches(mc.player.getMainHandItem(), parcel()) : mc.player.getMainHandItem().isEmpty())
                    && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == dog;
        });
        t.client("Right-click the courier", mc -> PlaytestPlatform.use(mc));
    }

    private static void openChooser(Playtest t) {
        t.awaitClient("Open the destination chooser with the parcel still in hand", mc ->
                mc.screen instanceof DeliveryScreen && mc.screen.getTitle().equals(Component.translatable("frenchie.frenchies.delivery.title"))
                        && ItemStack.matches(mc.player.getMainHandItem(), parcel()));
    }

    private static void chooseHome(Playtest t, int expectedSeconds) {
        press(t, "home");
        t.awaitClient("Open the delivery confirmation", mc -> isConfirmation(mc.screen));
        t.client("Preview Your bed and the confirmation-to-arrival ETA with the bundle in hand", mc -> {
            String narration = mc.screen.getNarrationMessage().getString();
            requireOverworldPreview(narration, Component.translatable("frenchie.frenchies.delivery.home").getString(),
                    expectedSeconds);
            Playtest.require(ItemStack.matches(mc.player.getMainHandItem(), parcel()),
                    "The preview changed the parcel before confirmation: " + mc.player.getMainHandItem());
            Playtest.require(!narration.contains(BED.toShortString()), "The preview shows bed coordinates: " + narration);
        });
    }

    static boolean isConfirmation(Screen screen) {
        return screen instanceof DeliveryScreen
                && screen.getTitle().equals(Component.translatable("frenchie.frenchies.delivery.confirm_title"));
    }

    static void requireOverworldPreview(String narration, String recipient, int expectedSeconds) {
        String dimension = Component.translatableWithFallback("dimension.minecraft.overworld", "minecraft:overworld").getString();
        String arrival = Component.translatable("frenchie.frenchies.delivery.seconds", expectedSeconds).getString();
        Playtest.require(narration.contains(recipient), "Expected recipient " + recipient + " in: " + narration);
        Playtest.require(narration.lines().anyMatch(dimension::equals),
                "Expected dimension " + dimension + " on its own line in: " + narration);
        Playtest.require(Pattern.compile("(?<!\\d)" + Pattern.quote(arrival)).matcher(narration).find(),
                "Expected ETA " + arrival + " in: " + narration);
    }

    private static void press(Playtest t, String action, Object... args) {
        t.awaitClient("Select the " + action + " dialog button", mc -> {
            if (mc.screen == null) return false;
            String label = Component.translatable("frenchie.frenchies.delivery." + action, args).getString();
            return pressLabel(mc, label);
        });
    }

    static boolean pressOwnerAction(Minecraft mc, String action) {
        return mc.screen instanceof net.j40climb.frenchies.common.entity.frenchie.owner.OwnerScreen
                && pressLabel(mc, Component.translatable("frenchie.frenchies.owner." + action).getString());
    }

    static boolean pressLabel(Minecraft mc, String label) {
        if (!(mc.screen instanceof DeliveryScreen) && !(mc.screen instanceof net.j40climb.frenchies.common.entity.frenchie.owner.OwnerScreen)) return false;
        Optional<Button> button = widgets(mc.screen).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.isActive() && b.getMessage().getString().equals(label)).findFirst();
        return button.isPresent() && pressKey(button.get(), InputConstants.KEY_RETURN);
    }

    static void requireNoButton(Playtest t, Component label) {
        t.client("Check that the menu omits " + label.getString(), mc ->
                Playtest.require(mc.screen != null && widgets(mc.screen).filter(Button.class::isInstance)
                        .noneMatch(widget -> widget.getMessage().getString().equals(label.getString())),
                        "Expected an open menu without a " + label.getString() + " button"));
    }

    static void closeWithEscape(Playtest t, Class<? extends Screen> screenType) {
        t.awaitClient("Press Escape in " + screenType.getSimpleName(), mc ->
                screenType.isInstance(mc.screen) && pressKey(mc.screen, InputConstants.KEY_ESCAPE));
        t.awaitClient("Escape closes the menu", mc -> mc.screen == null);
    }

    private static boolean pressKey(GuiEventListener target, int key) {
        //? if <26.1 {
        /*return target.keyPressed(key, 0, 0);
        *///?} elif <26.4 {
        return target.keyPressed(new KeyEvent(key, 0, 0));
        //?} else {
        /*return target.keyPressed(new KeyEvent(key, 0, 0, false));
        *///?}
    }

    private static Stream<AbstractWidget> widgets(GuiEventListener root) {
        Stream<AbstractWidget> widget = root instanceof AbstractWidget w ? Stream.of(w) : Stream.empty();
        if (root instanceof ContainerEventHandler container) {
            return Stream.concat(widget, container.children().stream().flatMap(DeliveryPlaytest::widgets));
        }
        return widget;
    }

    private static void awaitParcelIcon(Playtest t) {
        t.awaitClient("Track the waiting courier's parcel sprite", mc -> {
            if (!(mc.level.getEntity(DOG_ID) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return CompanionIconsPlaytest.shows(mc, dog, "parcel");
        });
    }
}
