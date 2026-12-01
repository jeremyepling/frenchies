package net.j40climb.frenchies.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.UUID;

final class CreateLogisticsGameTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final BlockPos PICKUP = new BlockPos(3, 1, 5);
    private static final BlockPos DESTINATION = new BlockPos(8, 1, 5);
    private static final Direction DESTINATION_FACE = Direction.WEST;

    static void chest(GameTestHelper h) {
        var owner = player(h, "WorkshopOwner", 4.5, 3.5);
        var visitor = player(h, "WorkshopGuest", 5.5, 3.5);
        h.setBlock(DESTINATION, Blocks.CHEST);
        h.setBlock(PICKUP, Blocks.AIR);
        var invalid = new BlockPos(5, 1, 6);
        h.setBlock(invalid, Blocks.STONE);
        var first = dog(h, owner, 3, 4);
        var second = dog(h, owner, 4, 5);
        startSetup(visitor, first);
        select(visitor, h.absolutePos(PICKUP.below()), Direction.UP);
        select(visitor, h.absolutePos(DESTINATION), DESTINATION_FACE);
        click(visitor, first);
        h.assertTrue(!first.hasLogisticsAssignment(), "A visitor configured a dog they do not own");
        startSetup(owner, first);
        select(owner, h.absolutePos(PICKUP.below()), Direction.UP);
        select(owner, h.absolutePos(invalid), Direction.UP);
        click(owner, first);
        h.assertTrue(!first.hasLogisticsAssignment(), "A plain stone face was accepted as an inventory");
        h.setBlock(invalid, Blocks.AIR);
        // Use a fresh owner session after the invalid confirmation attempt.
        owner.setShiftKeyDown(false);
        select(owner, h.absolutePos(PICKUP.below()), Direction.UP);
        select(owner, h.absolutePos(DESTINATION), DESTINATION_FACE);
        click(owner, first);
        assertRoute(h, first, DESTINATION);
        assign(h, owner, second, DESTINATION, DESTINATION_FACE);
        var cargo = cargo();
        var drop = drop(h, cargo);
        var departure = new Vec3[]{first.position(), second.position()};
        h.onEachTick(() -> {
            int onGround = drop.isAlive() ? drop.getItem().getCount() : 0;
            int onDogs = first.logistics().cargo().getCount() + second.logistics().cargo().getCount();
            h.assertTrue(onGround + onDogs + stored(h, DESTINATION, DESTINATION_FACE, cargo) == cargo.getCount(),
                    "Two dogs lost or duplicated the named drop");
        });
        h.startSequence().thenWaitUntil(() -> h.assertTrue(!drop.isAlive()
                        && List.of(first, second).stream().anyMatch(dog -> ItemStack.matches(dog.getMouthItem(), cargo)),
                "One Frenchie must visibly carry the original ground stack"))
                .thenWaitUntil(() -> h.assertTrue(stored(h, DESTINATION, DESTINATION_FACE, cargo) == cargo.getCount(),
                        "Neither dog walked the ground drop into the destination chest. First: " + describe(h, first)
                                + "; second: " + describe(h, second) + "; ground=" + ground(h, cargo)
                                + "; chest=" + stored(h, DESTINATION, DESTINATION_FACE, cargo)))
                .thenExecute(() -> h.assertTrue(first.logistics().cargo().isEmpty() && second.logistics().cargo().isEmpty()
                                && (first.position().distanceToSqr(departure[0]) > 4
                                    || second.position().distanceToSqr(departure[1]) > 4),
                        "Delivery did not empty the mouth after physical travel"))
                .thenSucceed();
    }

    static void chuteToDepot(GameTestHelper h) {
        var owner = player(h, "ChuteWorkshop", 5.5, 3.5);
        h.setBlock(PICKUP, Blocks.AIR);
        var chute = PICKUP.above(2);
        var supply = chute.above();
        h.setBlock(chute, createBlock("chute"));
        h.setBlock(supply, Blocks.CHEST);
        h.setBlock(DESTINATION, createBlock("depot"));
        var dog = dog(h, owner, 4, 5);
        assign(h, owner, dog, DESTINATION, Direction.UP);
        var cargo = cargo();
        var chest = (ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(supply));
        chest.setItem(0, cargo.copy());
        h.startSequence().thenWaitUntil(() -> h.assertTrue(chest.getItem(0).isEmpty()
                        && ground(h, cargo) == cargo.getCount() && dog.logistics().cargo().isEmpty(),
                "The Create chute did not release the original supply stack as a physical drop"))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getMouthItem(), cargo)
                                && chest.getItem(0).isEmpty() && ground(h, cargo) == 0,
                        "The dog did not pick up the chute's exact physical drop"))
                .thenWaitUntil(() -> h.assertTrue(stored(h, DESTINATION, Direction.UP, cargo) == cargo.getCount(),
                        "The Create depot did not accept the dog's exact cargo through its top face"))
                .thenExecute(() -> h.assertTrue(dog.logistics().cargo().isEmpty() && ground(h, cargo) == 0
                                && chest.getItem(0).isEmpty() && owner.getInventory().countItem(cargo.getItem()) == 0,
                        "Delivery left an extra copy in the supply, dog, ground, or player inventory"))
                .thenSucceed();
    }

    static void recovery(GameTestHelper h) {
        var owner = player(h, "RecoveryWorkshop", 5.5, 3.5);
        h.setBlock(PICKUP, Blocks.AIR);
        h.setBlock(DESTINATION, Blocks.CHEST);
        var target = (ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(DESTINATION));
        for (int i = 0; i < target.getContainerSize(); i++) target.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        var dog = new FrenchieEntity[]{dog(h, owner, 3, 4)};
        var id = dog[0].getUUID();
        assign(h, owner, dog[0], DESTINATION, DESTINATION_FACE);
        var cargo = cargo();
        drop(h, cargo);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog[0].logistics().cargo(), cargo)
                        && dog[0].distanceToSqr(Vec3.atCenterOf(h.absolutePos(DESTINATION))) < 6.25,
                "The dog never brought the original stack to the full chest"))
                .thenExecuteFor(45, () -> retained(h, dog[0], cargo))
                .thenExecute(() -> {
                    h.assertTrue(stored(h, DESTINATION, DESTINATION_FACE, cargo) == 0, "A full chest accepted cargo");
                    target.clearContent();
                    h.setBlock(DESTINATION, Blocks.AIR);
                }).thenExecuteFor(45, () -> retained(h, dog[0], cargo))
                .thenExecute(() -> {
                    owner.snapTo(dog[0].position().add(0, 0, -1.5), 0, 0);
                    startSetup(owner, dog[0]);
                    h.assertTrue(dog[0].logistics().paused(), "Crouch-wrench did not pause the assigned dog");
                    dog[0] = CompanionTravelTests.reload(h, dog[0]);
                    retained(h, dog[0], cargo);
                    h.assertTrue(dog[0].getUUID().equals(id) && dog[0].logistics().paused()
                                    && dog[0].logistics().destination().pos().equals(h.absolutePos(DESTINATION)),
                            "Reload lost the original dog, paused state, or route");
                    startSetup(owner, dog[0]);
                    h.assertTrue(dog[0].isLogisticsWorking(), "Crouch-wrench did not resume the saved route");
                    var cart = h.spawn(EntityType.MINECART, 7, 1, 5);
                    h.assertTrue(dog[0].startRiding(cart), "Fixture could not board the nearby minecart");
                }).thenWaitUntil(() -> h.assertTrue(dog[0].isPassenger() && dog[0].logistics().paused(),
                        "Boarding did not pause the working dog"))
                .thenExecute(() -> {
                    dog[0].stopRiding();
                    retained(h, dog[0], cargo);
                    startSetup(owner, dog[0]);
                    h.assertTrue(dog[0].isLogisticsWorking(), "Dismounted dog could not resume");
                    CompanionWhistleTests.command(owner, "frenchie select " + id);
                    CompanionWhistleTests.equip(owner);
                    CompanionWhistleTests.whistle(owner, false);
                }).thenWaitUntil(() -> {
                    var current = h.getLevel().getEntity(id);
                    h.assertTrue(current instanceof FrenchieEntity named && named.logistics().paused(),
                            "The whistle did not recall and pause the logistics assignment");
                    dog[0] = (FrenchieEntity) current;
                }).thenExecute(() -> {
                    retained(h, dog[0], cargo);
                    owner.snapTo(dog[0].position().add(0, 0, -1.5), 0, 0);
                    for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                        owner.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
                    }
                    CompanionWhistleTests.command(owner, "frenchie logistics clear " + id);
                    retained(h, dog[0], cargo);
                    h.assertTrue(dog[0].hasLogisticsAssignment(), "Clearing into a full inventory lost the assignment");
                    owner.getInventory().setItem(12, ItemStack.EMPTY);
                    CompanionWhistleTests.command(owner, "frenchie logistics clear " + id);
                    CompanionWhistleTests.command(owner, "frenchie logistics clear " + id);
                    h.assertTrue(!dog[0].hasLogisticsAssignment() && dog[0].getMouthItem().isEmpty()
                                    && ItemStack.matches(owner.getInventory().getItem(12), cargo)
                                    && owner.getInventory().countItem(cargo.getItem()) == cargo.getCount()
                                    && ground(h, cargo) == 0,
                            "Clearing did not return the original stack exactly once");
                }).thenSucceed();
    }

    private static void assign(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog, BlockPos destination, Direction face) {
        startSetup(owner, dog);
        owner.setShiftKeyDown(false);
        select(owner, h.absolutePos(PICKUP.below()), Direction.UP);
        select(owner, h.absolutePos(destination), face);
        click(owner, dog);
        assertRoute(h, dog, destination);
    }

    private static void assertRoute(GameTestHelper h, FrenchieEntity dog, BlockPos destination) {
        h.assertTrue(dog.isLogisticsWorking() && dog.logistics().pickup().pos().equals(h.absolutePos(PICKUP.below()))
                        && dog.logistics().destination().pos().equals(h.absolutePos(destination)),
                "The owner did not establish the expected pickup and insertion-face route");
    }

    private static void retained(GameTestHelper h, FrenchieEntity dog, ItemStack stack) {
        h.assertTrue(ItemStack.matches(dog.logistics().cargo(), stack) && ItemStack.matches(dog.getMouthItem(), stack)
                        && ground(h, stack) == 0,
                "The dog failed to retain the exact stack while delivery was blocked or paused");
    }

    private static String describe(GameTestHelper h, FrenchieEntity dog) {
        return h.relativeVec(dog.position()) + ", paused=" + dog.logistics().paused()
                + ", holding=" + dog.logistics().cargo().getCount()
                + ", pickup=" + h.relativePos(dog.logistics().pickup().pos())
                + ", destination=" + h.relativePos(dog.logistics().destination().pos())
                + ", path=" + dog.getNavigation().getTargetPos() + ", pathDone=" + dog.getNavigation().isDone();
    }

    private static void startSetup(ServerPlayer player, FrenchieEntity dog) {
        player.setItemInHand(HAND, new ItemStack(BuiltInRegistries.ITEM.getOptional(createId("wrench")).orElseThrow()));
        player.setShiftKeyDown(true);
        click(player, dog);
    }

    private static void click(ServerPlayer player, FrenchieEntity dog) {
        GameTestPlayers.interact(player, dog, HAND);
    }

    private static void select(ServerPlayer player, BlockPos pos, Direction face) {
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false));
    }

    private static FrenchieEntity dog(GameTestHelper h, ServerPlayer owner, int x, int z) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), x, 1, z);
        dog.tame(owner);
        return dog;
    }

    private static ServerPlayer player(GameTestHelper h, String name, double x, double z) {
        var level = h.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {};
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(h.absoluteVec(new Vec3(x, 1, z)), 0, 0);
        h.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { CompanionTravelTests.disconnect(player); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { CompanionTravelTests.disconnect(player); }
        });
        return player;
    }

    private static ItemStack cargo() {
        var stack = new ItemStack(Items.COPPER_INGOT, 11);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Workshop batch"));
        return stack;
    }

    private static ItemEntity drop(GameTestHelper h, ItemStack cargo) {
        var pos = h.absoluteVec(new Vec3(3.5, 1.1, 5.5));
        var entity = new ItemEntity(h.getLevel(), pos.x, pos.y, pos.z, cargo.copy(), 0, 0, 0);
        entity.setNoPickUpDelay();
        h.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static int ground(GameTestHelper h, ItemStack stack) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(PICKUP)).inflate(12),
                e -> ItemStack.isSameItemSameComponents(e.getItem(), stack)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static int stored(GameTestHelper h, BlockPos pos, Direction face, ItemStack stack) {
        var inventory = h.getLevel().getCapability(Capabilities.Item.BLOCK, h.absolutePos(pos), face);
        if (inventory == null) return 0;
        int count = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getResource(slot).matches(stack)) count += inventory.getAmountAsInt(slot);
        }
        return count;
    }

    private static Block createBlock(String name) {
        return BuiltInRegistries.BLOCK.getOptional(createId(name)).orElseThrow();
    }

    private static Identifier createId(String name) {
        return Identifier.fromNamespaceAndPath("create", name);
    }
}
