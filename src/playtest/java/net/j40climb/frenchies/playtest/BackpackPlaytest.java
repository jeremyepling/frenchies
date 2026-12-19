package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.test.FrenchiePen;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackScreen;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackSettingsScreen;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

final class BackpackPlaytest {
    private static final int BLUE = 0x305F93;
    private static final int AMBER = 0xD5A05A;
    private static final Component PACK_NAME = Component.literal("Pip's expedition pack");

    static void steps(Playtest t, int phase) {
        Playtest.require(phase == 1, "The backpack capture runs in one session");
        int[] id = new int[1];
        t.server("Prepare the pen, Pip, and a dyed gold travel pack", owner -> {
            var level = owner.level().getServer().overworld();
            var server = level.getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
            level.getServer().setWeatherParameters(6000, 0, false, false);
            FrenchiePen.place(level, new BlockPos(-3, 200, -6));
            owner.teleportTo(level, 2.25, 201, 1.75, Set.of(), 125, 20, true);
            owner.setGameMode(GameType.SURVIVAL);
            owner.getInventory().clearContent();
            var dog = FrenchieRegistry.FRENCHIE.get().spawn(level, new BlockPos(0, 201, 0), EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not spawn the camera subject");
            dog.tame(owner);
            dog.setCustomName(Component.literal("Pip"));
            dog.setNoAi(true);
            dog.setYRot(180);
            dog.setYHeadRot(180);
            dog.setYBodyRot(180);
            id[0] = dog.getId();
            var stack = new ItemStack(ModItems.GOLD_BACKPACK.get());
            stack.set(DataComponents.CUSTOM_NAME, PACK_NAME);
            var wrapper = BackpackWrapper.fromStack(stack);
            wrapper.setColors(BLUE, AMBER);
            wrapper.setContentsUuid(UUID.randomUUID());
            wrapper.getInventoryHandler().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 11));
            wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.PICKUP_UPGRADE.get()));
            owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        });
        t.awaitClient("Wait for the owner to hold the gold pack", mc -> mc.player.getMainHandItem().is(ModItems.GOLD_BACKPACK.get()));
        clickDog(t, id, false);
        t.awaitClient("Verify the tracked dog wears the blue-and-amber pack", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            var appearance = dog.backpackAppearance();
            if (!appearance.is(ModItems.GOLD_BACKPACK.get())) return false;
            var wrapper = BackpackWrapper.fromStack(appearance);
            return PACK_NAME.equals(appearance.getHoverName()) && (wrapper.getMainColor() & 0xFFFFFF) == BLUE
                    && (wrapper.getAccentColor() & 0xFFFFFF) == AMBER && mc.player.getMainHandItem().isEmpty();
        });
        t.settleFrames(8);
        t.screenshot("backpack-worn-rear-three-quarter", mc -> aim(mc, id[0]));

        clickDog(t, id, true);
        t.awaitClient("Choose Open Backpack", mc -> DeliveryPlaytest.pressOwnerAction(mc, "open_backpack"));
        t.awaitClient("Wait for the named native backpack screen to show the eleven amethyst shards", mc ->
                mc.screen instanceof BackpackScreen screen && PACK_NAME.equals(screen.getTitle())
                        && screen.getMenu().getSlot(0).getItem().is(Items.AMETHYST_SHARD)
                        && screen.getMenu().getSlot(0).getItem().getCount() == 11);
        t.settleFrames(2);
        t.screenshot("backpack-native-inventory");
        t.client("Open the provider's Settings screen", mc -> ((BackpackScreen) mc.screen).getMenu().openSettings());
        t.awaitClient("Wait for the provider's Settings screen", mc -> mc.screen instanceof BackpackSettingsScreen);
        t.settleFrames(2);
        t.screenshot("backpack-native-settings");
        //? if >=26.1 {
        t.client("Use the provider's back action", mc -> mc.screen.onClose());
        //?} else {
        /*t.client("Use the provider's back action", mc -> mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0));
        *///?}
        t.awaitClient("Verify that Back returns to Pip's pack", mc ->
                mc.screen instanceof BackpackScreen screen && PACK_NAME.equals(screen.getTitle()));
        t.client("Close Pip's pack and release the crouch key", mc -> {
            mc.player.closeContainer();
            mc.options.keyShift.setDown(false);
        });
        t.awaitClient("Verify the dog remains equipped after closing", mc -> mc.screen == null
                && mc.level.getEntity(id[0]) instanceof FrenchieEntity dog
                && dog.backpackAppearance().is(ModItems.GOLD_BACKPACK.get()));

        for (var tier : List.of(new Tier("iron", ModItems.IRON_BACKPACK.get(), 0x963C46, 0xD4D7DD),
                new Tier("diamond", ModItems.DIAMOND_BACKPACK.get(), 0x286B50, 0x53C9BC))) {
            t.server("Empty both hands to manage the worn pack", owner -> {
                owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                owner.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            });
            t.awaitClient("Wait for an empty hand", mc -> mc.player.getMainHandItem().isEmpty());
            clickDog(t, id, true);
            t.awaitClient("Choose Remove Backpack", mc -> DeliveryPlaytest.pressOwnerAction(mc, "remove_backpack"));
            t.awaitClient("Wait for the previous backpack to come off", mc ->
                    mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.backpackAppearance().isEmpty());
            t.server("Give the owner the dyed " + tier.name + " backpack", owner -> {
                var pack = new ItemStack(tier.item);
                var wrapper = BackpackWrapper.fromStack(pack);
                wrapper.setColors(tier.main, tier.accent);
                if (tier.item == ModItems.DIAMOND_BACKPACK.get()) {
                    wrapper.setContentsUuid(UUID.randomUUID());
                    wrapper.getInventoryHandler().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 11));
                    wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.PICKUP_UPGRADE.get()));
                }
                owner.setItemInHand(InteractionHand.MAIN_HAND, pack);
            });
            t.awaitClient("Wait for the owner to hold the " + tier.name + " backpack",
                    mc -> mc.player.getMainHandItem().is(tier.item));
            clickDog(t, id, false);
            t.awaitClient("Verify the dyed " + tier.name + " backpack reached the dog", mc -> {
                if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                        || !dog.backpackAppearance().is(tier.item)) return false;
                var wrapper = BackpackWrapper.fromStack(dog.backpackAppearance());
                return (wrapper.getMainColor() & 0xFFFFFF) == tier.main && (wrapper.getAccentColor() & 0xFFFFFF) == tier.accent;
            });
            t.settleFrames(3);
            t.screenshot("backpack-worn-" + tier.name + "-rear-three-quarter", mc -> aim(mc, id[0]));
        }
        fitPoses(t, id);
        //? if <26.1 {
        /*LegacyBackpackVisualPlaytest.steps(t, id);
        *///?}
    }

    private static void fitPoses(Playtest t, int[] id) {
        t.awaitServer("Confirm the diamond pack actually holds its contents and upgrade", owner -> {
            if (!(owner.level().getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            var wrapper = BackpackWrapper.fromStack(dog.backpack().wornStack());
            return ItemStack.matches(wrapper.getInventoryHandler().getStackInSlot(0), new ItemStack(Items.AMETHYST_SHARD, 11))
                    && wrapper.getUpgradeHandler().getStackInSlot(0).is(ModItems.PICKUP_UPGRADE.get());
        });
        t.server("Seat the dog for the backpack fit portrait",
                owner -> ((FrenchieEntity) owner.level().getEntity(id[0])).sitDown());
        portrait(t, id, "backpack-fit-sitting",
                dog -> dog.isSitting() && dog.sitPoseAnimationState.isStarted(),
                new Vec3(1.20, 0.60, 1.25));
        t.server("Let the Frenchie settle beside its sleeping owner", owner -> {
            ((FrenchieEntity) owner.level().getEntity(id[0])).standUp();
            owner.level().setBlockAndUpdate(new BlockPos(-1, 201, -1), Blocks.LANTERN.defaultBlockState());
            time(owner, "midnight");
            var pillow = new BlockPos(-1, 201, 0);
            var bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
            owner.level().setBlock(pillow.south(), bed.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
            owner.level().setBlock(pillow, bed.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
            owner.startSleeping(pillow);
        });
        portrait(t, id, "backpack-fit-sleeping",
                dog -> dog.isFrenchieSleeping() && dog.sleepAnimationState.isStarted() && dog.getSleepTime() >= 25,
                new Vec3(1.35, 0.68, 1.13));
        t.server("Bring back daylight and place the Frenchie in a lit water basin", owner -> {
            if (owner.isSleeping()) owner.stopSleepInBed(true, true);
            time(owner, "noon");
            var level = owner.level();
            for (var pos : BlockPos.betweenClosed(6, 200, 0, 10, 203, 4)) {
                boolean rim = pos.getX() == 6 || pos.getX() == 10 || pos.getZ() == 0 || pos.getZ() == 4;
                var block = pos.getY() == 200 ? Blocks.SEA_LANTERN : rim ? Blocks.PRISMARINE : Blocks.WATER;
                level.setBlockAndUpdate(pos, block.defaultBlockState());
            }
            owner.teleportTo(level, 6.5, 204, 2.5, Set.of(), -90, 30, true);
            var dog = (FrenchieEntity) level.getEntity(id[0]);
            dog.snapTo(8.5, 202.2, 2.5, 180, 0);
            dog.setDeltaMovement(Vec3.ZERO);
            dog.setNoAi(false);
        });
        portrait(t, id, "backpack-fit-swimming",
                dog -> dog.isInWater() && dog.swimAnimationState.isStarted() && !dog.isFrenchieSleeping(),
                new Vec3(1.23, 0.48, 1.03));
    }

    private static void portrait(Playtest t, int[] id, String file, Predicate<FrenchieEntity> pose, Vec3 offset) {
        var readyTick = new int[]{-1};
        t.awaitClient("Settle the camera and confirm " + file, mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || !dog.backpackAppearance().is(ModItems.DIAMOND_BACKPACK.get()) || !pose.test(dog)) {
                readyTick[0] = -1;
                return false;
            }
            frame(mc, id[0], offset);
            if (readyTick[0] < 0) readyTick[0] = mc.player.tickCount + 12;
            return mc.player.tickCount >= readyTick[0];
        });
        t.settleFrames(2);
        t.screenshot(file, mc -> frame(mc, id[0], offset));
    }

    static void frame(Minecraft mc, int id, Vec3 offset) {
        if (mc.level.getEntity(id) instanceof FrenchieEntity dog) {
            var center = dog.position().add(0, 0.28, 0);
            var side = offset.yRot((float) -Math.toRadians(dog.yBodyRot));
            AdventureOutfitPlaytest.camera(mc, center.add(side), center);
        }
    }

    private static void time(ServerPlayer owner, String time) {
        var server = owner.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set " + time);
    }

    static void clickDog(Playtest t, int[] id, boolean crouch) {
        t.client("Set the owner's crouch key", mc -> mc.options.keyShift.setDown(crouch));
        t.awaitClient("Aim at Pip within interaction reach", mc -> aim(mc, id[0])
                && mc.player.isShiftKeyDown() == crouch && mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity().getId() == id[0]);
        t.client("Use the real client interaction key", mc -> PlaytestPlatform.use(mc));
    }

    private static boolean aim(Minecraft mc, int id) {
        if (!(mc.level.getEntity(id) instanceof FrenchieEntity dog)) return false;
        mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
        return true;
    }

    private record Tier(String name, Item item, int main, int accent) {}
}
