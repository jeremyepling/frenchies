package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;

import java.util.List;
import java.util.Set;

final class DogTreatKitchenPlaytest {
    private static final BlockPos POT = new BlockPos(1, 202, -1);
    private static final int BOWL_SLOT = 7;
    private static final int OUTPUT = 8;

    static void steps(Playtest t, int phase) {
        Playtest.require(phase == 1, "The kitchen capture runs in one session");
        var dogId = new int[1];
        var settle = new int[1];
        var pot = new AbstractContainerMenu[1];
        var stew = treat("hearty_dog_stew");
        t.server("Build a kitchen and stock the real Farmer's Delight pot", owner -> {
            var level = prepareStudio(owner, Blocks.BIRCH_PLANKS);
            for (var pos : BlockPos.betweenClosed(-1, 201, -1, 4, 201, -1)) {
                level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
            }
            level.setBlockAndUpdate(POT.below(), Blocks.CAMPFIRE.defaultBlockState());
            level.setBlockAndUpdate(POT, block("farmersdelight", "cooking_pot").defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(-1, 202, -1), Blocks.CAKE.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(4, 202, -1), Blocks.FLOWER_POT.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(0, 202, -3), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(3, 202, -3), Blocks.LANTERN.defaultBlockState());
            owner.teleportTo(level, 2.3, 201, 2.5, Set.of(), 155, 22, true);
        });
        t.awaitClient("Wait for the owner and the native Cooking Pot to load in the kitchen", mc ->
                mc.player.position().distanceToSqr(2.3, 201, 2.5) < 4
                        && mc.level.getBlockState(POT).is(block("farmersdelight", "cooking_pot")));
        t.server("Seat the Frenchie in the loaded kitchen", owner -> {
            var dog = spawn(owner, new BlockPos(2, 201, 0));
            dog.sitDown();
            dog.setNoAi(true);
            dogId[0] = dog.getId();
        });
        t.awaitClient("Wait for kitchen geometry and the seated dog", mc -> mc.level.getEntity(dogId[0]) instanceof FrenchieEntity);
        t.client("Allow the workshop section meshes to upload", mc -> settle[0] = mc.player.tickCount + 35);
        t.awaitClient("Wait for the kitchen to settle", mc -> mc.player.tickCount >= settle[0]);
        t.server("Open the native pot and place ingredients into its real slots", owner -> {
            select(owner, POT);
            pot[0] = owner.containerMenu;
            Playtest.require(pot[0] != owner.inventoryMenu, "The native cooking pot did not open");
            var ingredients = List.of(Items.COOKED_BEEF, Items.CARROT, Items.POTATO);
            for (int i = 0; i < ingredients.size(); i++) {
                owner.getInventory().setItem(9 + i, new ItemStack(ingredients.get(i)));
                Playtest.require(!pot[0].quickMoveStack(owner, 9 + i).isEmpty(), "The pot rejected an ingredient");
            }
            owner.getInventory().setItem(9, new ItemStack(Items.BOWL));
            Playtest.require(!pot[0].quickMoveStack(owner, 9).isEmpty() && pot[0].getSlot(BOWL_SLOT).getItem().is(Items.BOWL),
                    "The pot rejected the serving bowl");
            owner.getInventory().setItem(0, new ItemStack(treat("homemade_dog_biscuit"), 4));
            owner.getInventory().setItem(1, new ItemStack(treat("chicken_training_treat"), 4));
        });
        t.awaitClient("Observe all three treats in the native Cooking Pot and player hotbar", mc ->
                mc.player.containerMenu != mc.player.inventoryMenu
                        && mc.player.containerMenu.getSlot(OUTPUT).getItem().is(stew)
                        && mc.player.getInventory().getItem(0).is(treat("homemade_dog_biscuit"))
                        && mc.player.getInventory().getItem(1).is(treat("chicken_training_treat")));
        t.screenshot("farmers-delight-native-pot-three-treats", mc -> mc.getToastManager().clear());
        t.server("Take the actual stew serving and close the pot", owner -> {
            Playtest.require(pot[0].quickMoveStack(owner, OUTPUT).is(stew), "Taking stew from the pot failed");
            owner.closeContainer();
            var inventory = owner.getInventory();
            int slot = inventory.findSlotMatchingItem(new ItemStack(stew));
            Playtest.require(slot >= 0, "The cooked stew did not reach the owner");
            var serving = inventory.removeItem(slot, 1);
            if (!owner.getMainHandItem().isEmpty()) inventory.setItem(10, owner.getMainHandItem());
            owner.setItemInHand(InteractionHand.MAIN_HAND, serving);
        });
        t.awaitClient("Frame the seated dog beside the campfire with the cooked stew in hand", mc -> {
            if (!(mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog)) return false;
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            return mc.player.getMainHandItem().is(stew) && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == dog;
        });
        t.screenshot("farmers-delight-kitchen-before-feeding", mc -> mc.getToastManager().clear());
        t.client("Feed the Frenchie the real cooked serving", mc -> KeyMapping.click(mc.options.keyUse.getKey()));
        t.awaitClient("Observe the reward and the returned empty bowl", mc ->
                mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.celebrationBow(1) > 0
                        && mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BOWL));
        t.screenshot("farmers-delight-kitchen-after-feeding", mc -> mc.getToastManager().clear());
    }

    private static Item treat(String path) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("frenchies", path)).orElseThrow();
    }

    static ServerLevel prepareStudio(ServerPlayer owner, Block floor) {
        var level = owner.level().getServer().overworld();
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
        server.setWeatherParameters(6000, 0, false, false);
        owner.teleportTo(level, 3.5, 201, 2.5, Set.of(), 180, 20, true);
        owner.setGameMode(GameType.SURVIVAL);
        owner.getInventory().clearContent();
        for (var pos : BlockPos.betweenClosed(-3, 200, -4, 13, 200, 5)) {
            boolean border = pos.getX() == -3 || pos.getX() == 13 || pos.getZ() == -4 || pos.getZ() == 5;
            level.setBlockAndUpdate(pos, (border ? Blocks.STONE_BRICKS : floor).defaultBlockState());
        }
        for (var pos : BlockPos.betweenClosed(-3, 201, -4, 13, 203, -4)) {
            level.setBlockAndUpdate(pos, (pos.getY() == 201 ? Blocks.STONE_BRICKS : Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState());
        }
        return level;
    }

    static FrenchieEntity spawn(ServerPlayer owner, BlockPos pos) {
        var dog = FrenchieRegistry.FRENCHIE.get().spawn(owner.level(), pos, EntitySpawnReason.COMMAND);
        Playtest.require(dog != null, "Could not spawn the kitchen Frenchie");
        dog.tame(owner);
        dog.setAge(0);
        return dog;
    }

    static void select(ServerPlayer owner, BlockPos pos) {
        owner.gameMode.useItemOn(owner, owner.level(), owner.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    static Block block(String namespace, String path) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(namespace, path)).orElseThrow();
    }
}
