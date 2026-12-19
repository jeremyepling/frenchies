package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierRecoveryFixture;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.test.GameTestPlayers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.stream.IntStream;

public final class StackRecoveryTests {
    public static void death(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        var stranger = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        var inventory = owner.getInventory();
        inventory.clearContent();
        stranger.getInventory().clearContent();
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
        var recovery = StackRecovery.get(level.getServer());
        recovery.setDirty(false);
        //? if >=26.1 {
        dog.kill(level);
        //?} else {
        /*dog.kill();
        *///?}
        var after = CompanionNbt.save(dog);
        h.assertTrue(!dog.isAlive() && recovery.isDirty() && keys.stream().noneMatch(after::contains)
                        && level.getEntitiesOfClass(ItemEntity.class, dog.getBoundingBox().inflate(2)).isEmpty(),
                "Death did not transfer custody exclusively to saved recovery");
        claim(owner);
        h.assertTrue(inventory.isEmpty(), "A missing provider produced an item");

        // Restore only the item IDs in a serialized copy, then install the decoded saved data.
        var snapshot = snapshot(owner);
        var pending = (ListTag) ((CompoundTag) snapshot.get("items")).get(owner.getUUID().toString());
        h.assertTrue(pending != null && pending.size() == 3, "Death did not preserve three owner-only stacks");
        for (var key : keys) {
            int index = pending.indexOf(saved.get(key));
            h.assertTrue(index >= 0, "Recovery changed the raw stack in " + key);
            ((CompoundTag) pending.get(index)).putString("id", key.equals("LogisticsCargo") ? "minecraft:diamond" : "minecraft:bundle");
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
                        && level.getEntitiesOfClass(ItemEntity.class, dog.getBoundingBox().inflate(2)).isEmpty()
                        && !((CompoundTag) snapshot(owner).get("items")).contains(owner.getUUID().toString()),
                "Retry or reload lost or duplicated a stack");
        for (var stack : expected) {
            h.assertTrue(IntStream.range(0, 3).anyMatch(i -> ItemStack.matches(inventory.getItem(i), stack)),
                    "A recovered stack lost its count or name");
        }
        level.getServer().getPlayerList().remove(owner);
        level.getServer().getPlayerList().remove(stranger);
        deadCourier(h, false);
        deadCourier(h, true);
        h.succeed();
    }

    private static void deadCourier(GameTestHelper h, boolean restoreProvider) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        var parcel = new ItemStack(Items.BUNDLE);
        parcel.set(DataComponents.CUSTOM_NAME, Component.literal("Courier recovery"));
        owner.setItemInHand(InteractionHand.MAIN_HAND, parcel);
        h.assertTrue(CourierRecoveryFixture.start(dog, owner) && dog.isDelivering(), "Courier did not start a tracked trip");
        var saved = CompanionNbt.save(dog);
        var raw = (CompoundTag) saved.get("FrenchieParcel");
        h.assertTrue(raw != null, "Started courier has no parcel");
        raw.putString("id", "absent_provider:missing");
        CompanionNbt.load(dog, saved);
        h.assertTrue(dog.delivery().hasUnresolvedParcel(), "Courier parcel did not become unreadable");
        if (restoreProvider) {
            var retained = CompanionNbt.save(dog);
            ((CompoundTag) retained.get("FrenchieParcel")).putString("id", "minecraft:bundle");
            CompanionNbt.load(dog, retained);
            h.assertTrue(!dog.isDelivering() && dog.delivery().hasParcel() && !dog.delivery().hasUnresolvedParcel(),
                    "Restored parcel must remain collectible without restarting the trip");
        }
        //? if >=26.1 {
        dog.kill(level);
        //?} else {
        /*dog.kill();
        *///?}
        var id = dog.getUUID();
        h.assertTrue(!dog.isAlive(), "Courier survived death");
        dog.remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        // Discovery indexes stored trips and stops before selecting. A stale stop must not recreate this dog.
        h.assertTrue(!CompanionRoster.select(owner, id), "Dead courier was indexed again");
        h.assertTrue(CourierTrips.recall(owner) == 0, "Dead courier was recalled");
        h.assertTrue(!CompanionRoster.select(owner, id), "Recall recreated the dead courier");
        level.getServer().getPlayerList().remove(owner);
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
