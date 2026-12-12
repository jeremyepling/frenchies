package net.j40climb.frenchies.playtest;

import java.util.Set;
import java.util.UUID;
import net.j40climb.frenchies.common.block.ToyBasketBlock;
import net.j40climb.frenchies.common.block.ToyBasketBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.Journal;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerScreen;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.test.FrenchiePen;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//? if <26.1 {
/*import net.minecraft.world.level.gamerules.GameRules;
*///?}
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
    static final int NOON_TICKS = 6000;
    static final int MIDNIGHT_TICKS = 18000;
    // Keep the fixture above the development structures in the copied save.
    private static final BlockPos BASKET = new BlockPos(0, 281, 0);
    private static final Vec3 BASKET_VIEW = Vec3.atLowerCornerOf(BASKET).add(0.5, 0, 2.9);
    private static final Component BALL_NAME = Component.literal("Pip's ball");
    private static final Component BUBBLES_NAME = Component.literal("Pip's bubbles");

    static void steps(Playtest t) {
        UUID dogId = UUID.randomUUID();
        t.server("Place Pip beside the empty basket in a sunny pen", owner -> {
            var level = PlaytestLevel.of(owner).getServer().overworld();
            FrenchiePen.place(level, BASKET.offset(-3, -1, -6));
            level.setBlockAndUpdate(BASKET, FrenchieRegistry.TOY_BASKET.get().defaultBlockState());
            owner.teleportTo(level, BASKET_VIEW.x, BASKET_VIEW.y, BASKET_VIEW.z, Set.of(), 180, 15, true);
            owner.setGameMode(GameType.SURVIVAL);
            owner.getInventory().clearContent();
            var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not create Pip");
            dog.setUUID(dogId);
            dog.snapTo(BASKET.west(), 0, 0);
            dog.tame(owner);
            dog.setVariant(FrenchieVariant.FAWN);
            dog.setCustomName(Component.literal("Pip"));
            dog.sitDown();
            Playtest.require(level.addFreshEntity(dog), "Could not add Pip");
            var bed = BASKET.west(2);
            level.setBlockAndUpdate(bed, FrenchieRegistry.DOG_BED.get().defaultBlockState());
            Playtest.require(dog.assignPetBed(owner, bed), "Could not assign the play-area bed");
        });
        t.awaitClient("Arrive at the basket viewing position", mc -> mc.player.distanceToSqr(BASKET_VIEW) < 0.01);
        captureAt(t, NOON_TICKS, "noon");
        basketState(t, false, false);
        t.awaitClient("Find Pip on the owner's client", mc -> mc.level.getEntity(dogId) instanceof FrenchieEntity);
        // Let the two pen sections rebuild after placing the structure in the copied world.
        t.awaitClient("Let the pen render before the first portrait", mc -> mc.level.getEntity(dogId) instanceof FrenchieEntity pip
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
        t.awaitClient("The idle menu omits the No job label", mc -> mc.screen instanceof OwnerScreen menu
                && !menu.getNarrationMessage().getString().contains(
                Component.translatable("frenchie.frenchies.owner.job.idle").getString()));
        DeliveryPlaytest.requireNoButton(t, Component.translatable("frenchie.frenchies.owner.sit"));
        DeliveryPlaytest.requireNoButton(t, CommonComponents.GUI_DONE);
        t.screenshot("owner-menu-fawn-day");
        choose(t, "theme.auto");
        choose(t, "theme.light");
        t.awaitClient("The manual dark theme overrides noon", mc -> mc.level.getDefaultClockTime() == NOON_TICKS
                && Journal.current() == Journal.DARK);
        choose(t, "theme.dark");
        t.awaitClient("Automatic restores the light theme at noon", mc ->
                Journal.THEME.key().equals("auto") && Journal.current() == Journal.LIGHT);
        DeliveryPlaytest.closeWithEscape(t, OwnerScreen.class);
        open(t, dogId);
        changeCoat(t, dogId, FrenchieVariant.BRINDLE);
        captureAt(t, MIDNIGHT_TICKS, "midnight");
        open(t, dogId);
        t.awaitClient("The menu identifies Pip's brindle coat", mc -> mc.screen instanceof OwnerScreen menu
                && menu.getNarrationMessage().getString().contains(Component.translatable("frenchie.frenchies.owner.coat.brindle").getString()));
        t.screenshot("owner-menu-brindle-night");
        changeCoat(t, dogId, FrenchieVariant.FAWN);
        captureAt(t, NOON_TICKS, "noon");
        open(t, dogId);
        choose(t, "follow");
        t.awaitServer("Following clears Pip's sit order", p ->
                PlaytestLevel.of(p).getEntity(dogId) instanceof FrenchieEntity pip && !pip.isOrderedToSit());
        open(t, dogId);
        t.awaitClient("The menu reports that Pip is following", mc -> mc.screen instanceof OwnerScreen menu
                && menu.getNarrationMessage().getString().contains(
                Component.translatable("frenchie.frenchies.owner.mode.follow").getString()));
        DeliveryPlaytest.requireNoButton(t, Component.translatable("frenchie.frenchies.owner.follow"));
        t.screenshot("owner-menu-fawn-following");
        choose(t, "sit");
        t.awaitServer("Sit seats Pip again", p ->
                PlaytestLevel.of(p).getEntity(dogId) instanceof FrenchieEntity pip && pip.isOrderedToSit());
        open(t, dogId);
        DeliveryPlaytest.requireNoButton(t, Component.translatable("frenchie.frenchies.owner.sit"));
        choose(t, "follow");
        t.awaitServer("Pip follows before the bed order", p ->
                PlaytestLevel.of(p).getEntity(dogId) instanceof FrenchieEntity pip && !pip.isOrderedToSit());
        open(t, dogId);
        t.screenshot("owner-menu-stocked-basket");
        choose(t, "stay");
        t.awaitClient("Pip chooses a stocked toy on his own while staying by his bed", mc -> {
            if (!(mc.level.getEntity(dogId) instanceof FrenchieEntity dog)) return false;
            return dog.playPose() == PlayPose.BASKET_CARRY || dog.playPose() == PlayPose.BUBBLE_NOSE;
        });
        t.server("Both original named toys remain in their slots after play", owner -> {
            var basket = (ToyBasketBlockEntity) PlaytestLevel.of(owner).getBlockEntity(BASKET);
            Playtest.require(basket != null && BALL_NAME.equals(basket.getToy(0).getHoverName())
                    && BUBBLES_NAME.equals(basket.getToy(1).getHoverName())
                    && basket.getToy(0).getCount() == 1 && basket.getToy(1).getCount() == 1
                    && owner.getInventory().isEmpty(), "Toy custody changed during play");
        });
        t.server("Bring Pip into reach after the basket play", owner -> {
            var pip = dog(owner, dogId);
            pip.interruptPlay();
            pip.getNavigation().stop();
            pip.snapTo(BASKET.west(), 0, 0);
        });
        standInFrontOfPip(t, dogId);
        open(t, dogId);
        t.awaitClient("The menu reports that Pip is staying near his bed", mc -> mc.screen instanceof OwnerScreen menu
                && menu.getNarrationMessage().getString().contains(
                Component.translatable("frenchie.frenchies.owner.mode.stay").getString()));
        DeliveryPlaytest.requireNoButton(t, Component.translatable("frenchie.frenchies.owner.sit"));
        choose(t, "follow");
        t.awaitServer("Follow recalls Pip from his bed", p ->
                PlaytestLevel.of(p).getEntity(dogId) instanceof FrenchieEntity pip && !pip.isStayingAtPetBed());
        t.server("Wear a carrier with thirteen torches in the offhand", owner -> {
            var dog = dog(owner, dogId);
            dog.sitDown();
            dog.getNavigation().stop();
            dog.snapTo(BASKET.west(), 0, 0);
            owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
            owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH, 13));
        });
        standInFrontOfPip(t, dogId);
        t.awaitClient("See the torches before opening Pip's menu", mc ->
                mc.player.getOffhandItem().is(Items.TORCH) && mc.player.getOffhandItem().getCount() == 13);
        open(t, dogId);
        choose(t, "carry");
        t.awaitServer("Carry Pip exactly once", owner -> FrontpackAttachments.pack(owner).hasCarriedFrenchie()
                && PlaytestLevel.of(owner).getEntity(dogId) == null);
        FrontpackPlaytest.openPackedMenu(t);
        DeliveryPlaytest.requireNoButton(t, CommonComponents.GUI_DONE);
        t.screenshot("owner-menu-packed-release");
        DeliveryPlaytest.closeWithEscape(t, OwnerScreen.class);
        t.awaitServer("Closing the menu kept Pip in the pack", owner ->
                FrontpackAttachments.pack(owner).hasCarriedFrenchie() && PlaytestLevel.of(owner).getEntity(dogId) == null);
        FrontpackPlaytest.openPackedMenu(t);
        choose(t, "put_down");
        t.awaitServer("Put Pip down on safe ground and retain all offhand torches", owner ->
                !FrontpackAttachments.pack(owner).hasCarriedFrenchie()
                        && PlaytestLevel.of(owner).getEntity(dogId) instanceof FrenchieEntity restored
                        && restored.isOwnedBy(owner) && restored.getName().getString().equals("Pip")
                        && restored.getVariant() == FrenchieVariant.FAWN
                        && owner.getOffhandItem().is(Items.TORCH) && owner.getOffhandItem().getCount() == 13);

    }

    static void captureAt(Playtest t, int ticks, String time) {
        t.server("Hold the Overworld at clear " + time, p -> {
            var level = PlaytestLevel.of(p).getServer().overworld();
            //? if >=26.1 {
            var clock = level.dimensionType().defaultClock().orElseThrow();
            var clocks = level.getServer().clockManager();
            clocks.setPaused(clock, true);
            clocks.setTotalTicks(clock, ticks);
            //?} else {
            /*level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            level.setDayTime(ticks);
            *///?}
            level.getServer().setWeatherParameters(24000, 0, false, false);
        });
        t.awaitClient("See clear " + time + " on the client", mc ->
                mc.level.getDefaultClockTime() == ticks && mc.level.getRainLevel(1F) == 0F
                        && mc.level.getThunderLevel(1F) == 0F);
    }

    private static void changeCoat(Playtest t, UUID id, FrenchieVariant coat) {
        choose(t, coat.name().toLowerCase(java.util.Locale.ROOT));
        t.awaitServer("The same seated dog wears the selected coat", p -> {
            var dog = dog(p, id);
            return dog != null && dog.getVariant() == coat && dog.isOwnedBy(p) && dog.isOrderedToSit();
        });
        t.awaitClient("The selected coat reaches the owner's client", mc ->
                mc.level.getEntity(id) instanceof FrenchieEntity dog && dog.getVariant() == coat);
    }

    private static FrenchieEntity dog(ServerPlayer player, UUID id) {
        return (FrenchieEntity) PlaytestLevel.of(player).getEntity(id);
    }

    private static void stock(Playtest t, boolean ball) {
        var item = ball ? FrenchieRegistry.SQUEAKY_TOY.get() : FrenchieRegistry.BUBBLE_TOY.get();
        t.server("Place the named " + item + " in the owner's main hand", owner -> {
            var stack = new ItemStack(item);
            stack.set(DataComponents.CUSTOM_NAME, ball ? BALL_NAME : BUBBLES_NAME);
            owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        });
        t.awaitClient("See the named toy in the owner's main hand", mc -> {
            var held = mc.player.getMainHandItem();
            return held.is(item) && (ball ? BALL_NAME : BUBBLES_NAME).equals(held.getHoverName());
        });
        t.awaitClient("Aim at the matching basket slot", mc -> {
            var target = Vec3.atLowerCornerOf(BASKET).add(ball ? 0.26 : 0.76, 0.35, 0.5);
            mc.player.lookAt(Anchor.EYES, target);
            return mc.getCameraEntity() == mc.player && mc.hitResult instanceof BlockHitResult hit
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

    private static void standInFrontOfPip(Playtest t, UUID id) {
        // The basket portraits use an offset view. Interact from the clear tile in front of Pip.
        var feet = Vec3.atBottomCenterOf(BASKET.west().south(2));
        t.server("Move the owner in front of Pip", owner ->
                owner.teleportTo(PlaytestLevel.of(owner), feet.x, feet.y, feet.z, Set.of(), 180, 15, true));
        t.awaitClient("See the owner and Pip within interaction reach", mc ->
                mc.player.distanceToSqr(feet) < 0.01 && mc.level.getEntity(id) instanceof FrenchieEntity dog
                        && mc.player.distanceToSqr(dog) < 6.25);
    }

    private static void open(Playtest t, UUID id) {
        t.client("Press crouch", mc -> mc.options.keyShift.setDown(true));
        t.awaitClient("Crouch with an empty main hand", mc -> mc.screen == null
                && mc.player.isShiftKeyDown() && mc.player.getMainHandItem().isEmpty());
        t.awaitClient("Aim at Pip from the owner's viewpoint", mc -> {
            if (!(mc.level.getEntity(id) instanceof FrenchieEntity dog)) return false;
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
