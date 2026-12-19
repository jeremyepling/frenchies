package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierRecoveryFixture;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.test.GameTestPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.stream.IntStream;

public final class StackRecoveryTests {
    public static void death(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        owner.snapTo(h.absoluteVec(new Vec3(10.5, 1, 10.5)), 0, 0);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        var bed = assignBed(h, owner, dog);
        owner.getInventory().clearContent();
        var danger = dog.position();
        var recoveryArea = dog.getBoundingBox().minmax(new AABB(bed.pos())).inflate(3);
        var saved = CompanionNbt.save(dog);
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var keys = List.of("FrenchieBackpack", "LogisticsCargo", "FrenchieParcel");
        var expected = List.of(new ItemStack(Items.BUNDLE), new ItemStack(Items.DIAMOND, 7), new ItemStack(Items.BUNDLE));
        for (int i = 0; i < keys.size(); i++) {
            var stack = expected.get(i);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(keys.get(i)));
            var raw = (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
            raw.putString("id", "absent_provider:missing");
            saved.put(keys.get(i), raw);
        }
        CompanionNbt.load(dog, saved.copy());
        var before = CompanionNbt.save(dog);
        for (var key : keys) h.assertTrue(saved.get(key).equals(before.get(key)), "Missing test stack " + key);
        kill(h, dog);
        h.startSequence().thenWaitUntil(() -> requireBedReturn(h, dog, bed)).thenExecute(() -> {
            var back = requireBedReturn(h, dog, bed);
            var after = CompanionNbt.save(back);
            for (var key : keys) h.assertTrue(saved.get(key).equals(after.get(key)), "Recovery changed the raw stack in " + key);
            assertNoExtraStacks(h, owner, recoveryArea);

            // Simulate restoring the provider after bed recovery through the normal entity load.
            for (int i = 0; i < keys.size(); i++) {
                var raw = (CompoundTag) after.get(keys.get(i));
                raw.put("id", ((CompoundTag) ItemStack.CODEC.encodeStart(ops, expected.get(i)).getOrThrow()).get("id"));
            }
            CompanionNbt.load(back, after);
            assertRetainedStacks(h, back, expected);
            back.standUp();
            back.snapTo(danger, 0, 0);
            kill(h, back);
        }).thenWaitUntil(() -> requireBedReturn(h, dog, bed)).thenExecute(() -> {
            var back = requireBedReturn(h, dog, bed);
            assertRetainedStacks(h, back, expected);
            assertNoExtraStacks(h, owner, recoveryArea);
        }).thenExecute(() -> level.getServer().getPlayerList().remove(owner)).thenSucceed();
    }

    private static void assertRetainedStacks(GameTestHelper h, FrenchieEntity dog, List<ItemStack> expected) {
        h.assertTrue(ItemStack.matches(dog.backpack().wornStack(), expected.get(0)), "Backpack changed its item, count or name");
        h.assertTrue(ItemStack.matches(dog.logistics().cargo(), expected.get(1)), "Cargo changed its item, count or name");
        h.assertTrue(ItemStack.matches(dog.getParcel(), expected.get(2)), "Parcel changed its item, count or name");
    }

    private static void assertNoExtraStacks(GameTestHelper h, ServerPlayer owner, AABB recoveryArea) {
        h.assertTrue(!((CompoundTag) snapshot(owner).get("items")).contains(owner.getUUID().toString())
                        && owner.getInventory().isEmpty() && h.getLevel().getEntitiesOfClass(ItemEntity.class, recoveryArea).isEmpty(),
                "A death recovery put a second copy in a drop, inventory or legacy queue");
    }

