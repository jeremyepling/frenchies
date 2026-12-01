package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityBatonItem;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityObstacleBlock;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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

    static void petBedWake(GameTestHelper h, boolean overnight) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var nap = settleAtPetBed(h, owner, dog, overnight)
                .thenExecuteFor(20, () -> h.assertTrue(dog.isFrenchieSleeping(), "Dog woke before the nap could settle"));
        if (overnight) {
            nap.thenExecute(() -> {
                var level = h.getLevel();
                level.getServer().clockManager().setTotalTicks(level.dimensionType().defaultClock().orElseThrow(), 1000);
            }).thenExecuteAfter(15, () -> {
                h.assertTrue(!dog.isPlayerSleepTime(), "The clock change did not end the nighttime sleep window");
                h.assertTrue(!dog.isFrenchieSleeping(), "Dog stayed asleep at dawn");
            });
        } else {
            nap.thenWaitUntil(() -> h.assertTrue(!dog.isFrenchieSleeping(), "Daytime nap never ended"));
        }
        nap.thenExecuteFor(15, () -> h.assertTrue(!dog.isFrenchieSleeping() && dog.petBed() != null,
                        "Dog fell asleep again or lost its assigned bed after waking"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner))
                .thenSucceed();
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
        settleAtPetBed(h, owner, dog, false)
                .thenExecute(() -> {
                    owner.setItemInHand(hand, toy.copy());
                    owner.setXRot(45);
                    owner.setShiftKeyDown(true);
                    owner.gameMode.useItem(owner, owner.level(), owner.getMainHandItem(), hand);
                    owner.setShiftKeyDown(false);
                    var loose = h.getLevel().getEntitiesOfClass(ItemEntity.class, yard, item -> item.getItem().is(toy.getItem()));
                    h.assertTrue(owner.getInventory().isEmpty() && dog.getOffhandItem().isEmpty()
                                    && loose.size() == 1 && ItemStack.matches(loose.getFirst().getItem(), toy),
                            "The crouch throw should move the one named toy from the owner's hand to the ground");
                    thrown[0] = loose.getFirst();
                    h.assertTrue(dog.toyPlay().hasJob(), "The owner's throw did not reach the dog in its bed nap");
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

    private static GameTestSequence settleAtPetBed(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog, boolean overnight) {
        var pos = new BlockPos(6, 1, 5);
        h.setBlock(pos, FrenchieRegistry.DOG_BED.get());
        return h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.isPlayerSleepTime() == overnight,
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
        owner.getInventory().add(new ItemStack(Items.BONE));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.BASKET_CARRY,
                        "Frenchie did not carry the basket toy"))
                .thenExecute(() -> {
                    h.assertTrue(dog.getMouthItem().is(FrenchieRegistry.SQUEAKY_TOY.get()), "Basket prop was not shown in the mouth");
                    h.assertTrue(dog.getOffhandItem().isEmpty(), "Basket prop was moved into real offhand custody");
                    h.assertTrue(owner.getInventory().countItem(Items.BONE) == 1, "Basket visit changed owner inventory");
                }).thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.BASKET_WAIT && dog.getMouthItem().isEmpty(),
                        "Frenchie did not put away the toy and look back"))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.NONE, "Toy basket visit did not end"))
                .thenExecute(() -> h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, dog.getBoundingBox().inflate(6),
                        item -> item.getItem().is(FrenchieRegistry.SQUEAKY_TOY.get())).isEmpty(),
                        "The decorative basket toy became a collectible item"))
                .thenSucceed();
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

    static void tetherOwnerRelease(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        owner.snapTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 1, 5))), 0, 0);
        var dog = dog(h, owner);
        var post = h.absolutePos(new BlockPos(3, 1, 3));
        h.getLevel().setBlock(post, FrenchieRegistry.TETHER_POST.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        dog.setLeashedTo(owner, true);
        var hit = new BlockHitResult(Vec3.atCenterOf(post), Direction.UP, post, false);
        owner.gameMode.useItemOn(owner, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(dog.getLeashHolder() instanceof LeashFenceKnotEntity, "Lead interaction did not transfer dog to tether post");
        h.assertTrue(!dog.canRespondToOwner(), "Tethered dog remained command-responsive");
        h.startSequence().thenExecuteAfter(55, () -> {
            h.assertTrue(dog.isTetheredToPost() && dog.getHomePosition().equals(post) && dog.distanceToSqr(Vec3.atCenterOf(post)) < 36,
                    "Tethered dog left its post or lost the vanilla leash radius");
            dog.sitDown();
            h.assertTrue(dog.isOrderedToSit() && dog.isTetheredToPost(), "Sit order released the tether");
            dog.cancelForWhistle();
            h.assertTrue(dog.getLeashHolder() == null && !dog.isOrderedToSit() && dog.respondingToWhistle(),
                    "Whistle did not release the tether and interrupt the sit order");
        }).thenSucceed();
    }

    static void jumpCourse(GameTestHelper h) {
        agilityCourse(h, false, FrenchieRegistry.AGILITY_HURDLE.get(), FrenchieRegistry.AGILITY_HOOP.get());
    }

    static void weaveAndRampCourse(GameTestHelper h) {
        agilityCourse(h, false, FrenchieRegistry.AGILITY_WEAVE.get(), FrenchieRegistry.AGILITY_RAMP.get());
    }

    static void tunnelCourse(GameTestHelper h) {
        agilityCourse(h, false, FrenchieRegistry.AGILITY_TUNNEL.get());
    }

    static void blockedCourse(GameTestHelper h) {
        agilityCourse(h, true, FrenchieRegistry.AGILITY_HURDLE.get());
    }

    private static void agilityCourse(GameTestHelper h, boolean blocked, Block... obstacles) {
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
        FrenchieRegistry.AGILITY_BATON.get().useOnDog(owner, baton, dog);
        h.assertTrue(dog.agility().isActive(), "Accepted course did not begin");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(!dog.agility().isActive(), "Course did not finish or recover"))
                .thenExecute(() -> {
                    double exitZ = first.getZ() + 4 * (obstacles.length - 1) + 2.25;
                    if (blocked) h.assertTrue(dog.getZ() < first.getZ() + 1.5, "Blocked course advanced beyond its obstacle");
                    else h.assertTrue(dog.getZ() > exitZ, "Successful course did not reach the exit");
                    h.assertTrue(dog.canRespondToOwner(), "Agility run left the dog unavailable for ordinary orders");
                })
                .thenSucceed();
    }

    private static FrenchieEntity dog(GameTestHelper h, ServerPlayer owner) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 5);
        dog.tame(owner);
        dog.setOrderedToSit(false);
        return dog;
    }
}
