package net.j40climb.frenchies.test;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsInteraction;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.compat.create.ExerciseWheel;
import net.j40climb.frenchies.mixin.LooseItemAccess;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class CreateLogisticsGameTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final BlockPos PICKUP = new BlockPos(3, 1, 5);
    private static final BlockPos DESTINATION = new BlockPos(8, 1, 5);
    private static final Direction DESTINATION_FACE = Direction.WEST;

    static void chest(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 3.5);
        var visitor = CompanionTravelTests.player(h, 5.5, 3.5);
        h.setBlock(DESTINATION, Blocks.CHEST);
        h.setBlock(PICKUP, Blocks.AIR);
        var invalid = new BlockPos(5, 1, 6);
        h.setBlock(invalid, Blocks.STONE);
        var first = dog(h, owner, 3, 4);
        var second = dog(h, owner, 4, 5);
        startSetup(visitor, first);
        visitor.setShiftKeyDown(false);
        select(visitor, h.absolutePos(PICKUP.below()), Direction.UP);
        select(visitor, h.absolutePos(DESTINATION), DESTINATION_FACE);
        click(visitor, first);
        h.assertTrue(!first.hasLogisticsAssignment(), "A visitor configured a dog they do not own");
        startSetup(owner, first);
        owner.setShiftKeyDown(false);
        select(owner, h.absolutePos(PICKUP.below()), Direction.UP);
        select(owner, h.absolutePos(DESTINATION), DESTINATION_FACE);
        select(owner, h.absolutePos(invalid), Direction.UP);
        click(owner, first);
        h.assertTrue(!first.hasLogisticsAssignment(), "Replacing a valid receiver with stone still allowed confirmation");
        h.setBlock(invalid, Blocks.AIR);
        // Keep the original pickup and re-select a receiver in the same wrench session.
        select(owner, h.absolutePos(DESTINATION), DESTINATION_FACE);
        click(owner, first);
        assertRoute(h, first, DESTINATION);
        assign(h, owner, second, DESTINATION, DESTINATION_FACE);
        var cargo = cargo();
        var drop = drop(h, cargo);
        var departure = new Vec3[]{first.position(), second.position()};
        h.onEachTick(() -> {
            int onGround = ground(h, cargo);
            h.assertTrue(owner.getInventory().countItem(cargo.getItem()) == 0
                            && visitor.getInventory().countItem(cargo.getItem()) == 0, "A player took the drop");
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

    static void unreachablePile(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        h.setBlock(DESTINATION, Blocks.CHEST);
        var dog = dog(h, owner, 5, 5);
        assign(h, owner, dog, DESTINATION, DESTINATION_FACE);
        for (var pos : BlockPos.betweenClosed(PICKUP.offset(-1, 0, -1), PICKUP.offset(1, 2, 1))) {
            if (!pos.equals(PICKUP)) h.setBlock(pos, Blocks.STONE);
        }
        var blocked = cargo();
        blocked.set(DataComponents.CUSTOM_NAME, Component.literal("Sealed copper"));
        var sealed = drop(h, blocked);
        var open = cargo();
        var reachable = spawnDrop(h.getLevel(), h.absoluteVec(new Vec3(6.5, 1.1, 7.5)), open);
        h.assertTrue(dog.distanceToSqr(sealed) < dog.distanceToSqr(reachable) && !dog.hasLineOfSight(sealed),
                "The closer pile must be sealed off");
        h.onEachTick(() -> h.assertTrue(sealed.isAlive() && ItemStack.matches(sealed.getItem(), blocked)
                        && stored(h, DESTINATION, DESTINATION_FACE, blocked) == 0,
                "The dog collected through a wall or changed the sealed stack"));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getMouthItem(), open)
                                && !reachable.isAlive(),
                        "The unreachable pile prevented pickup of the available stack: " + describe(h, dog)))
                .thenWaitUntil(() -> h.assertTrue(stored(h, DESTINATION, DESTINATION_FACE, open) == open.getCount()
                                && dog.logistics().cargo().isEmpty() && ground(h, open) == 0
                                && owner.getInventory().countItem(open.getItem()) == 0,
                        "The reachable stack did not arrive intact and exactly once")).thenSucceed();
    }

    static void boundaryResume(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 3.5);
        var dog = dog(h, owner, 4, 5);
        var destination = PICKUP.east(24);
        // The far endpoint lies beyond the yard template. Keep its floor and the dog ticking.
        var endpoint = new ChunkPos(h.absolutePos(destination.east()));
        holdChunks(h, List.of(endpoint));
        for (var floor : BlockPos.betweenClosed(destination.offset(-2, -1, -2), destination.offset(2, -1, 2))) {
            h.setBlock(floor, Blocks.STONE);
        }
        h.setBlock(PICKUP, Blocks.STONE);
        h.setBlock(destination, Blocks.CHEST);
        startSetup(owner, dog);
        owner.setShiftKeyDown(false);
        select(owner, h.absolutePos(PICKUP), Direction.UP);
        var start = owner.position();
        owner.moveTo(Vec3.atBottomCenterOf(h.absolutePos(destination.north(2))), 0, 0);
        select(owner, h.absolutePos(destination), Direction.UP);
        owner.moveTo(start, 0, 0);
        click(owner, dog);
        h.assertTrue(dog.isLogisticsWorking() && dog.logistics().pickup().pos().equals(h.absolutePos(PICKUP))
                        && dog.logistics().destination().pos().equals(h.absolutePos(destination)),
                "The wrench rejected a route exactly 24 blocks long");
        var cargo = cargo();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(CourierTrips.entitiesReady(h.getLevel(), endpoint),
                        "The far endpoint never started ticking"))
                .thenExecute(() -> spawnDrop(h.getLevel(), dog.position(), cargo))
                .thenWaitUntil(() -> h.assertTrue(ground(h, cargo) == 0 && ItemStack.matches(dog.getMouthItem(), cargo),
                        "The long route did not acquire the original named cargo"))
                .thenExecute(() -> {
                    // Suspend at the far side of the destination, a legal working position beyond the pickup radius.
                    dog.moveTo(Vec3.atBottomCenterOf(h.absolutePos(destination.east())), 0, 0);
                    owner.moveTo(dog.position().add(0, 0, -1.5), 0, 0);
                    startSetup(owner, dog);
                    h.assertTrue(dog.logistics().paused(), "The wrench did not pause at the far endpoint");
                    startSetup(owner, dog);
                    h.assertTrue(dog.isLogisticsWorking() && ItemStack.matches(dog.logistics().cargo(), cargo),
                            "The paused 24-block route could not resume beside its own destination");
                })
                .thenWaitUntil(() -> h.assertTrue(stored(h, destination, Direction.UP, cargo) == cargo.getCount()
                                && dog.logistics().cargo().isEmpty() && owner.getInventory().countItem(cargo.getItem()) == 0,
                        "Resuming did not deliver the original cargo exactly once: " + describe(h, dog)))
                .thenExecute(dog::discard).thenSucceed();
    }

    static void chuteToDepot(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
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
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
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
                    owner.moveTo(dog[0].position().add(0, 0, -1.5), 0, 0);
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
                    owner.moveTo(dog[0].position().add(0, 0, -1.5), 0, 0);
                    owner.setShiftKeyDown(false);
                    owner.setItemInHand(HAND, new ItemStack(Items.LEAD));
                    click(owner, dog[0]);
                    h.assertTrue(dog[0].getLeashHolder() == owner, "Normal use did not attach the owner's lead");
                }).thenWaitUntil(() -> h.assertTrue(dog[0].logistics().paused(),
                        "Attaching a lead did not pause the active route"))
                .thenExecuteFor(20, () -> retained(h, dog[0], cargo))
                .thenExecute(() -> {
                    dog[0].dropLeash(true, true);
                    startSetup(owner, dog[0]);
                    h.assertTrue(dog[0].isLogisticsWorking(), "The dog did not resume after the lead was removed");
                    owner.setLastDeathLocation(Optional.empty());
                    owner.setShiftKeyDown(false);
                    owner.setItemInHand(HAND, ItemStack.EMPTY);
                    owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.RECOVERY_COMPASS));
                    h.assertTrue(GameTestPlayers.interact(owner, dog[0], HAND) == InteractionResult.PASS
                                    && dog[0].isLogisticsWorking() && !dog[0].isOrderedToSit(),
                            "Empty main hand stopped work before the offhand compass could act");
                    GameTestPlayers.interact(owner, dog[0], InteractionHand.OFF_HAND);
                    h.assertTrue(!dog[0].isDeathTracking() && dog[0].isLogisticsWorking()
                                    && owner.getOffhandItem().is(Items.RECOVERY_COMPASS),
                            "A compass with no death location interrupted the active logistics route");
                    assertRoute(h, dog[0], DESTINATION);
                    retained(h, dog[0], cargo);

                    var invalidMap = new ItemStack(Items.FILLED_MAP);
                    owner.setItemInHand(InteractionHand.OFF_HAND, invalidMap.copy());
                    GameTestPlayers.interact(owner, dog[0], InteractionHand.OFF_HAND);
                    h.assertTrue(ItemStack.matches(owner.getOffhandItem(), invalidMap) && dog[0].isLogisticsWorking(),
                            "An invalid filled map interrupted logistics or changed the held map");
                    assertRoute(h, dog[0], DESTINATION);
                    retained(h, dog[0], cargo);

                    owner.setLastDeathLocation(Optional.of(GlobalPos.of(h.getLevel().dimension(), h.absolutePos(PICKUP).south(32))));
                    owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.RECOVERY_COMPASS));
                    GameTestPlayers.interact(owner, dog[0], InteractionHand.OFF_HAND);
                    h.assertTrue(dog[0].isDeathTracking() && dog[0].logistics().paused()
                                    && owner.getOffhandItem().is(Items.RECOVERY_COMPASS),
                            "Offhand compass did not start death tracking and pause logistics");
                    retained(h, dog[0], cargo);
                    owner.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    click(owner, dog[0]);
                    h.assertTrue(!dog[0].isDeathTracking(), "Empty hand did not stop the tracking order");
                    h.assertTrue(dog[0].canOwnerInteract(owner) && owner.getMainHandItem().isEmpty()
                                    && OwnerMenu.respond(owner, id, OwnerMenu.Action.CANCEL_JOB) == 0
                                    && dog[0].hasLogisticsAssignment() && dog[0].logistics().paused(),
                            "A stale Cancel Job action cleared the paused route after tracking ended");
                    retained(h, dog[0], cargo);
                    var toy = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()),
                            "Workshop squeaker");
                    dog[0].setItemSlot(EquipmentSlot.OFFHAND, toy.copy());
                    h.assertTrue(ItemStack.matches(dog[0].getMouthItem(), toy)
                                    && ItemStack.matches(dog[0].logistics().cargo(), cargo),
                            "The fetched toy did not appear over the paused route cargo");
                    click(owner, dog[0]);
                    h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy)
                                    && dog[0].getOffhandItem().isEmpty() && ground(h, toy) == 0,
                            "An empty-hand click did not return the exact fetched toy once");
                    h.assertTrue(dog[0].hasLogisticsAssignment() && dog[0].logistics().paused(),
                            "Returning the fetched toy changed the paused route");
                    retained(h, dog[0], cargo);
                    owner.setItemInHand(HAND, ItemStack.EMPTY);
                    startSetup(owner, dog[0]);
                    h.assertTrue(dog[0].isLogisticsWorking(), "The route could not resume after stopping death tracking");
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
                    owner.moveTo(dog[0].position().add(0, 0, -1.5), 0, 0);
                    for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                        owner.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
                    }
                    var clear = LogisticsInteraction.clearCommand(dog[0]);
                    CompanionWhistleTests.command(owner, clear);
                    retained(h, dog[0], cargo);
                    h.assertTrue(dog[0].hasLogisticsAssignment(), "Clearing into a full inventory lost the assignment");
                    owner.setItemInHand(HAND, ItemStack.EMPTY);
                    CompanionWhistleTests.command(owner, menuClearCommand(dog[0]));
                    CompanionWhistleTests.command(owner, clear);
                    h.assertTrue(!dog[0].hasLogisticsAssignment() && dog[0].getMouthItem().isEmpty()
                                    && ItemStack.matches(owner.getMainHandItem(), cargo)
                                    && owner.getInventory().countItem(cargo.getItem()) == cargo.getCount()
                                    && ground(h, cargo) == 0,
                            "Clearing did not return the original stack exactly once");
                }).thenSucceed();
    }

    static void staleClearCommand(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var visitor = CompanionTravelTests.player(h, 5.5, 2.5);
        h.setBlock(PICKUP, Blocks.AIR);
        h.setBlock(DESTINATION, Blocks.CHEST);
        var target = (ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(DESTINATION));
        for (int i = 0; i < target.getContainerSize(); i++) {
            target.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        var dog = dog(h, owner, 3, 4);
        assign(h, owner, dog, DESTINATION, DESTINATION_FACE);
        var stale = LogisticsInteraction.clearCommand(dog);
        var staleMenu = menuClearCommand(dog);
        CompanionWhistleTests.command(owner, stale);
        h.assertTrue(!dog.hasLogisticsAssignment(), "The owner's current link did not clear the first route");

        // Rebuild the same route on the same dog so position and identity cannot make an old link safe.
        assign(h, owner, dog, DESTINATION, DESTINATION_FACE);
        var cargo = CompanionWhistleTests.named(new ItemStack(Items.COPPER_INGOT, 5), "Replacement route cargo");
        drop(h, cargo);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.logistics().cargo(), cargo),
                        "The dog has not picked up the replacement route's named cargo"))
                .thenExecute(() -> {
                    owner.moveTo(dog.position().add(0, 0, -1.5), 0, 0);
                    visitor.moveTo(dog.position().add(0, 0, 1.5), 0, 0);
                    owner.setItemInHand(HAND, ItemStack.EMPTY);
                    var current = LogisticsInteraction.clearCommand(dog);
                    var currentMenu = menuClearCommand(dog);
                    CompanionWhistleTests.command(owner, stale);
                    assertClearRefused(h, dog, owner, visitor, cargo);
                    CompanionWhistleTests.command(owner, staleMenu);
                    assertClearRefused(h, dog, owner, visitor, cargo);
                    CompanionWhistleTests.command(visitor, current);
                    assertClearRefused(h, dog, owner, visitor, cargo);

                    owner.setGameMode(GameType.SPECTATOR);
                    try {
                        CompanionWhistleTests.command(owner, current);
                        assertClearRefused(h, dog, owner, visitor, cargo);
                        CompanionWhistleTests.command(owner, currentMenu);
                        assertClearRefused(h, dog, owner, visitor, cargo);
                    } finally {
                        owner.setGameMode(GameType.SURVIVAL);
                    }
                    CompanionWhistleTests.command(owner, current);
                    CompanionWhistleTests.command(owner, current);
                    h.assertTrue(!dog.hasLogisticsAssignment() && dog.getMouthItem().isEmpty()
                                    && ItemStack.matches(owner.getMainHandItem(), cargo)
                                    && owner.getInventory().countItem(cargo.getItem()) == cargo.getCount()
                                    && visitor.getInventory().countItem(cargo.getItem()) == 0
                                    && stored(h, DESTINATION, DESTINATION_FACE, cargo) == 0 && ground(h, cargo) == 0,
                            "A valid link must return the exact replacement cargo to its owner once");
                    CompanionTravelTests.disconnect(owner, visitor);
                }).thenSucceed();
    }

    private static String menuClearCommand(FrenchieEntity dog) {
        return "frenchie owner " + dog.getUUID() + " clear_route " + dog.logistics().clearToken();
    }

    private static void assertClearRefused(GameTestHelper h, FrenchieEntity dog,
                                           ServerPlayer owner, ServerPlayer visitor, ItemStack cargo) {
        assertRoute(h, dog, DESTINATION);
        retained(h, dog, cargo);
        h.assertTrue(owner.getInventory().countItem(cargo.getItem()) == 0
                        && visitor.getInventory().countItem(cargo.getItem()) == 0
                        && stored(h, DESTINATION, DESTINATION_FACE, cargo) == 0,
                "A stale or foreign link moved the replacement route's cargo");
    }

    static void dimensionReset(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = dog(h, owner, 3, 4);
        h.setBlock(PICKUP, Blocks.AIR);
        h.setBlock(DESTINATION, Blocks.CHEST);
        try {
            startSetup(owner, dog);
            owner.setShiftKeyDown(false);
            select(owner, h.absolutePos(PICKUP.below()), Direction.UP);
            select(owner, h.absolutePos(DESTINATION), DESTINATION_FACE);
            var home = h.getLevel().dimension();
            var away = home.equals(Level.NETHER) ? Level.OVERWORLD : Level.NETHER;
            // Dispatch both travel notifications with no wrench action between them. This keeps
            // the setup dimension identical at confirmation, so a lazy dimension check cannot clear it.
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(owner, home, away));
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(owner, away, home));
            click(owner, dog);
            h.assertTrue(!dog.hasLogisticsAssignment() && dog.logistics().cargo().isEmpty(),
                    "An out-and-back dimension trip left the pending wrench confirmation active");

            assign(h, owner, dog, DESTINATION, DESTINATION_FACE);
            h.succeed();
        } finally {
            CompanionTravelTests.disconnect(owner);
        }
    }

    static void reservedAndObstructed(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 3.5);
        h.setBlock(DESTINATION, Blocks.CHEST);
        var dog = dog(h, owner, 3, 4);
        assign(h, owner, dog, DESTINATION, DESTINATION_FACE);
        var visitorStack = cargo();
        visitorStack.set(DataComponents.CUSTOM_NAME, Component.literal("Visitor's copper"));
        var visitorDrop = drop(h, visitorStack);
        var visitor = UUID.randomUUID();
        visitorDrop.setTarget(visitor);
        var marked = cargo();
        var neutral = cargo();
        neutral.set(DataComponents.CUSTOM_NAME, Component.literal("Unreserved copper"));
        // Keep the dog centered in the pen and in insertion range. A diagonal
        // offset can embed its head in the wall and trigger emergency rescue.
        var wall = DESTINATION.west();
        var stand = wall.west();
        var barriers = List.of(stand.north(), stand.south(), stand.west(), stand.above());
        h.startSequence().thenExecuteFor(35, () -> {
            assertReserved(h, visitorDrop, visitor, visitorStack);
            h.assertTrue(dog.logistics().cargo().isEmpty(), "The dog picked up an item reserved for another UUID");
        }).thenExecute(() -> drop(h, marked).setTarget(owner.getUUID()))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getMouthItem(), marked),
                        "The dog ignored an item reserved for its own owner"))
                .thenExecute(() -> {
                    h.setBlock(wall, Blocks.STONE);
                    dog.moveTo(Vec3.atBottomCenterOf(h.absolutePos(stand)), 0, 0);
                    dog.setDeltaMovement(Vec3.ZERO);
                    barriers.forEach(pos -> h.setBlock(pos, Blocks.STONE));
                }).thenExecuteFor(20, () -> {
                    var chest = Vec3.atCenterOf(h.absolutePos(DESTINATION));
                    var hit = h.getLevel().clip(new ClipContext(dog.getEyePosition(), chest,
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dog));
                    h.assertTrue(!dog.isInWall() && chest.distanceToSqr(dog.position()) < 2.25 * 2.25
                                    && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(h.absolutePos(wall))
                                    && stored(h, DESTINATION, DESTINATION_FACE, marked) == 0,
                            "The blocked dog left insertion range or delivered through the wall");
                    retained(h, dog, marked);
                    assertReserved(h, visitorDrop, visitor, visitorStack);
                }).thenExecute(() -> barriers.forEach(pos -> h.setBlock(pos, Blocks.AIR)))
                .thenWaitUntil(() -> h.assertTrue(stored(h, DESTINATION, DESTINATION_FACE, marked) == marked.getCount(),
                        "The dog never walked around the wall to deliver the original marked stack " + describe(h, dog)))
                .thenExecute(() -> {
                    assertReserved(h, visitorDrop, visitor, visitorStack);
                    drop(h, neutral);
                }).thenWaitUntil(() -> h.assertTrue(stored(h, DESTINATION, DESTINATION_FACE, neutral) == neutral.getCount(),
                        "The dog ignored the unreserved control stack"))
                .thenExecute(() -> {
                    assertReserved(h, visitorDrop, visitor, visitorStack);
                    h.assertTrue(dog.getMouthItem().isEmpty() && ground(h, marked) == 0 && ground(h, neutral) == 0
                                    && stored(h, DESTINATION, DESTINATION_FACE, visitorStack) == 0,
                            "Delivery lost, duplicated, or stole a named stack");
                }).thenSucceed();
    }

    private static void assertReserved(GameTestHelper h, ItemEntity drop, UUID target, ItemStack stack) {
        h.assertTrue(drop.isAlive() && target.equals(((LooseItemAccess) (Object) drop).frenchies$pickupTarget()) && ItemStack.matches(drop.getItem(), stack),
                "A drop reserved for another player changed its owner, components, or count");
    }

    static void belt(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var level = h.getLevel();
        var first = new BlockPos(6, 1, 6);
        var end = new BlockPos(9, 1, 6);
        var input = first.east();
        var shaft = createBlock("shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        h.setBlock(first, shaft);
        h.setBlock(end, shaft);
        BeltConnectorItem.createBelts(level, h.absolutePos(first), h.absolutePos(end));
        h.setBlock(first.north(), createBlock("creative_motor").defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        var dog = dog(h, owner, 3, 4);
        var cargo = cargo();
        h.startSequence().thenWaitUntil(() -> {
            var segment = level.getBlockEntity(h.absolutePos(input));
            h.assertTrue(segment instanceof BeltBlockEntity belt && belt.getControllerBE() != null
                            && belt.getControllerBE().getInventory() != null && belt.getSpeed() != 0
                            && level.getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(input), Direction.UP) != null,
                    "Create did not initialize a powered horizontal belt with top-face insertion");
        }).thenExecute(() -> {
            assign(h, owner, dog, input, Direction.UP);
            drop(h, cargo);
        }).thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getMouthItem(), cargo),
                "The dog did not take the original ground stack to the belt"))
                .thenWaitUntil(() -> {
                    var segment = (BeltBlockEntity) level.getBlockEntity(h.absolutePos(input));
                    var contents = segment.getControllerBE().getInventory().getTransportedItems();
                    h.assertTrue(contents.stream().anyMatch(onBelt -> ItemStack.matches(onBelt.stack, cargo)),
                            "The Create belt never carried the original named stack");
                    h.assertTrue(contents.size() == 1 && dog.logistics().cargo().isEmpty() && ground(h, cargo) == 0,
                            "Belt insertion retained an extra ground, belt, or dog copy");
                }).thenSucceed();
    }

    private static TicketType<Long> holdChunks(GameTestHelper h, List<ChunkPos> positions) {
        var chunks = h.getLevel().getChunkSource();
        var ticket = TicketType.<Long>create("frenchie_logistics", Long::compare);
        for (var chunk : positions) {
            chunks.addRegionTicket(ticket, chunk, 2, chunk.toLong());
        }
        h.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { release(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { release(); }

            private void release() {
                for (var chunk : positions) {
                    chunks.removeRegionTicket(ticket, chunk, 2, chunk.toLong());
                }
            }
        });
        return ticket;
    }

    static void unloadedDestination(GameTestHelper h) {
        var level = h.getLevel();
        var owner = CompanionTravelTests.player(h, 4.5, 3.5);
        var holdingChunk = new ChunkPos(h.absolutePos(PICKUP).east(768));
        var holding = holdingChunk.getMiddleBlockPosition(h.absolutePos(PICKUP).getY() + 15);
        // From the center of the holding chunk, the pickup is at the far edge of the next chunk and
        // the chest is three chunks away. A ticket at the holding point keeps the dog ticking only.
        var pickup = holding.east(23);
        var destination = pickup.east(23);
        var pickupChunk = new ChunkPos(pickup);
        var destinationChunk = new ChunkPos(destination);
        var chunks = level.getChunkSource();
        for (int x = holdingChunk.x - 2; x <= destinationChunk.x + 2; x++) {
            for (int z = holdingChunk.z - 2; z <= holdingChunk.z + 2; z++) level.getChunk(x, z);
        }
        var ticket = holdChunks(h, List.of(holdingChunk, pickupChunk, destinationChunk));
        for (var floor : BlockPos.betweenClosed(holding.offset(-2, -1, -2), destination.offset(2, -1, 2))) {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(destination, Blocks.CHEST.defaultBlockState());
        var cargo = cargo();
        var dog = FrenchieRegistry.FRENCHIE.get().spawn(level, pickup.north(), MobSpawnType.COMMAND);
        h.assertTrue(dog != null, "Could not spawn the dog for the isolated chunk fixture");
        dog.tame(owner);
        dog.sitDown();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(CourierTrips.entitiesReady(level, pickupChunk)
                        && CourierTrips.entitiesReady(level, holdingChunk) && level.hasChunkAt(destination)
                        && level.getEntity(dog.getUUID()) == dog,
                "Both sides of the unloading fixture did not finish loading"))
                .thenExecute(() -> {
                    var observer = owner.position();
                    owner.moveTo(Vec3.atBottomCenterOf(pickup.south(2)), 0, 0);
                    startSetup(owner, dog);
                    owner.setShiftKeyDown(false);
                    select(owner, pickup.below(), Direction.UP);
                    owner.moveTo(Vec3.atBottomCenterOf(destination.south()), 0, 0);
                    select(owner, destination, Direction.UP);
                    owner.moveTo(Vec3.atBottomCenterOf(pickup.south(2)), 0, 0);
                    click(owner, dog);
                    h.assertTrue(dog.isLogisticsWorking(), "Could not assign the isolated route: dog=" + dog.position()
                            + ", original=" + (level.getEntity(dog.getUUID()) == dog)
                            + ", loaded pickup=" + level.hasChunkAt(pickup)
                            + ", destination accepts top insertion="
                            + (level.getCapability(Capabilities.ItemHandler.BLOCK, destination, Direction.UP) != null));
                    spawnDrop(level, Vec3.atBottomCenterOf(pickup), cargo);
                    owner.moveTo(observer, 0, 0);
                }).thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getMouthItem(), cargo),
                        "The dog did not pick up cargo before the destination was unloaded"))
                .thenExecute(() -> {
                    dog.moveTo(Vec3.atBottomCenterOf(holding), 0, 0);
                    dog.getNavigation().stop();
                    chunks.removeRegionTicket(ticket, pickupChunk, 2, pickupChunk.toLong());
                    chunks.removeRegionTicket(ticket, destinationChunk, 2, destinationChunk.toLong());
                }).thenWaitUntil(() -> h.assertTrue(!level.hasChunkAt(destination) && level.hasChunkAt(pickup)
                                && CourierTrips.entitiesReady(level, holdingChunk),
                        "The real destination chunk did not unload while the pickup and dog remained loaded"))
                .thenExecuteFor(85, () -> h.assertTrue(!level.hasChunkAt(destination) && dog.isLogisticsWorking()
                                && level.getEntity(dog.getUUID()) == dog && ItemStack.matches(dog.getMouthItem(), cargo)
                                && ItemStack.matches(dog.logistics().cargo(), cargo),
                        "An active dog force-loaded its destination or lost the exact cargo during an unloaded retry"))
                .thenExecute(() -> chunks.addRegionTicket(ticket, destinationChunk, 2, destinationChunk.toLong()))
                .thenWaitUntil(() -> h.assertTrue(CourierTrips.entitiesReady(level, destinationChunk)
                                && level.getBlockEntity(destination) instanceof ChestBlockEntity,
                        "The original chest did not return after explicitly loading its chunk"))
                .thenExecute(() -> dog.moveTo(Vec3.atBottomCenterOf(destination.west()), 0, 0))
                .thenWaitUntil(() -> h.assertTrue(dog.logistics().cargo().isEmpty()
                                && level.getBlockEntity(destination) instanceof ChestBlockEntity chest
                                && ItemStack.matches(chest.getItem(0), cargo),
                        "The dog did not deliver the original stack after the chest became available again"))
                .thenExecute(dog::discard)
                .thenSucceed();
    }

    static void activityExclusivity(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = dog(h, owner, 3, 4);
        dog.setAge(0);
        CompanionRoster.tamed(owner, dog);
        var pack = SophisticatedBackpackGameTests.packedBag();
        owner.setItemInHand(HAND, pack.stack());
        click(owner, dog);
        pack.assertExact(h, dog.backpack().wornStack());
        var wheel = new BlockPos(6, 1, 3);
        h.setBlock(wheel, ExerciseWheel.BLOCK.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        h.setBlock(DESTINATION, Blocks.CHEST);
        assign(h, owner, dog, DESTINATION, DESTINATION_FACE);
        h.setBlock(DESTINATION, Blocks.AIR);
        var cargo = cargo();
        drop(h, cargo);
        var wheelPos = h.absolutePos(wheel);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getMouthItem(), cargo),
                        "The dog did not acquire cargo before testing activity switches"))
                .thenExecute(() -> {
                    CompanionWhistleTests.equip(owner);
                    select(owner, wheelPos, Direction.UP);
                    h.assertTrue(dog.isLogisticsWorking() && dog.exerciseWheel() == null,
                            "An active logistics dog switched to the wheel");
                    startSetup(owner, dog);
                    h.assertTrue(dog.logistics().paused(), "Crouch-wrench did not pause the logistics route");
                    owner.setShiftKeyDown(false);
                    CompanionWhistleTests.equip(owner);
                    select(owner, wheelPos, Direction.UP);
                }).thenWaitUntil(() -> h.assertTrue(dog.runningOnWheel() && dog.logistics().paused(),
                        "The paused logistics dog could not run on the wheel"))
                .thenExecute(() -> {
                    retained(h, dog, cargo);
                    pack.assertExact(h, dog.backpack().wornStack());
                    startSetup(owner, dog);
                    h.assertTrue(dog.runningOnWheel() && dog.logistics().paused(),
                            "A wheel runner resumed the logistics route concurrently");
                    owner.setShiftKeyDown(false);
                    owner.setItemInHand(HAND, ItemStack.EMPTY);
                    select(owner, wheelPos, Direction.UP);
                    h.assertTrue(dog.exerciseWheel() == null, "The owner could not release the dog from the wheel");
                    startSetup(owner, dog);
                    h.assertTrue(dog.isLogisticsWorking(), "The dog could not resume logistics after wheel release");
                    var cart = h.spawn(EntityType.MINECART, 6, 1, 4);
                    h.assertTrue(dog.startRiding(cart), "Could not board the minecart in the fixture");
                }).thenWaitUntil(() -> h.assertTrue(dog.isPassenger() && dog.logistics().paused(),
                        "Boarding did not pause the resumed route"))
                .thenExecute(() -> {
                    retained(h, dog, cargo);
                    pack.assertExact(h, dog.backpack().wornStack());
                    h.assertTrue(owner.getInventory().countItem(pack.stack().getItem()) == 0,
                            "Switching between activities duplicated the backpack");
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

    static void startSetup(ServerPlayer player, FrenchieEntity dog) {
        player.setItemInHand(HAND, new ItemStack(BuiltInRegistries.ITEM.getOptional(createId("wrench")).orElseThrow()));
        player.setShiftKeyDown(true);
        click(player, dog);
    }

    static void click(ServerPlayer player, FrenchieEntity dog) {
        GameTestPlayers.interact(player, dog, HAND);
    }

    static void select(ServerPlayer player, BlockPos pos, Direction face) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false));
    }

    private static FrenchieEntity dog(GameTestHelper h, ServerPlayer owner, int x, int z) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), x, 1, z);
        dog.tame(owner);
        return dog;
    }

    static ItemStack cargo() {
        var stack = new ItemStack(Items.COPPER_INGOT, 7);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Workshop batch"));
        return stack;
    }

    private static ItemEntity drop(GameTestHelper h, ItemStack cargo) {
        return spawnDrop(h.getLevel(), h.absoluteVec(new Vec3(3.5, 1.1, 5.5)), cargo);
    }

    static ItemEntity spawnDrop(ServerLevel level, Vec3 pos, ItemStack cargo) {
        var entity = new ItemEntity(level, pos.x, pos.y, pos.z, cargo.copy(), 0, 0, 0);
        entity.setNoPickUpDelay();
        level.addFreshEntity(entity);
        return entity;
    }

    private static int ground(GameTestHelper h, ItemStack stack) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(PICKUP)).inflate(12),
                e -> ItemStack.isSameItemSameComponents(e.getItem(), stack)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static int stored(GameTestHelper h, BlockPos pos, Direction face, ItemStack stack) {
        var inventory = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), face);
        if (inventory == null) return 0;
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            var stored = inventory.getStackInSlot(slot);
            if (ItemStack.isSameItemSameComponents(stored, stack)) count += stored.getCount();
        }
        return count;
    }

    private static Block createBlock(String name) {
        return BuiltInRegistries.BLOCK.getOptional(createId(name)).orElseThrow();
    }

    private static ResourceLocation createId(String name) {
        return ResourceLocation.fromNamespaceAndPath("create", name);
    }
}