    public static void legacyClaim(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        var stranger = GameTestPlayers.connect(h);
        var inventory = owner.getInventory();
        inventory.clearContent();
        stranger.getInventory().clearContent();
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var expected = List.of(named(new ItemStack(Items.BUNDLE), "Old backpack"),
                named(new ItemStack(Items.DIAMOND, 7), "Old cargo"), named(new ItemStack(Items.BUNDLE), "Old parcel"));
        var pending = new ListTag();
        for (var stack : expected) {
            var raw = (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
            raw.putString("id", "absent_provider:missing");
            pending.add(raw);
        }
        var snapshot = snapshot(owner);
        ((CompoundTag) snapshot.get("items")).put(owner.getUUID().toString(), pending);
        reload(owner, snapshot);
        claim(owner);
        h.assertTrue(inventory.isEmpty(), "A missing provider produced an item");
        var retained = (ListTag) ((CompoundTag) snapshot(owner).get("items")).get(owner.getUUID().toString());
        h.assertTrue(pending.equals(retained), "Legacy claim modified unavailable stack data");
        for (int i = 0; i < expected.size(); i++) {
            var encoded = (CompoundTag) ItemStack.CODEC.encodeStart(ops, expected.get(i)).getOrThrow();
            ((CompoundTag) pending.get(i)).put("id", encoded.get("id"));
        }
        reload(owner, snapshot);
        claim(stranger);
        h.assertTrue(stranger.getInventory().isEmpty(), "Another player claimed the dog's items");
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) inventory.setItem(i, new ItemStack(Items.STONE, 64));
        claim(owner);
        h.assertTrue(inventory.countItem(Items.STONE) == Inventory.INVENTORY_SIZE * 64, "Full inventory overwritten");
        inventory.setItem(0, ItemStack.EMPTY);
        claim(owner);
        h.assertTrue(!inventory.getItem(0).isEmpty() && StackRecovery.get(level.getServer()).isDirty(),
                "One free slot should recover one stack and persist its removal");
        reload(owner, snapshot(owner));
        for (int i = 1; i < 5; i++) inventory.setItem(i, ItemStack.EMPTY);
        claim(owner);
        h.assertTrue(StackRecovery.get(level.getServer()).isDirty(), "Final recovery did not persist the empty queue");
        reload(owner, snapshot(owner));
        claim(owner);
        h.assertTrue(inventory.countItem(Items.BUNDLE) == 2 && inventory.countItem(Items.DIAMOND) == 7
                        && level.getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(2)).isEmpty()
                        && !((CompoundTag) snapshot(owner).get("items")).contains(owner.getUUID().toString()),
                "Retry or reload lost or duplicated a stack");
        for (var stack : expected) {
            h.assertTrue(IntStream.range(0, 3).anyMatch(i -> ItemStack.matches(inventory.getItem(i), stack)),
                    "A recovered stack lost its count or name");
        }
        level.getServer().getPlayerList().remove(owner);
        level.getServer().getPlayerList().remove(stranger);
        h.succeed();
    }

    public static void courierDeath(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        owner.snapTo(h.absoluteVec(new Vec3(10.5, 1, 10.5)), 0, 0);
        var bed = assignBed(h, owner, dog);
        var deathArea = dog.getBoundingBox().inflate(3);
        var parcel = named(new ItemStack(Items.BUNDLE), "Courier recovery");
        owner.getInventory().clearContent();
        owner.setItemInHand(InteractionHand.MAIN_HAND, parcel.copy());
        h.assertTrue(CourierRecoveryFixture.start(dog, owner) && dog.isDelivering(), "Courier did not start a tracked trip");
        h.assertTrue(owner.getMainHandItem().isEmpty() && ItemStack.matches(dog.getParcel(), parcel), "Parcel transfer did not complete");
        dog.die(dog.damageSources().generic());
        h.startSequence().thenWaitUntil(() -> requireBedReturn(h, dog, bed)).thenExecute(() -> {
            var back = requireBedReturn(h, dog, bed);
            h.assertTrue(!back.isDelivering() && !back.isGoingHome() && ItemStack.matches(back.getParcel(), parcel)
                            && owner.getInventory().isEmpty() && level.getEntitiesOfClass(ItemEntity.class, deathArea).isEmpty(),
                    "The interrupted courier did not retain its one parcel without a delivery or drop");
            back.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            h.assertTrue(CourierTrips.recall(owner) == 0, "An orphaned courier locator or trip survived bed recovery");
        }).thenExecute(() -> level.getServer().getPlayerList().remove(owner)).thenSucceed();
    }

    public static void badBed(GameTestHelper h, boolean blocked) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        owner.snapTo(h.absoluteVec(new Vec3(8.5, 1, 8.5)), 0, 0);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 7);
        dog.tame(owner);
        var bed = assignBed(h, owner, dog);
        var restore = new HashMap<BlockPos, BlockState>();
        if (blocked) {
            for (var pos : BlockPos.betweenClosed(bed.pos().offset(-2, -2, -2), bed.pos().offset(2, 2, 2))) {
                if (pos.equals(bed.pos())) continue;
                restore.put(pos.immutable(), level.getBlockState(pos));
                level.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            h.assertTrue(level.getBlockState(bed.pos()).is(FrenchieRegistry.DOG_BED.get()), "Obstruction removed the bed");
        } else {
            level.setBlockAndUpdate(bed.pos(), Blocks.AIR.defaultBlockState());
        }
        var id = dog.getUUID();
        kill(h, dog);
        h.startSequence().thenWaitUntil(() -> {
            var back = level.getEntity(id);
            h.assertTrue(back instanceof FrenchieEntity companion && companion.isAlive() && companion.isOwnedBy(owner)
                            && companion.petBed() == null && !companion.isStayingAtPetBed() && companion.distanceToSqr(owner) < 16
                            && level.noCollision(companion, companion.getBoundingBox()),
                    "An unusable bed prevented the original dog from returning safely to its owner or left a stale bed assignment");
        }).thenExecute(() -> {
            restore.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
            level.setBlockAndUpdate(bed.pos(), FrenchieRegistry.DOG_BED.get().defaultBlockState());
            var back = (FrenchieEntity) level.getEntity(id);
            back.snapTo(h.absoluteVec(new Vec3(5.5, 1, 5.5)), 0, 0);
            h.assertTrue(back.assignPetBed(owner, bed.pos()) && bed.equals(back.petBed()),
                    "Repairing the bed did not allow reassignment at the original position");
            kill(h, back);
        }).thenWaitUntil(() -> requireBedReturn(h, dog, bed))
                .thenExecute(() -> level.getServer().getPlayerList().remove(owner)).thenSucceed();
    }

    private static ItemStack named(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static GlobalPos assignBed(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog) {
        var pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(dog.assignPetBed(owner, h.absolutePos(pos)), "Recovery dog could not acquire its fixture bed");
        return GlobalPos.of(h.getLevel().dimension(), h.absolutePos(pos));
    }

    private static FrenchieEntity requireBedReturn(GameTestHelper h, FrenchieEntity dog, GlobalPos bed) {
        var level = h.getLevel();
        var back = level.getEntity(dog.getUUID());
        h.assertTrue(back instanceof FrenchieEntity companion && companion.isAlive() && companion.isStayingAtPetBed()
                        && bed.equals(companion.petBed()) && bed.pos().closerToCenterThan(companion.position(), 3)
                        && level.noCollision(companion, companion.getBoundingBox()),
                "The original dog did not return alive to its safe assigned bed");
        return (FrenchieEntity) back;
    }

    private static void kill(GameTestHelper h, FrenchieEntity dog) {
        //? if >=26.1 {
        dog.kill(h.getLevel());
        //?} else {
        /*dog.kill();
        *///?}
    }

    private static void claim(ServerPlayer player) {
        player.level().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), "frenchie recover");
    }

    private static CompoundTag snapshot(ServerPlayer player) {
        var data = StackRecovery.get(player.level().getServer());
        return (CompoundTag) StackRecovery.TYPE.codec().encodeStart(NbtOps.INSTANCE, data).getOrThrow().copy();
    }

    private static void reload(ServerPlayer player, CompoundTag snapshot) {
        var server = player.level().getServer();
        var restored = StackRecovery.TYPE.codec().parse(NbtOps.INSTANCE, snapshot).getOrThrow();
        //? if >=26.1 {
        server.getDataStorage().set(StackRecovery.TYPE, restored);
        //?} else {
        /*server.overworld().getDataStorage().set(StackRecovery.TYPE.fileName(), restored);
        *///?}
        restored.setDirty(false);
    }
}
