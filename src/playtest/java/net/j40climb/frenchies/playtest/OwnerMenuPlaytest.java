package net.j40climb.frenchies.playtest;

import java.util.Set;
import net.j40climb.frenchies.common.block.ToyBasketBlock;
import net.j40climb.frenchies.common.block.ToyBasketBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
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
import net.minecraft.world.item.ItemStack;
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
            dogId[0] = dog.getId();
        });
        basketState(t, false, false);
        portrait(t, "basket-empty-by-pip");
        stock(t, true);
        basketState(t, true, false);
        portrait(t, "basket-ball-west-slot");
        stock(t, false);
        basketState(t, true, true);
        portrait(t, "basket-ball-and-bubbles");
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
        choose(t, "play_with_toy");
        t.awaitClient("Pip visibly plays with a stocked toy", mc -> {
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

    private static void open(Playtest t, int[] id) {
        t.awaitClient("Crouch and aim at Pip with empty hands", mc -> {
            mc.options.keyShift.setDown(true);
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return mc.screen == null && mc.player.isShiftKeyDown() && mc.player.getMainHandItem().isEmpty()
                    && mc.player.getOffhandItem().isEmpty() && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == dog;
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
        t.awaitClient("Click the " + action + " button", mc -> DeliveryPlaytest.pressLabel(mc,
                Component.translatable("frenchie.frenchies.owner." + action).getString()));
    }
}
