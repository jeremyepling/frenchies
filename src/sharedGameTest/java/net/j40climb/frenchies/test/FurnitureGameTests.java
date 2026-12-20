package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityBatonItem;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityGoal;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityObstacleBlock;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayBubbleEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.rest.FurnitureVisitGoal;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.common.block.ToyBasketBlock;
import net.j40climb.frenchies.common.block.ToyBasketBlockEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
//? if >=26.1 {
import net.minecraft.world.attribute.EnvironmentAttributes;
//?}
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class FurnitureGameTests {
    private FurnitureGameTests() {}

    static void bedAssignment(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var visitor = GameTestPlayers.connect(h);
        owner.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 1, 5))), 0, 0);
        visitor.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(6, 1, 5))), 0, 0);
        var dog = dog(h, owner);
        var bed = h.absolutePos(new BlockPos(3, 1, 3));
        h.getLevel().setBlock(bed, FrenchieRegistry.DOG_BED.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertTrue(!dog.assignPetBed(visitor, bed), "Visitor assigned another player's dog bed");
        CompanionRoster.tamed(owner, dog);
        var whistle = new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get());
        owner.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        var hit = new BlockHitResult(Vec3.atCenterOf(bed), Direction.UP, bed, false);
        owner.gameMode.useItemOn(owner, h.getLevel(), whistle, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(GlobalPos.of(h.getLevel().dimension(), bed).equals(dog.petBed()), "Assigned bed position was not saved");
        var restored = CompanionTravelTests.reload(h, dog);
        h.assertTrue(dog.petBed().equals(restored.petBed()), "Pet bed assignment was lost after restoring the dog");
        var invalid = bed.above();
        h.getLevel().setBlock(invalid, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertTrue(!restored.assignPetBed(owner, invalid), "Owner assigned a non-bed block");
        owner.gameMode.useItemOn(owner, h.getLevel(), whistle, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(restored.petBed() == null, "Using the whistle again did not clear the selected bed");
        h.succeed();
    }

    static void stayAtBedAndRecall(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 2.5, 2.5);
        var visitor = CompanionTravelTests.player(h, 4.5, 2.5);
        var dog = dog(h, owner);
        var bed = h.absolutePos(new BlockPos(1, 1, 1));
        h.setBlock(new BlockPos(1, 1, 1), FrenchieRegistry.DOG_BED.get());
        h.assertTrue(!dog.stayAtPetBed(visitor, bed), "Another player gave the stay order");

        CompanionRoster.tamed(owner, dog);
        CompanionWhistleTests.equip(owner);
        owner.setShiftKeyDown(true);
        var hit = new BlockHitResult(Vec3.atCenterOf(bed), Direction.UP, bed, false);
        owner.gameMode.useItemOn(owner, h.getLevel(), owner.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        owner.setShiftKeyDown(false);
        h.assertTrue(dog.isStayingAtPetBed() && !dog.isOrderedToSit(), "Bed order did not start a standing stay");
        var restored = CompanionTravelTests.reload(h, dog);
        var home = GlobalPos.of(h.getLevel().dimension(), bed);
        h.assertTrue(restored.isStayingAtPetBed() && home.equals(restored.petBed()), "Reload lost the bed stay");

        owner.snapTo(h.absoluteVec(new Vec3(80.5, 1, 9.5)), 180, 0);
        var napPosition = new Vec3[1];
        h.startSequence().thenWaitUntil(() -> h.assertTrue(restored.isRestingByPetBed() && restored.isFrenchieSleeping(),
                        "Dog did not settle at its bed while ordered to stay; home=" + restored.isStayingAtPetBed()
                                + ", bed=" + restored.petBed() + ", canRespond=" + restored.canRespondToOwner()
                                + ", removed=" + restored.isRemoved() + ", " + CompanionPlayTests.playState(h, restored)))
                .thenExecute(() -> napPosition[0] = restored.position())
                .thenExecuteFor(180, () -> {
                    double distance = restored.position().subtract(Vec3.atCenterOf(bed)).horizontalDistance();
                    h.assertTrue(restored.isStayingAtPetBed() && distance <= FrenchieEntity.PET_BED_ROAM_RADIUS + 1,
                            "Dog left the bed area to follow its owner");
                })
                .thenWaitUntil(() -> h.assertTrue(!restored.isFrenchieSleeping() && restored.isStayingAtPetBed()
                                && restored.distanceToSqr(napPosition[0]) > 1 && restored.isWithinHome(restored.blockPosition()),
                        "The dog did not wake and walk within its yard while the owner was away"))
                .thenExecute(() -> {
                    owner.snapTo(h.absoluteVec(new Vec3(9.5, 1, 9.5)), 180, 0);
                    CompanionWhistleTests.whistle(owner, false);
                })
                .thenWaitUntil(() -> h.assertTrue(!restored.isStayingAtPetBed() && home.equals(restored.petBed())
                                && restored.distanceToSqr(owner) <= 25,
                        "Whistle failed to resume following with the same assigned bed"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner, visitor))
                .thenSucceed();
    }

    static void dismissToBed(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 2.5, 2.5);
        var dog = dog(h, owner);
        var bed = new BlockPos(0, 1, 0);
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(dog.assignPetBed(owner, h.absolutePos(bed)), "Could not assign the dog bed");

        var far = h.absoluteVec(new Vec3(10.5, 1, 10.5));
        dog.snapTo(far, 45, 0);
        dog.sitDown();
        owner.snapTo(far.add(-1, 0, 0), 45, 0);
        h.setBlock(bed, Blocks.AIR);
        h.assertTrue(OwnerMenu.respond(owner, dog.getUUID(), OwnerMenu.Action.STAY) == 0
                        && dog.isOrderedToSit() && !dog.isStayingAtPetBed(),
                "Dismiss sent the dog to a removed bed or cleared its sit order");
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(OwnerMenu.respond(owner, dog.getUUID(), OwnerMenu.Action.STAY) == 1
                        && dog.isStayingAtPetBed() && !dog.isOrderedToSit(),
                "Dismiss did not send a seated dog home from outside the local bed assignment radius");
        var home = Vec3.atCenterOf(h.absolutePos(bed));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.distanceToSqr(home) < 9,
                        "The dismissed dog never reached the assigned pet bed"))
                .thenExecuteFor(50, () -> h.assertTrue(dog.isStayingAtPetBed()
                                && dog.isWithinHome(dog.blockPosition()),
                        "The dismissed dog left the yard to follow its owner"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner))
                .thenSucceed();
    }

    static void brokenStayBed(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 4.5);
        var dog = dog(h, owner);
        var bed = new BlockPos(4, 1, 4);
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(dog.stayAtPetBed(owner, h.absolutePos(bed)), "Owner could not start the bed stay");
        h.setBlock(bed, Blocks.AIR);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(!dog.isStayingAtPetBed() && dog.canRespondToOwner(),
                        "Removing the bed left a stale stay order"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner))
                .thenSucceed();
    }

    static void blockedBedRecovery(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        owner.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(4, 1, 7))), 0, 0);
        var dog = dog(h, owner);
        var bed = h.absolutePos(new BlockPos(8, 1, 5));
        h.getLevel().setBlock(bed, FrenchieRegistry.DOG_BED.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertTrue(dog.assignPetBed(owner, bed), "Could not assign recovery bed");
        for (var pos : BlockPos.betweenClosed(bed.offset(-1, 0, -1), bed.offset(1, 2, 1))) {
            if (!pos.equals(bed)) h.getLevel().setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        h.startSequence().thenExecuteAfter(45, () -> {
            h.assertTrue(!dog.isFrenchieSleeping(), "Dog slept inside blocked bed space");
            h.getLevel().setBlock(bed.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.getLevel().setBlock(bed.west(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.getLevel().setBlock(bed.west().above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }).thenWaitUntil(() -> h.assertTrue(dog.isFrenchieSleeping() && bed.closerToCenterThan(dog.position(), 2),
                        "Dog did not recover and sleep near the bed after access cleared"))
                .thenSucceed();
    }

    private static boolean bedsAllowSleep(FrenchieEntity dog) {
        //? if >=26.1 {
        return dog.level().environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, dog.blockPosition())
                .canSleep(dog.level());
        //?} else {
        /*return dog.level().dimensionType().bedWorks() && !dog.level().isDay();
        *///?}
    }

    static void nightAwake(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = CompanionTravelTests.dog(h, owner);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(bedsAllowSleep(dog) && dog.onGround(), "Expected a grounded dog at night"))
                .thenExecuteFor(40, () -> h.assertTrue(!owner.isSleeping() && !dog.isOrderedToSit()
                                && !dog.isFrenchieSleeping() && !dog.isBedtimeBuddy(),
                        "Night alone put a standing Frenchie to sleep"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner))
                .thenSucceed();
    }

    static void petBedWake(GameTestHelper h, boolean overnight) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = CompanionTravelTests.dog(h, owner);
        settleAtPetBed(h, owner, dog, overnight)
                .thenExecuteFor(20, () -> h.assertTrue(dog.isFrenchieSleeping(), "Dog woke before the nap could settle"))
                .thenWaitUntil(() -> h.assertTrue(!dog.isFrenchieSleeping(), "Short dog-bed nap never ended"))
                .thenExecuteFor(80, () -> h.assertTrue(bedsAllowSleep(dog) == overnight
                                && !dog.isFrenchieSleeping() && dog.petBed() != null,
                        "Clock changed, dog fell asleep again or lost its assigned bed after waking"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner))
                .thenSucceed();
    }

    static void fetchWithBedStay(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        owner.setOnGround(true);
        var staying = h.spawn(FrenchieRegistry.FRENCHIE.get(), 4, 1, 3);
        staying.tame(owner);
        var bed = new BlockPos(3, 1, 3);
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(staying.stayAtPetBed(owner, h.absolutePos(bed)), "Could not start the bed stay");
        var hurdle = new BlockPos(4, 1, 6);
        h.setBlock(hurdle, FrenchieRegistry.AGILITY_HURDLE.get());
        var baton = new ItemStack(FrenchieRegistry.AGILITY_BATON.get());
        h.assertTrue(AgilityBatonItem.addObstacle(baton, h.getLevel(), h.absolutePos(hurdle), true),
                "Could not record the hurdle");
        FrenchieRegistry.AGILITY_BATON.get().useOnDog(owner, baton, staying);
        h.assertTrue(!staying.agility().isActive() && staying.isStayingAtPetBed(),
                "The baton started a course during a bed stay");
        h.setBlock(hurdle, Blocks.AIR);

        var free = h.spawn(FrenchieRegistry.FRENCHIE.get(), 9, 1, 4);
        free.tame(owner);
        free.standUp();
        var hand = InteractionHand.MAIN_HAND;
        var toy = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), "Shared squeaker");
        var yard = owner.getBoundingBox().inflate(10);
        owner.setItemInHand(hand, toy.copy());
        owner.setXRot(45);
        h.onEachTick(() -> h.assertTrue(staying.isStayingAtPetBed() && !staying.hasToyJob()
                        && staying.getOffhandItem().isEmpty(), "The dog ordered to stay claimed the throw"));
        ToyThrowTests.charge(h.startSequence(), h, owner, hand, toy, 4)
                .thenWaitUntil(() -> ToyThrowTests.landedToy(h, yard, toy))
                .thenExecute(() -> h.assertTrue(staying.distanceToSqr(owner) < free.distanceToSqr(owner)
                                && staying.hasLineOfSight(owner) && free.hasToyJob(),
                        "The nearer dog should leave the throw for the available dog"))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(free.getOffhandItem(), toy)
                                && free.distanceToSqr(owner) <= 1.8 * 1.8,
                        "The available dog did not retrieve the named toy"))
                .thenExecute(() -> {
                    GameTestPlayers.interact(owner, free, hand);
                    h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy)
                                    && owner.getInventory().countItem(toy.getItem()) == 1 && free.getOffhandItem().isEmpty()
                                    && h.getLevel().getEntitiesOfClass(ItemEntity.class, yard,
                                            item -> item.getItem().is(toy.getItem())).isEmpty(),
                            "The two dogs did not return exactly one named toy");
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    static void fetchFromPetBed(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        owner.setOnGround(true);
        var dog = CompanionTravelTests.dog(h, owner);
        var hand = InteractionHand.MAIN_HAND;
        var toy = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
        toy.set(DataComponents.CUSTOM_NAME, Component.literal("Pocket squeaker"));
        var yard = owner.getBoundingBox().inflate(10);
        var thrown = new ItemEntity[1];
        var napping = settleAtPetBed(h, owner, dog, false)
                .thenExecute(() -> {
                    owner.setItemInHand(hand, toy.copy());
                    owner.setXRot(45);
                });
        ToyThrowTests.charge(napping, h, owner, hand, toy, 4)
                .thenExecute(() -> h.assertTrue(dog.isFrenchieSleeping() && !dog.toyPlay().hasJob(),
                        "The dog woke to fetch before the toy landed"))
                .thenWaitUntil(() -> {
                    thrown[0] = ToyThrowTests.landedToy(h, yard, toy);
                    h.assertTrue(owner.getInventory().isEmpty() && dog.getOffhandItem().isEmpty()
                                    && dog.toyPlay().hasJob(),
                            "The toy landing should wake the dog and start its fetch");
                })
                .thenWaitUntil(() -> h.assertTrue(!dog.isFrenchieSleeping() && ItemStack.matches(dog.getOffhandItem(), toy),
                        "The dog did not wake and collect the named toy; " + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> h.assertTrue(owner.getInventory().isEmpty() && thrown[0].isRemoved(),
                        "The owner or ground retained a copy after the dog collected the toy"))
                .thenWaitUntil(() -> h.assertTrue(dog.distanceToSqr(owner) <= 1.8 * 1.8,
                        "The dog did not return within handoff distance; " + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> {
                    owner.interactOn(dog, hand, Vec3.ZERO);
                    h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy)
                                    && owner.getInventory().countItem(toy.getItem()) == 1
                                    && dog.getOffhandItem().isEmpty()
                                    && h.getLevel().getEntitiesOfClass(ItemEntity.class, yard,
                                            item -> item.getItem().is(toy.getItem())).isEmpty(),
                            "The handoff should leave exactly one named toy with its owner");
                    CompanionTravelTests.disconnect(owner);
                })
                .thenSucceed();
    }

    static GameTestSequence settleAtPetBed(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog, boolean overnight) {
        var pos = new BlockPos(6, 1, 5);
        h.setBlock(pos, FrenchieRegistry.DOG_BED.get());
        return h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(bedsAllowSleep(dog) == overnight,
                        "The test clock did not reach the selected sleep window"))
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "The new dog did not land in the yard"))
                .thenExecute(() -> h.assertTrue(dog.assignPetBed(owner, h.absolutePos(pos)), "Could not assign the dog's bed"))
                .thenWaitUntil(() -> h.assertTrue(dog.isFrenchieSleeping() && dog.isRestingByPetBed(),
                        "Dog did not settle at its assigned bed; " + CompanionPlayTests.playState(h, dog)));
    }

    static void villageHomeAdoption(GameTestHelper h) {
        var dog = h.spawnWithNoFreeWill(FrenchieRegistry.FRENCHIE.get(), 2, 1, 2);
        var bed = h.absolutePos(new BlockPos(2, 1, 2));
        h.getLevel().setBlock(bed, FrenchieRegistry.DOG_BED.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        dog.setVillageHome(bed);
        h.assertTrue(dog.petBed() != null && dog.hasHome() && dog.getHomePosition().equals(bed),
                "Unowned village dog did not retain local home anchor");
        var owner = GameTestPlayers.connect(h);
        owner.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(3, 1, 2))), 0, 0);
        dog.tame(owner);
        h.assertTrue(dog.petBed() == null && !dog.hasHome(), "Adoption retained the unowned village home");
        h.succeed();
    }

    static void feedingStationMoment(GameTestHelper h) {
        bowlMoment(h, FrenchieRegistry.FEEDING_STATION.get());
    }

    static void foodBowlMoment(GameTestHelper h) {
        bowlMoment(h, FrenchieRegistry.FOOD_BOWL.get());
    }

    static void waterBowlMoment(GameTestHelper h) {
        bowlMoment(h, FrenchieRegistry.WATER_BOWL.get());
    }

    private static void bowlMoment(GameTestHelper h, Block type) {
        var owner = GameTestPlayers.connect(h);
        var dog = furnitureDog(h, owner, type);
        owner.getInventory().add(new ItemStack(Items.BONE));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.BOWL_DIP,
                        "Frenchie did not perform a bounded bowl visit"))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.NONE, "Bowl visit did not end"))
                .thenExecute(() -> h.assertTrue(owner.getInventory().countItem(Items.BONE) == 1,
                        "Bowl visit changed owner inventory"))
                .thenSucceed();
    }

    static void basketMoment(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var dog = furnitureDog(h, owner, FrenchieRegistry.TOY_BASKET.get());
        owner.setGameMode(GameType.SURVIVAL);
        var pos = h.absolutePos(new BlockPos(4, 1, 4));
        var toy = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
        toy.set(DataComponents.CUSTOM_NAME, Component.literal("Basket visit ball"));
        owner.setItemInHand(InteractionHand.MAIN_HAND, toy.copy());
        useBasket(h, owner, pos, ToyBasketBlockEntity.BALL);
        var basket = (ToyBasketBlockEntity) h.getLevel().getBlockEntity(pos);
        h.assertTrue(ItemStack.matches(toy, basket.getToy(ToyBasketBlockEntity.BALL)) && owner.getMainHandItem().isEmpty(),
                "Fixture failed to put the ball in the basket");
        // Keep the dog beside the basket during the staggered first-visit delay.
        dog.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        dog.snapTo(Vec3.atBottomCenterOf(pos.east()), 0, 0);
        owner.getInventory().add(new ItemStack(Items.BONE));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.BASKET_CARRY,
                        "Frenchie did not carry the basket toy; " + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> {
                    h.assertTrue(dog.getMouthItem().is(FrenchieRegistry.SQUEAKY_TOY.get()), "Basket prop was not shown in the mouth");
                    h.assertTrue(dog.getOffhandItem().isEmpty(), "Basket prop was moved into real offhand custody");
                    h.assertTrue(ItemStack.matches(toy, basket.getToy(ToyBasketBlockEntity.BALL)),
                            "Carrying the prop changed the stored toy");
                    h.assertTrue(owner.getInventory().countItem(Items.BONE) == 1
                                    && owner.getInventory().countItem(toy.getItem()) == 0,
                            "Basket visit changed owner inventory");
                }).thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.BASKET_WAIT && dog.getMouthItem().isEmpty(),
                        "Frenchie did not put away the toy and look back"))
                .thenExecute(() -> h.assertTrue(ItemStack.matches(toy, basket.getToy(ToyBasketBlockEntity.BALL)),
                        "Putting away the prop changed the stored toy"))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.NONE, "Toy basket visit did not end"))
                .thenExecute(() -> {
                    h.assertTrue(ItemStack.matches(toy, basket.getToy(ToyBasketBlockEntity.BALL))
                                    && dog.getOffhandItem().isEmpty()
                                    && owner.getInventory().countItem(toy.getItem()) == 0
                                    && h.getLevel().getEntitiesOfClass(ItemEntity.class, dog.getBoundingBox().inflate(6),
                                            item -> item.getItem().is(toy.getItem())).isEmpty(),
                            "The visit changed or duplicated the stored toy");
                    CompanionTravelTests.disconnect(owner);
                })
                .thenSucceed();
    }

    static void basketCustody(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 5.5);
        owner.setGameMode(GameType.SURVIVAL);
        owner.getInventory().clearContent();
        var hand = InteractionHand.MAIN_HAND;
        var relative = new BlockPos(4, 1, 4);
        var pos = h.absolutePos(relative);
        h.setBlock(relative, FrenchieRegistry.TOY_BASKET.get());
        var basket = (ToyBasketBlockEntity) h.getLevel().getBlockEntity(pos);
        var ball = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
        var bubbles = new ItemStack(FrenchieRegistry.BUBBLE_TOY.get());
        ball.set(DataComponents.CUSTOM_NAME, Component.literal("Pip's ball"));
        bubbles.set(DataComponents.CUSTOM_NAME, Component.literal("Bubble bottle"));
        h.assertTrue(!basket.hasToy(0) && !basket.hasToy(1), "A new basket invented a toy");
        owner.setItemInHand(hand, ball.copy());
        useBasket(h, owner, pos, ToyBasketBlockEntity.BUBBLES);
        h.assertTrue(ItemStack.matches(owner.getMainHandItem(), ball) && !basket.hasToy(1), "Wrong slot accepted the ball");
        useBasket(h, owner, pos, ToyBasketBlockEntity.BALL);
        h.assertTrue(owner.getMainHandItem().isEmpty() && ItemStack.matches(ball, basket.getToy(0)),
                "Putting the ball away changed its name or count");
        owner.setItemInHand(hand, bubbles.copy());
        useBasket(h, owner, pos, ToyBasketBlockEntity.BUBBLES);
        h.assertTrue(owner.getMainHandItem().isEmpty() && ItemStack.matches(bubbles, basket.getToy(1))
                        && basket.getBlockState().getValue(ToyBasketBlock.HAS_BALL)
                        && basket.getBlockState().getValue(ToyBasketBlock.HAS_BUBBLES), "Stocked basket render state did not match its slots");
        var registries = h.getLevel().registryAccess();
        var restored = (ToyBasketBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                pos, basket.getBlockState(), basket.saveWithFullMetadata(registries), registries);
        h.assertTrue(restored != null && ItemStack.matches(ball, restored.getToy(0))
                        && ItemStack.matches(bubbles, restored.getToy(1)), "Saving and reloading changed the basket's two named toys");
        useBasket(h, owner, pos, ToyBasketBlockEntity.BALL);
        h.assertTrue(ItemStack.matches(owner.getMainHandItem(), ball) && !basket.hasToy(0)
                        && ItemStack.matches(bubbles, basket.getToy(1)), "Taking the ball also disturbed the bottle");
        useBasket(h, owner, pos, ToyBasketBlockEntity.BALL);
        h.getLevel().destroyBlock(pos, true);
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(1));
        h.assertTrue(drops.stream().filter(e -> ItemStack.matches(e.getItem(), ball)).count() == 1
                        && drops.stream().filter(e -> ItemStack.matches(e.getItem(), bubbles)).count() == 1
                        && owner.getMainHandItem().isEmpty(), "Breaking the basket lost or duplicated a stored toy");
        CompanionTravelTests.disconnect(owner);
        h.succeed();
    }

    static void basketBedPlay(GameTestHelper h) {
        basketBedPlay(h, false);
    }

    static void basketRetry(GameTestHelper h) {
        basketBedPlay(h, true);
    }

    private static void basketBedPlay(GameTestHelper h, boolean testRetry) {
        var owner = GameTestPlayers.connect(h);
        owner.setGameMode(GameType.SURVIVAL);
        owner.getInventory().clearContent();
        var dog = furnitureDog(h, owner, FrenchieRegistry.TOY_BASKET.get());
        var bed = new BlockPos(6, 1, 4);
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        var pos = h.absolutePos(new BlockPos(4, 1, 4));
        var toy = new ItemStack(FrenchieRegistry.BUBBLE_TOY.get());
        toy.set(DataComponents.CUSTOM_NAME, Component.literal("Bedside bubbles"));
        dog.snapTo(Vec3.atBottomCenterOf(pos.east()), 0, 0);
        if (testRetry) dog.goalSelector.removeAllGoals(goal -> true);
        Runnable checkBasket = () -> {
            h.assertTrue(dog.isStayingAtPetBed() && dog.isWithinHome(dog.blockPosition())
                            && dog.petBed().pos().equals(h.absolutePos(bed)), "Basket play changed the stay order");
            h.assertTrue(h.getLevel().getBlockEntity(pos) instanceof ToyBasketBlockEntity basket
                            && !basket.hasToy(ToyBasketBlockEntity.BALL)
                            && ItemStack.matches(toy, basket.getToy(ToyBasketBlockEntity.BUBBLES)),
                    "Basket did not retain exactly the named bottle");
            h.assertTrue(owner.getInventory().isEmpty() && dog.getOffhandItem().isEmpty()
                            && h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(4),
                                    item -> item.getItem().is(toy.getItem())).isEmpty(), "Basket duplicated the bottle");
        };
        var sequence = h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Dog has not landed"))
                .thenExecute(() -> {
                    h.assertTrue(dog.stayAtPetBed(owner, h.absolutePos(bed)), "Fixture dog could not stay near its bed");
                    h.assertTrue(noseBubbles(dog) == 0 && dog.playPose() == PlayPose.NONE, "Dog was already playing");
                    owner.setItemInHand(InteractionHand.MAIN_HAND, toy.copy());
                    useBasket(h, owner, pos, ToyBasketBlockEntity.BUBBLES);
                }).thenExecute(checkBasket);
        if (testRetry) {
            // Drive one goal across both attempts. The normal bed case keeps the entire AI scheduler.
            var visit = new FurnitureVisitGoal(dog);
            sequence.thenWaitUntil(() -> h.assertTrue(visit.canUse(), "Dog never selected the stocked basket"))
                    .thenExecute(() -> {
                        var blockers = new PlayBubbleEntity[6];
                        for (int i = 0; i < blockers.length; i++) {
                            blockers[i] = h.spawn(FrenchieRegistry.PLAY_BUBBLE.get(), 5, 3, 5);
                        }
                        visit.start();
                        visit.tick();
                        h.assertTrue(!visit.canContinueToUse() && dog.playPose() == PlayPose.NONE && noseBubbles(dog) == 0,
                                "Full bubble limit failed to reject the visit");
                        visit.stop();
                        for (var blocker : blockers) blocker.discard();
                        h.assertTrue(!visit.canUse(), "Failed basket visit retried immediately");
                    }).thenExecute(checkBasket)
                    .thenExecuteAfter(400, () -> {
                        h.assertTrue(visit.canUse(), "Failed basket visit charged the full play cooldown");
                        visit.start();
                        visit.tick();
                        assertPlaying(h, dog);
                        checkBasket.run();
                    })
                    .thenExecuteAfter(18, () -> {
                        visit.tick();
                        h.assertTrue(!visit.canContinueToUse(), "Recovered visit failed to finish");
                        visit.stop();
                    }).thenExecuteAfter(400, () -> h.assertTrue(!visit.canUse(),
                            "Successful basket play skipped its long cooldown"));
        } else {
            sequence.thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.BUBBLE_NOSE,
                            "Dog did not play with its only toy. " + CompanionPlayTests.playState(h, dog)))
                    .thenExecute(() -> assertPlaying(h, dog)).thenExecute(checkBasket);
        }
        sequence.thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.NONE && noseBubbles(dog) == 0,
                        "Basket play failed to finish"))
                .thenExecute(checkBasket).thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
    }

    private static int noseBubbles(FrenchieEntity dog) {
        return dog.level().getEntitiesOfClass(PlayBubbleEntity.class, dog.getBoundingBox().inflate(2),
                bubble -> bubble.noseDogId() == dog.getId()).size();
    }

    private static void assertPlaying(GameTestHelper h, FrenchieEntity dog) {
        h.assertTrue(dog.playPose() == PlayPose.BUBBLE_NOSE && noseBubbles(dog) == 1,
                "Dog did not balance one bubble from the basket");
    }

    private static void useBasket(GameTestHelper h, ServerPlayer owner, BlockPos pos, int slot) {
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(slot == ToyBasketBlockEntity.BALL ? 0.25 : 0.75, 0.4, 0.5),
                Direction.UP, pos, false);
        owner.gameMode.useItemOn(owner, h.getLevel(), owner.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    private static FrenchieEntity furnitureDog(GameTestHelper h, ServerPlayer owner, Block furniture) {
        for (int x = 3; x <= 7; x++) {
            for (int z = 3; z <= 7; z++) {
                if (x == 3 || x == 7 || z == 3 || z == 7) h.setBlock(new BlockPos(x, 1, z), Blocks.OAK_FENCE);
            }
        }
        owner.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(6, 1, 5))), 0, 0);
        h.setBlock(new BlockPos(4, 1, 4), furniture);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.setOrderedToSit(false);
        return dog;
    }

    static void leadOnFence(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 2.5, 5.5);
        var dog = dog(h, owner);
        var fence = new BlockPos(3, 1, 3);
        h.setBlock(fence, Blocks.OAK_FENCE);
        var hand = InteractionHand.MAIN_HAND;
        owner.setItemInHand(hand, new ItemStack(Items.LEAD));
        GameTestPlayers.interact(owner, dog, hand);
        h.assertTrue(dog.getLeashHolder() == owner, "Using a vanilla lead did not leash the Frenchie");
        var pos = h.absolutePos(fence);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        owner.gameMode.useItemOn(owner, h.getLevel(), owner.getMainHandItem(), hand, hit);
        h.assertTrue(dog.getLeashHolder() instanceof LeashFenceKnotEntity, "Fence did not take the lead");
        h.assertTrue(dog.petBed() == null && !dog.isStayingAtPetBed(), "An ordinary fence created a bed order");
        h.setBlock(fence, Blocks.AIR);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.getLeashHolder() == null,
                        "Removing the vanilla fence failed to release the Frenchie"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner))
                .thenSucceed();
    }

    static void jumpCourse(GameTestHelper h) {
        agilityCourse(h, false, new ItemStack(Items.BEEF, 3),
                FrenchieRegistry.AGILITY_HURDLE.get(), FrenchieRegistry.AGILITY_HOOP.get());
    }

    static void weaveAndRampCourse(GameTestHelper h) {
        agilityCourse(h, false, ItemStack.EMPTY, FrenchieRegistry.AGILITY_WEAVE.get(), FrenchieRegistry.AGILITY_RAMP.get());
    }

    static void tunnelCourse(GameTestHelper h) {
        agilityCourse(h, false, ItemStack.EMPTY, FrenchieRegistry.AGILITY_TUNNEL.get());
    }

    static void blockedCourse(GameTestHelper h) {
        agilityCourse(h, true, ItemStack.EMPTY, FrenchieRegistry.AGILITY_HURDLE.get());
    }

    static void thunderCourse(GameTestHelper h) {
        agilityCourse(h, false, ItemStack.EMPTY, true,
                FrenchieRegistry.AGILITY_HURDLE.get(), FrenchieRegistry.AGILITY_HOOP.get());
    }

    private static void agilityCourse(GameTestHelper h, boolean blocked, ItemStack food, Block... obstacles) {
        agilityCourse(h, blocked, food, false, obstacles);
    }

    private static void agilityCourse(GameTestHelper h, boolean blocked, ItemStack food, boolean thunder, Block... obstacles) {
        var owner = GameTestPlayers.connect(h);
        owner.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 1, 2))), 0, 0);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 1);
        dog.tame(owner);
        dog.setOrderedToSit(false);
        var level = h.getLevel();
        var first = h.absolutePos(new BlockPos(5, 1, 3));
        var baton = new ItemStack(FrenchieRegistry.AGILITY_BATON.get());
        for (int i = 0; i < obstacles.length; i++) {
            var position = first.south(4 * i);
            level.setBlock(position, obstacles[i].defaultBlockState()
                    .setValue(AgilityObstacleBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
            h.assertTrue(AgilityBatonItem.addObstacle(baton, level, position, i == 0), "Could not record obstacle");
        }
        if (blocked) for (int x = -1; x <= 1; x++) for (int y = 0; y <= 1; y++)
            level.setBlock(first.north().offset(x, y, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        owner.setItemInHand(InteractionHand.MAIN_HAND, baton);
        owner.setItemInHand(InteractionHand.OFF_HAND, food.copy());
        var sequence = h.startSequence();
        var courseTicked = new boolean[1];
        if (!food.isEmpty()) {
            // Keep the finish within temptation range during vanilla's post-interruption cooldown.
            dog.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
            sequence.thenWaitUntil(() -> h.assertTrue(isTempting(dog), "Frenchie never responded to the offhand beef"));
            h.onEachTick(() -> {
                if (courseTicked[0] && dog.agility().isActive()) {
                    h.assertTrue(!isTempting(dog), "Food temptation kept control during the agility course");
                    h.assertTrue(ItemStack.matches(owner.getOffhandItem(), food), "The offhand beef changed during the course");
                }
            });
        }
        sequence.thenExecute(() -> {
            GameTestPlayers.interact(owner, dog, InteractionHand.MAIN_HAND);
            h.assertTrue(dog.agility().isActive(), "Accepted course did not begin");
        });
        if (!food.isEmpty()) {
            sequence.thenExecuteAfter(4, () -> {
                h.assertTrue(dog.agility().isActive() && !isTempting(dog), "Agility did not take control from food temptation");
                courseTicked[0] = true;
            });
        }
        if (thunder) {
            sequence.thenWaitUntil(() -> h.assertTrue(dog.goalSelector.getAvailableGoals().stream()
                            .anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof AgilityGoal),
                    "The accepted agility goal has not started running"))
                    .thenExecute(() -> h.spawn(EntityType.LIGHTNING_BOLT, 1, 1, 9))
                    .thenWaitUntil(() -> h.assertTrue(dog.reactions().isFrightened(), "The dog did not hear the thunder"))
                    .thenExecute(() -> h.assertTrue(dog.agility().isActive(), "Thunder immediately canceled the active course"));
        }
        sequence.thenWaitUntil(() -> h.assertTrue(!dog.agility().isActive(), "Course did not finish or recover"))
                .thenExecute(() -> {
                    double exitZ = first.getZ() + 4 * (obstacles.length - 1) + 2.25;
                    if (blocked) h.assertTrue(dog.getZ() < first.getZ() + 1.5, "Blocked course advanced beyond its obstacle");
                    else h.assertTrue(dog.getZ() > exitZ, "Successful course did not reach the exit");
                    if (thunder) h.assertTrue(dog.reactions().isFrightened(), "The course only finished after thunder fear expired");
                    h.assertTrue(dog.canRespondToOwner(), "Agility run left the dog unavailable for ordinary orders");
                });
        if (!food.isEmpty()) {
            sequence.thenWaitUntil(() -> {
                        h.assertTrue(dog.distanceToSqr(owner) < 100, "The course exit left the owner out of temptation range");
                        h.assertTrue(isTempting(dog), "The same offhand beef did not tempt the dog after the course");
                    })
                    .thenExecute(() -> h.assertTrue(ItemStack.matches(owner.getOffhandItem(), food), "The offhand beef changed"));
        }
        sequence.thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
    }

    private static boolean isTempting(FrenchieEntity dog) {
        return dog.goalSelector.getAvailableGoals().stream()
                .anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof TemptGoal);
    }

    private static FrenchieEntity dog(GameTestHelper h, ServerPlayer owner) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 5);
        dog.tame(owner);
        dog.setOrderedToSit(false);
        return dog;
    }
}
