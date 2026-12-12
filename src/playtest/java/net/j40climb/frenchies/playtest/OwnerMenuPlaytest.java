package net.j40climb.frenchies.playtest;

import java.util.Set;
import java.util.UUID;
import net.j40climb.frenchies.common.block.ToyBasketBlock;
import net.j40climb.frenchies.common.block.ToyBasketBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerScreen;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.test.FrenchiePen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

final class OwnerMenuPlaytest {
    private static final BlockPos BASKET = new BlockPos(0, 201, 0);
    private static final Component BALL_NAME = Component.literal("Pip's ball");
    private static final Component BUBBLES_NAME = Component.literal("Pip's bubbles");

    static void steps(Playtest t) {
        int[] dogId = new int[1];
        t.server("Place Pip beside the empty basket in a sunny pen", owner -> {
            var level = PlaytestLevel.of(owner).getServer().overworld();
            var server = level.getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
            FrenchiePen.place(level, new BlockPos(-3, 200, -6));
            level.setBlockAndUpdate(BASKET, FrenchieRegistry.TOY_BASKET.get().defaultBlockState());
            owner.teleportTo(level, 0.5, 201, 2.9, Set.of(), 180, 15, true);
            owner.setGameMode(GameType.SURVIVAL);
            owner.getInventory().clearContent();
            var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not create Pip");
            dog.snapTo(BASKET.west(), 0, 0);
            dog.tame(owner);
            dog.setVariant(FrenchieVariant.FAWN);
            dog.setCustomName(Component.literal("Pip"));
            dog.sitDown();
            Playtest.require(level.addFreshEntity(dog), "Could not add Pip");
            var bed = BASKET.west(2);
            level.setBlockAndUpdate(bed, FrenchieRegistry.DOG_BED.get().defaultBlockState());
            Playtest.require(dog.assignPetBed(owner, bed), "Could not assign the play-area bed");
            dogId[0] = dog.getId();
        });
        basketState(t, false, false);
        t.server("Confirm Pip is still beside the basket", owner -> {
            var pip = dog(owner, dogId);
            Playtest.require(pip != null && pip.isOwnedBy(owner), "Missing server dog " + dogId[0]
                    + " near " + owner.position() + ", dogs " + PlaytestLevel.of(owner).getEntitiesOfClass(
                            FrenchieEntity.class, owner.getBoundingBox().inflate(12)));
        });
        int[] waiting = {0};
        t.awaitClient("Find Pip on the owner's client", mc -> {
            if (mc.level.getEntity(dogId[0]) instanceof FrenchieEntity) return true;
            if (++waiting[0] == 100) {
                throw new AssertionError("Missing client dog " + dogId[0] + " near " + mc.player.position()
                        + ", dogs " + mc.level.getEntitiesOfClass(FrenchieEntity.class, mc.player.getBoundingBox().inflate(12)));
            }
            return false;
        });
        // Let the two pen sections rebuild after placing the structure in the copied world.
        t.awaitClient("Let the pen render before the first portrait", mc -> mc.level.getEntity(dogId[0]) instanceof FrenchieEntity pip
                && pip.tickCount >= 15 && mc.level.getBlockState(BASKET.west(2)).is(FrenchieRegistry.DOG_BED.get()));
        portrait(t, "basket-empty-by-pip");
        stock(t, true);
        basketState(t, true, false);
        portrait(t, "basket-ball-west-slot");
        stock(t, false);
        basketState(t, true, true);
        portrait(t, "basket-ball-and-bubbles");
        standInFrontOfPip(t, dogId);
        open(t, dogId);
        t.awaitClient("The menu names Pip and reports the sit order", mc -> mc.screen instanceof OwnerScreen menu
                && menu.getTitle().getString().equals("Pip") && menu.getNarrationMessage().getString().contains(
                Component.translatable("frenchie.frenchies.owner.mode.sit").getString()));
        t.screenshot("owner-menu-pip-sitting");
        changeCoat(t, dogId, FrenchieVariant.BRINDLE);
        open(t, dogId);
        t.awaitClient("The menu identifies Pip's brindle coat", mc -> mc.screen instanceof OwnerScreen menu
                && menu.getNarrationMessage().getString().contains(Component.translatable("frenchie.frenchies.owner.coat.brindle").getString()));
        t.screenshot("owner-menu-brindle-coat");
        changeCoat(t, dogId, FrenchieVariant.FAWN);
        open(t, dogId);
        choose(t, "follow");
        t.awaitServer("Following clears Pip's sit order", p -> !dog(p, dogId).isOrderedToSit());
        open(t, dogId);
        t.screenshot("owner-menu-stocked-basket");
        choose(t, "stay");
        t.awaitClient("Pip chooses a stocked toy on his own while staying by his bed", mc -> {
            if (!(mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog)) return false;
            return dog.playPose() == PlayPose.BASKET_CARRY || dog.playPose() == PlayPose.BUBBLE_NOSE;
        });
        t.server("Both original named toys remain in their slots after play", owner -> {
            var basket = (ToyBasketBlockEntity) PlaytestLevel.of(owner).getBlockEntity(BASKET);
            Playtest.require(basket != null && BALL_NAME.equals(basket.getToy(0).getHoverName())
                    && BUBBLES_NAME.equals(basket.getToy(1).getHoverName())
                    && basket.getToy(0).getCount() == 1 && basket.getToy(1).getCount() == 1
                    && owner.getInventory().isEmpty(), "Toy custody changed during play");
        });
        UUID[] identity = new UUID[1];
        t.server("Wear a carrier with thirteen torches in the offhand", owner -> {
            var dog = dog(owner, dogId);
            dog.sitDown();
            dog.getNavigation().stop();
            dog.snapTo(BASKET.west(), 0, 0);
            identity[0] = dog.getUUID();
            owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
            owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH, 13));
        });
        standInFrontOfPip(t, dogId);
        t.awaitClient("See the torches before opening Pip's menu", mc ->
                mc.player.getOffhandItem().is(Items.TORCH) && mc.player.getOffhandItem().getCount() == 13);
        open(t, dogId);
        choose(t, "carry");
        t.awaitServer("Carry Pip exactly once", owner -> FrontpackAttachments.pack(owner).hasCarriedFrenchie()
                && PlaytestLevel.of(owner).getEntity(identity[0]) == null);
        FrontpackPlaytest.openPackedMenu(t);
        t.screenshot("owner-menu-packed-release");
        t.awaitClient("Dismiss the menu and keep Pip in the carrier", mc ->
                DeliveryPlaytest.pressLabel(mc, net.minecraft.network.chat.CommonComponents.GUI_DONE.getString()));
        t.awaitServer("Closing the menu kept Pip in the pack", owner ->
                FrontpackAttachments.pack(owner).hasCarriedFrenchie() && PlaytestLevel.of(owner).getEntity(identity[0]) == null);
        FrontpackPlaytest.openPackedMenu(t);
        choose(t, "put_down");
        t.awaitServer("Put Pip down on safe ground and retain all offhand torches", owner ->
                !FrontpackAttachments.pack(owner).hasCarriedFrenchie()
                        && PlaytestLevel.of(owner).getEntity(identity[0]) instanceof FrenchieEntity restored
                        && restored.isOwnedBy(owner) && restored.getName().getString().equals("Pip")
                        && restored.getVariant() == FrenchieVariant.FAWN
                        && owner.getOffhandItem().is(Items.TORCH) && owner.getOffhandItem().getCount() == 13);

    }

    private static void changeCoat(Playtest t, int[] id, FrenchieVariant coat) {
        choose(t, coat.name().toLowerCase(java.util.Locale.ROOT));
        t.awaitServer("The same seated dog wears the selected coat", p -> {
            var dog = dog(p, id);
            return dog != null && dog.getVariant() == coat && dog.isOwnedBy(p) && dog.isOrderedToSit();
        });
        t.awaitClient("The selected coat reaches the owner's client", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.getVariant() == coat);
    }

    private static FrenchieEntity dog(ServerPlayer player, int[] id) {
        return (FrenchieEntity) PlaytestLevel.of(player).getEntity(id[0]);
    }

    private static void stock(Playtest t, boolean ball) {
        var item = ball ? FrenchieRegistry.SQUEAKY_TOY.get() : FrenchieRegistry.BUBBLE_TOY.get();
        t.server("Place the named " + item + " in the owner's main hand", owner -> {
            var stack = new ItemStack(item);
            stack.set(DataComponents.CUSTOM_NAME, ball ? BALL_NAME : BUBBLES_NAME);
            owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        });
        t.awaitClient("Aim at the matching basket slot", mc -> {
            var target = Vec3.atLowerCornerOf(BASKET).add(ball ? 0.26 : 0.76, 0.35, 0.5);
            mc.player.lookAt(Anchor.EYES, target);
            return mc.player.getMainHandItem().is(item) && mc.hitResult instanceof BlockHitResult hit
                    && hit.getBlockPos().equals(BASKET) && (hit.getLocation().x < BASKET.getX() + 0.5) == ball;
        });
        click(t);
    }

    private static void basketState(Playtest t, boolean ball, boolean bubbles) {
        t.awaitClient("See the basket slots update with empty hands", mc -> {
            var state = mc.level.getBlockState(BASKET);
            return mc.player.getMainHandItem().isEmpty() && state.is(FrenchieRegistry.TOY_BASKET.get())
                    && state.getValue(ToyBasketBlock.HAS_BALL) == ball
                    && state.getValue(ToyBasketBlock.HAS_BUBBLES) == bubbles;
        });
    }

    private static void portrait(Playtest t, String stem) {
        var target = Vec3.atLowerCornerOf(BASKET).add(0, 0.38, 0.5);
        var eye = target.add(0.8, 1.2, 2.1);
        t.client("Frame the basket slots beside Pip", mc -> AdventureOutfitPlaytest.camera(mc, eye, target));
        t.screenshot(stem);
        t.client("Return to the owner's viewpoint", mc -> {
            mc.setCameraEntity(mc.player);
            //? if <26.3 {
            mc.options.hideGui = false;
            //?} else {
            /*if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            *///?}
        });
    }

    private static void standInFrontOfPip(Playtest t, int[] id) {
        // The basket portraits use an offset view. Interact from the clear tile in front of Pip.
        var feet = Vec3.atBottomCenterOf(BASKET.west().south(2));
        t.server("Move the owner in front of Pip", owner ->
                owner.teleportTo(PlaytestLevel.of(owner), feet.x, feet.y, feet.z, Set.of(), 180, 15, true));
        t.awaitClient("See the owner and Pip within interaction reach", mc ->
                mc.player.distanceToSqr(feet) < 0.01 && mc.level.getEntity(id[0]) instanceof FrenchieEntity dog
                        && mc.player.distanceToSqr(dog) < 6.25);
    }

    private static void open(Playtest t, int[] id) {
        t.client("Press crouch", mc -> mc.options.keyShift.setDown(true));
        t.awaitClient("Crouch with an empty main hand", mc -> mc.screen == null
                && mc.player.isShiftKeyDown() && mc.player.getMainHandItem().isEmpty());
        t.awaitClient("Aim at Pip from the owner's viewpoint", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getBoundingBox().getCenter());
            return mc.getCameraEntity() == mc.player && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == dog;
        });
        t.awaitServer("Pip's owner is crouching", ServerPlayer::isShiftKeyDown);
        click(t);
        t.awaitClient("The owner menu opens", mc -> mc.screen instanceof OwnerScreen);
        t.client("Release crouch", mc -> mc.options.keyShift.setDown(false));
    }

    private static void click(Playtest t) {
        t.client("Use the targeted object", mc -> KeyMapping.click(mc.options.keyUse.getKey()));
    }

    private static void choose(Playtest t, String action) {
        t.awaitClient("Click the " + action + " button", mc -> DeliveryPlaytest.pressOwnerAction(mc, action));
    }
}
