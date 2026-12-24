package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityBatonItem;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityGoal;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityObstacleBlock;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.reaction.DangerReaction;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
//? if >=26.1 {
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.UUID;

final class LifecycleMatrixTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void fetchWhistleSitThunder(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = CompanionWhistleTests.dog(h, owner, 2, 5);
        dog.standUp();
        var id = dog.getUUID();
        CompanionRoster.tamed(owner, dog);
        var toy = ball("Thunder round");
        var area = owner.getBoundingBox().inflate(10);
        var parked = new Vec3[1];
        owner.setOnGround(true);
        owner.setXRot(48);
        owner.setItemInHand(HAND, toy.copy());
        ToyThrowTests.charge(h.startSequence(), h, owner, HAND, toy, 5)
                .thenWaitUntil(() -> {
                    ToyThrowTests.landedToy(h, area, toy);
                    h.assertTrue(dog.hasToyJob() && dog.getOffhandItem().isEmpty(),
                            "The dog did not pursue the named ball while it was still on the ground");
                })
                .thenExecute(() -> {
                    owner.snapTo(h.absoluteVec(new Vec3(2.5, 1, 3.5)), 0, 0);
                    CompanionWhistleTests.equip(owner);
                    CompanionWhistleTests.whistle(owner, false);
                })
                .thenWaitUntil(() -> {
                    var current = live(h, owner, id);
                    h.assertTrue(owner.isWithinEntityInteractionRange(current, 0) && !current.hasToyJob()
                                    && current.getOffhandItem().isEmpty(),
                            "Recall did not end the fetch before pickup");
                    ToyThrowTests.landedToy(h, area, toy);
                })
                .thenExecute(() -> {
                    var current = live(h, owner, id);
                    order(h, owner, current, OwnerMenu.Action.SIT);
                    parked[0] = current.position();
                    h.spawn(EntityType.LIGHTNING_BOLT, 8, 1, 8);
                })
                .thenWaitUntil(() -> h.assertTrue(live(h, owner, id).reactions().isFrightened(),
                        "The sitting dog did not hear real thunder"))
                .thenExecuteFor(45, () -> {
                    var current = live(h, owner, id);
                    h.assertTrue(current.isOrderedToSit() && current.isSitting()
                                    && current.position().distanceToSqr(parked[0]) < 0.25
                                    && current.getNavigation().isDone() && !current.respondingToWhistle()
                                    && !current.hasToyJob() && current.getOffhandItem().isEmpty()
                                    && owner.getInventory().countItem(toy.getItem()) == 0,
                            "Thunder resumed an old fetch or recall, displaced the sitting dog, or changed its ball");
                    ToyThrowTests.landedToy(h, area, toy);
                })
                .thenExecute(() -> {
                    var current = live(h, owner, id);
                    var dropped = ToyThrowTests.landedToy(h, area, toy);
                    owner.snapTo(dropped.position(), 0, 0);
                    dropped.playerTouch(owner);
                    assertReturned(h, owner, current.getOffhandItem(), toy, area);
                    h.assertTrue(current.isOrderedToSit(), "Collecting a ball changed the sit order");
                    owner.snapTo(current.position().add(1, 0, 0), 0, 0);
                    order(h, owner, current, OwnerMenu.Action.FOLLOW);
                    h.assertTrue(!current.isOrderedToSit(), "Follow was unavailable after ball recovery");
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    static void sleepBubblesOwnerHurt(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        //? if >=26.1 {
        owner.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        //?}
        var dog = CompanionTravelTests.dog(h, owner);
        var toy = new ItemStack(FrenchieRegistry.BUBBLE_TOY.get());
        FurnitureGameTests.settleAtPetBed(h, owner, dog, false)
                // Let spawn protection expire before starting the short spectator window.
                .thenExecuteAfter(65, () -> {
                    owner.snapTo(dog.position().add(0, 0, -2), 0, 16);
                    owner.setItemInHand(HAND, toy.copy());
                    owner.getMainHandItem().use(owner.level(), owner, HAND);
                    h.assertTrue(dog.isFrenchieSleeping() && dog.bubblePlay().engaged()
                                    && dog.playPose() == PlayPose.BUBBLE_WATCH,
                            "A real puff did not engage the dog as a sleeping spectator");
                })
                .thenExecuteAfter(3, () -> {
                    h.assertTrue(dog.isFrenchieSleeping() && dog.bubblePlay().engaged(),
                            "The bubble invitation expired before the fall");
                    owner.snapTo(h.absoluteVec(new Vec3(8.5, 1, 8.5)), 0, 0);
                    h.assertTrue(owner.hurtServer(h.getLevel(), owner.damageSources().fall(), 6),
                            "Owner fall damage was not accepted");
                    h.assertTrue(!dog.isFrenchieSleeping() && !dog.bubblePlay().engaged(),
                            "Owner injury left the sleeping bubble watch active");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.distanceToSqr(owner) < 9
                                && dog.goalSelector.getAvailableGoals().stream().anyMatch(goal ->
                                        goal.isRunning() && goal.getGoal().getClass().getSimpleName().equals("OwnerConcernGoal")),
                        "The awakened dog did not reach and check on its injured owner"))
                .thenExecuteFor(25, () -> h.assertTrue(!dog.bubblePlay().engaged() && !dog.isOrderedToSit()
                                && dog.petBed() != null && ItemStack.matches(owner.getMainHandItem(), toy),
                        "The concern reaction restored bubble play, changed the order or bed, or consumed the toy"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
    }

    static void deliveryLavaRescue(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 5.5);
        var recipient = CompanionTravelTests.player(h, 9.5, 8.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var id = dog.getUUID();
        var parcel = FrenchieDeliveryGameTests.parcel();
        var area = owner.getBoundingBox().inflate(12);
        var origin = new BlockPos[1];
        owner.setItemInHand(HAND, parcel.copy());
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Courier never landed"))
                .thenExecute(() -> {
                    FrenchieDeliveryGameTests.confirm(owner, recipient, dog);
                    h.assertTrue(dog.isDelivering() && ItemStack.matches(dog.getParcel(), parcel)
                                    && owner.getInventory().isEmpty() && recipient.getInventory().isEmpty(),
                            "Delivery never took sole custody of the marked bundle");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.isDelivering() && !dog.getNavigation().isDone(),
                        "Courier never started moving on its delivery"))
                .thenExecute(() -> {
                    origin[0] = dog.blockPosition();
                    owner.snapTo(h.absoluteVec(new Vec3(2.5, 1, 2.5)), 0, 0);
                    trap(h, origin[0], Blocks.LAVA.defaultBlockState());
                })
                .thenWaitUntil(() -> h.assertTrue(dog.isInLava() && dog.isEscapingDanger(),
                        "Courier never entered the lava hazard"))
                .thenWaitUntil(() -> {
                    var current = live(h, owner, id);
                    h.assertTrue(current != dog && !current.blockPosition().equals(origin[0])
                                    && current.distanceToSqr(owner) < 36 && !current.isOnFire(),
                            "Trapped courier was not restored safely beside the owner");
                })
                .thenExecuteFor(25, () -> {
                    var current = live(h, owner, id);
                    h.assertTrue(!current.isDelivering() && !current.isEscapingDanger()
                                    && current.getHealth() == current.getMaxHealth()
                                    && ItemStack.matches(current.getParcel(), parcel)
                                    && owner.getInventory().isEmpty() && recipient.getInventory().isEmpty()
                                    && looseItems(h, area, parcel) == 0,
                            "Rescue resumed delivery or changed custody of the named, filled bundle");
                })
                .thenExecute(() -> {
                    var current = live(h, owner, id);
                    owner.snapTo(current.position().add(1, 0, 0), 0, 0);
                    GameTestPlayers.interact(owner, current, HAND);
                    assertReturned(h, owner, current.getParcel(), parcel, area);
                    h.assertTrue(recipient.getInventory().isEmpty(), "Recipient got a copy of the rescued bundle");
                    CompanionTravelTests.disconnect(owner, recipient);
                }).thenSucceed();
    }

    static void swimSitDrowningShore(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 5.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var id = dog.getUUID();
        var feet = h.absolutePos(new BlockPos(5, 1, 5));
        h.setBlock(new BlockPos(5, 1, 5), Blocks.WATER);
        owner.setNoGravity(true);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.isSwimming() && !dog.isEyeInFluid(FluidTags.WATER)
                                && !dog.isEscapingDanger(), "Frenchie never began a surface swim"))
                .thenExecute(() -> {
                    order(h, owner, dog, OwnerMenu.Action.SIT);
                    h.assertTrue(dog.isOrderedToSit(), "The owner could not order Sit while the dog was swimming");
                    owner.snapTo(h.absoluteVec(new Vec3(2.5, 1, 3.5)), 0, 0);
                    trap(h, feet, Blocks.WATER.defaultBlockState());
                })
                .thenWaitUntil(() -> h.assertTrue(dog.isEyeInFluid(FluidTags.WATER)
                                && dog.isEscapingDanger() && !dog.isOrderedToSit(),
                        "Sustained submersion did not cause survival to override the sit order"))
                .thenWaitUntil(() -> {
                    var current = live(h, owner, id);
                    h.assertTrue(current != dog && current.onGround() && !current.isInWater()
                                    && current.distanceToSqr(owner) < 36 && !current.isOrderedToSit(),
                            "Drowning rescue did not restore the same dog on dry shore in Follow");
                })
                .thenExecuteFor(25, () -> {
                    var current = live(h, owner, id);
                    h.assertTrue(!current.isEscapingDanger() && !current.isOrderedToSit()
                                    && !current.isInWater() && current.getAirSupply() == current.getMaxAirSupply(),
                            "After reaching shore the dog resumed the drowned sit order or remained in danger");
                })
                .thenExecute(() -> {
                    var current = live(h, owner, id);
                    owner.snapTo(current.position().add(1, 0, 0), 0, 0);
                    order(h, owner, current, OwnerMenu.Action.SIT);
                    h.assertTrue(current.isOrderedToSit(), "The dog could not accept a fresh sit order on shore");
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    static void agilityBallDimension(GameTestHelper h, boolean automatic) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var id = dog.getUUID();
        CompanionRoster.tamed(owner, dog);
        var baton = course(h);
        var toy = ball(automatic ? "Catch-up round" : "Whistle round");
        long[] departed = new long[1];
        int[] departureAge = new int[1];
        var area = owner.getBoundingBox().inflate(10);
        var nether = h.getLevel().getServer().getLevel(Level.NETHER);
        h.assertTrue(nether != null, "Missing dedicated test Nether");
        // The two registered cases can run concurrently in the same Nether.
        var landing = new BlockPos(automatic ? 72 : 136, 150, 72);
        var destination = new AABB(landing).inflate(10);
        var chunk = ChunkPos.containing(landing);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) nether.getChunk(chunk.x() + dx, chunk.z() + dz);
        }
        nether.getChunkSource().addTicketWithRadius(TicketType.FORCED, chunk, 2);
        for (var pos : BlockPos.betweenClosed(landing.offset(-5, -1, -5), landing.offset(5, -1, 5))) {
            nether.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }

        class Trip {
            long started;
            long landed;
            ItemEntity original;

            String timing() {
                long now = h.getLevel().getGameTime();
                return " phase=" + now % 40 + " courseTicks=" + (now - started)
                        + " landingTicks=" + (landed == 0 ? "pending" : landed - started)
                        + " dogTicks=" + dog.tickCount + " pos=" + dog.position();
            }

            void checkCourse(String step) {
                String context = step + timing();
                h.assertTrue(h.getLevel().getEntity(id) == dog, "Lost the original source dog " + context);
                h.assertTrue(nether.getEntity(id) == null, "Dog already in Nether " + context);
                h.assertTrue(dog.agility().isActive(), "Course cancelled " + context);
                h.assertTrue(runningAgility(dog), "Agility goal lost control " + context);
                h.assertTrue(!dog.hasToyJob(), "Fetch accepted during agility " + context);
                h.assertTrue(dog.getOffhandItem().isEmpty(), "Dog carrying an item during agility " + context);
            }

            int destinationCount() {
                return nether.getEntitiesOfClass(ItemEntity.class, destination,
                                e -> ItemStack.isSameItemSameComponents(e.getItem(), toy))
                        .stream().mapToInt(e -> e.getItem().getCount()).sum();
            }

            void checkBall(FrenchieEntity current, String step) {
                String context = step + timing();
                int copies = destinationCount();
                h.assertTrue(copies == 0, "Nether received " + copies + " marked balls " + context);
                h.assertTrue(owner.getInventory().countItem(toy.getItem()) == 0, "Owner holds a ball " + context);
                h.assertTrue(current.getOffhandItem().isEmpty(), "Dog retained an item " + context);
                h.assertTrue(h.getLevel().getEntity(original.getUUID()) == original, "Source ball replaced " + context);
                h.assertTrue(ItemStack.matches(original.getItem(), toy), "Source ball stack changed " + context);
                int loose = looseItems(h, area, toy);
                h.assertTrue(loose == 1, "Source ground has " + loose + " balls " + context);
            }
        }
        var trip = new Trip();
        var sequence = h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround()
                                && nether.areEntitiesActuallyLoadedAndTicking(chunk), "Agility or Nether fixture is not ready"))
                // Leave time for the real throw without waiting a full cycle on an active course.
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getGameTime() % 40 == (automatic ? 20 : 1),
                        "Missed the agility setup window"))
                .thenExecute(() -> {
                    // Idle AI can wander while the Nether loads. Align once, before giving any orders.
                    dog.getNavigation().stop();
                    dog.snapTo(h.absoluteVec(new Vec3(5.5, 1, 5.5)), 0, 0);
                    dog.setDeltaMovement(Vec3.ZERO);
                    trip.started = h.getLevel().getGameTime();
                    startAgility(h, owner, dog, baton);
                })
                .thenWaitUntil(() -> h.assertTrue(runningAgility(dog), "Agility goal never controlled the dog"))
                .thenExecute(() -> {
                    owner.setItemInHand(HAND, toy.copy());
                    owner.setOnGround(true);
                    owner.setYRot(-90); // Throw across the yard, clear of the dog's path.
                    owner.setXRot(48);
                });
        ToyThrowTests.charge(sequence, h, owner, HAND, toy, 5)
                .thenExecute(() -> {
                    ToyThrowTests.launchedToy(h, area, toy);
                    trip.checkCourse("at release");
                })
                .thenWaitUntil(() -> h.assertTrue(looseItems(h, area, toy) > 0
                                || h.getLevel().getGameTime() >= trip.started + 19, "Waiting for the thrown ball"))
                .thenExecute(() -> {
                    trip.landed = h.getLevel().getGameTime();
                    h.assertTrue(looseItems(h, area, toy) > 0, "Missed the landing deadline" + trip.timing());
                    trip.original = ToyThrowTests.landedToy(h, area, toy);
                    trip.checkCourse("at impact");
                    trip.checkBall(dog, "at impact");
                })
                // Catch-up needs the first phase 39. The whistle case leaves time for goal cancellation.
                .thenWaitUntil(() -> h.assertTrue(!automatic || h.getLevel().getGameTime() >= trip.started + 19,
                        "Waiting for roster phase 39"))
                .thenExecute(() -> {
                    long elapsed = h.getLevel().getGameTime() - trip.started;
                    h.assertTrue(automatic ? elapsed == 19 : elapsed <= 34, "Missed departure" + trip.timing());
                    trip.checkCourse("before departure");
                    trip.checkBall(dog, "before departure");
                    h.assertTrue(owner.teleportTo(nether, landing.getX() + .5, landing.getY(), landing.getZ() + .5,
                                    Set.of(), 0, 0, true) && owner.level() == nether,
                            "Owner did not cross dimensions");
                    departed[0] = h.getLevel().getGameTime();
                    departureAge[0] = dog.tickCount;
                });
        if (!automatic) {
            sequence.thenWaitUntil(() -> {
                    var source = h.getLevel();
                    long now = source.getGameTime();
                    long elapsed = now - departed[0];
                    boolean present = source.getEntity(id) == dog && dog.isAlive();
                    boolean cancelled = !dog.agility().isActive() && !runningAgility(dog)
                            && !dog.hasToyJob() && dog.getNavigation().isDone();
                    String state = "elapsed=" + elapsed + " dogTicks=" + (dog.tickCount - departureAge[0])
                            + " rosterPhase=" + now % 40 + " source=" + present + " removed=" + dog.isRemoved()
                            + " destination=" + (nether.getEntity(id) != null)
                            + " ticking=" + CourierTrips.entitiesReady(source, dog.chunkPosition())
                            + " active=" + dog.agility().isActive() + " running=" + runningAgility(dog)
                            + " fetch=" + dog.hasToyJob() + " navDone=" + dog.getNavigation().isDone()
                            + " target=" + dog.getNavigation().getTargetPos()
                            + " goals=" + dog.goalSelector.getAvailableGoals().stream().filter(goal -> goal.isRunning())
                                    .map(goal -> goal.getGoal().getClass().getName()).toList();
                    if (elapsed <= 4 || elapsed % 40 == 0 || present && cancelled) {
                        com.mojang.logging.LogUtils.getLogger().info("Agility departure {}", state);
                    }
                    h.assertTrue(present && cancelled,
                            "The departed owner left the old course, navigation, or rejected fetch active: " + state);
                })
                .thenExecute(() -> {
                    trip.checkBall(dog, "before whistle");
                    CompanionWhistleTests.equip(owner);
                    CompanionWhistleTests.whistle(owner, false);
                });
        }
        Runnable checkArrival = () -> {
            var current = liveInOwnerLevel(h, owner, id);
            trip.checkBall(current, "after arrival");
            h.assertTrue(h.getLevel().getEntity(id) == null, "Original dog remained in the yard");
            h.assertTrue(current.distanceToSqr(owner) < 36, "Arriving dog too far from owner");
            h.assertTrue(nether.getEntities(FrenchieRegistry.FRENCHIE.get(), d -> d.isOwnedBy(owner)).size() == 1,
                    "Multiple owned dogs in the Nether");
            h.assertTrue(!current.agility().isActive() && !runningAgility(current), "Agility resumed after travel");
            h.assertTrue(!current.hasToyJob(), "Fetch resumed after travel");
            h.assertTrue(!current.isOrderedToSit(), "Travel installed a sit order");
        };
        sequence.thenWaitUntil(() -> h.assertTrue(nether.getEntity(id) != null,
                        automatic ? "Frenchie never caught up without a whistle" : "Whistle did not bring the Frenchie"))
                .thenExecute(checkArrival)
                .thenExecuteAfter(3, checkArrival)
                .thenExecute(() -> {
                    // Challenge the destination query only after both clean observations, with no tick for pickup.
                    if (automatic) {
                        var duplicate = new ItemEntity(nether, owner.getX(), owner.getY(), owner.getZ(), toy.copy());
                        h.assertTrue(nether.addFreshEntity(duplicate), "Could not place the duplicate ball control");
                        try {
                            h.assertTrue(trip.destinationCount() == 1, "Destination check missed a duplicate ball");
                        } finally {
                            duplicate.discard();
                        }
                        checkArrival.run();
                    }
                    nether.getChunkSource().removeTicketWithRadius(TicketType.FORCED, chunk, 2);
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    static void repeatedDanger(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var baton = course(h);
        var firstHit = new long[1];
        float health = dog.getHealth();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Agility dog never landed"))
                .thenExecute(() -> startAgility(h, owner, dog, baton))
                .thenWaitUntil(() -> h.assertTrue(runningAgility(dog), "First agility course never ran"))
                .thenExecute(() -> {
                    firstHit[0] = h.getLevel().getGameTime();
                    dog.hurtServer(h.getLevel(), dog.damageSources().generic(), 2);
                    h.assertTrue(!dog.agility().isActive() && dog.getHealth() == health
                                    && dog.dangerReaction() == DangerReaction.STARTLE,
                            "The first generic hit did not interrupt valid agility without hurting the dog");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.dangerReaction() == DangerReaction.NONE,
                        "The first danger animation did not finish"))
                .thenExecute(() -> startAgility(h, owner, dog, baton))
                .thenWaitUntil(() -> h.assertTrue(runningAgility(dog), "A new agility course never ran after the first hit"))
                .thenExecute(() -> {
                    h.assertTrue(h.getLevel().getGameTime() - firstHit[0] < 60, "Second hit missed the reaction cooldown");
                    dog.hurtServer(h.getLevel(), dog.damageSources().generic(), 2);
                    h.assertTrue(!dog.agility().isActive() && dog.getHealth() == health,
                            "The reaction cooldown swallowed the second activity interruption");
                })
                // Vanilla removes the canceled goal wrapper on its next selector update.
                .thenExecuteAfter(3, () -> h.assertTrue(!runningAgility(dog), "Agility kept the movement goal"))
                .thenExecuteFor(12, () -> h.assertTrue(!runningAgility(dog) && !dog.agility().isActive()
                                && !dog.isOrderedToSit(), "The interrupted course resumed or installed an unwanted order"))
                .thenExecute(() -> {
                    startAgility(h, owner, dog, baton);
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    private static void order(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog, OwnerMenu.Action action) {
        owner.setItemInHand(HAND, ItemStack.EMPTY);
        owner.setShiftKeyDown(true);
        GameTestPlayers.interact(owner, dog, HAND);
        owner.setShiftKeyDown(false);
        h.assertTrue(OwnerMenu.respond(owner, dog.getUUID(), action) == 1, "Owner menu rejected " + action);
    }

    private static FrenchieEntity live(GameTestHelper h, ServerPlayer owner, UUID id) {
        h.assertTrue(owner.level() == h.getLevel(), "Owner is outside the test yard");
        return liveInOwnerLevel(h, owner, id);
    }

    private static FrenchieEntity liveInOwnerLevel(GameTestHelper h, ServerPlayer owner, UUID id) {
        var entity = owner.level().getEntity(id);
        h.assertTrue(entity instanceof FrenchieEntity dog && dog.isAlive() && dog.isOwnedBy(owner),
                "The original Frenchie is unavailable in the owner's dimension");
        h.assertTrue(owner.level().getEntitiesOfClass(FrenchieEntity.class, entity.getBoundingBox().inflate(48),
                        dog -> dog.isOwnedBy(owner)).size() == 1,
                "The test area contains more than one owned Frenchie");
        return (FrenchieEntity) entity;
    }

    private static ItemStack ball(String name) {
        return CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), name);
    }

    private static int looseItems(GameTestHelper h, AABB area, ItemStack expected) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, area, item -> item.getItem().is(expected.getItem()))
                .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void assertReturned(GameTestHelper h, ServerPlayer owner, ItemStack retained, ItemStack expected, AABB area) {
        h.assertTrue(retained.isEmpty() && ItemStack.matches(owner.getMainHandItem(), expected)
                        && owner.getInventory().countItem(expected.getItem()) == 1 && looseItems(h, area, expected) == 0,
                "Owner did not recover exactly one intact " + expected.getHoverName().getString());
    }

    private static void trap(GameTestHelper h, BlockPos feet, BlockState fluid) {
        for (var pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 2, 1))) {
            boolean inside = pos.getX() == feet.getX() && pos.getZ() == feet.getZ() && pos.getY() < feet.getY() + 2;
            h.getLevel().setBlockAndUpdate(pos, inside ? fluid : Blocks.OBSIDIAN.defaultBlockState());
        }
    }

    private static ItemStack course(GameTestHelper h) {
        var baton = new ItemStack(FrenchieRegistry.AGILITY_BATON.get());
        for (int z : new int[]{7, 11}) {
            var hurdle = new BlockPos(5, 1, z);
            h.setBlock(hurdle, FrenchieRegistry.AGILITY_HURDLE.get().defaultBlockState()
                    .setValue(AgilityObstacleBlock.FACING, Direction.SOUTH));
            h.assertTrue(AgilityBatonItem.addObstacle(baton, h.getLevel(), h.absolutePos(hurdle), z == 7),
                    "Could not record the hurdle");
        }
        return baton;
    }

    private static void startAgility(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog, ItemStack baton) {
        owner.setItemInHand(HAND, baton);
        GameTestPlayers.interact(owner, dog, HAND);
        h.assertTrue(dog.agility().isActive(), "The owner did not start a valid agility course");
    }

    private static boolean runningAgility(FrenchieEntity dog) {
        return dog.goalSelector.getAvailableGoals().stream()
                .anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof AgilityGoal);
    }
}
