package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.play.PlayStages;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class CompanionSnowTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void fetch(GameTestHelper h, boolean reclaim) {
        for (var pos : BlockPos.betweenClosed(1, 1, 1, 9, 1, 8)) {
            h.setBlock(pos, Blocks.SNOW);
        }
        var owner = CompanionTravelTests.player(h, 1.5, 4.5);
        owner.snapTo(owner.position(), -90, 0);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 7);
        dog.tame(owner);
        dog.standUp();
        var toy = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), "Snow squeaker");
        owner.setItemInHand(HAND, toy.copy());
        var yard = new AABB(h.absoluteVec(Vec3.ZERO), h.absoluteVec(new Vec3(10, 7, 10)));
        var loose = new ItemEntity[1];
        var plowStart = new Vec3[1];
        var sequence = ToyThrowTests.charge(h.startSequence(), h, owner, HAND, toy, 4)
                .thenExecute(() -> {
                    ToyThrowTests.launchedToy(h, yard, toy);
                    h.assertTrue(owner.getInventory().isEmpty() && dog.getOffhandItem().isEmpty(),
                            "Airborne toy also remained with the dog or owner");
                })
                .thenWaitUntil(() -> loose[0] = ToyThrowTests.landedToy(h, yard, toy))
                .thenExecute(() -> h.assertTrue(h.getLevel().getBlockState(loose[0].blockPosition()).is(Blocks.SNOW)
                                && dog.toyPlay().hasJob(),
                        "Thrown toy did not land on a shallow snow layer and start fetch"))
                .thenWaitUntil(() -> h.assertTrue(dog.weatherStage() == PlayStages.Weather.SNOW_DIVE,
                        "Dog did not dive for the loose toy; " + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> {
                    h.assertTrue(ToyThrowTests.landedToy(h, yard, toy) == loose[0] && dog.getOffhandItem().isEmpty()
                                    && owner.getInventory().isEmpty() && dog.toyPlay().hasJob(),
                            "The diving dog must still be fetching the original loose toy");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.weatherStage() == PlayStages.Weather.SNOW_PLOW,
                        "Dive never progressed to plowing before pickup"))
                .thenExecute(() -> {
                    plowStart[0] = dog.position();
                    h.assertTrue(ToyThrowTests.landedToy(h, yard, toy) == loose[0]
                                && dog.getOffhandItem().isEmpty() && owner.getInventory().isEmpty(),
                            "Toy left the ground before the plow");
                });
        if (reclaim) {
            sequence.thenExecute(() -> {
                        owner.snapTo(loose[0].position(), 0, 0);
                        // Exercise player pickup at this exact interruption boundary.
                        loose[0].setPickUpDelay(0);
                        loose[0].playerTouch(owner);
                        h.assertTrue(loose[0].isRemoved() && ItemStack.matches(owner.getMainHandItem(), toy),
                                "Owner could not reclaim the original loose toy");
                    })
                    .thenWaitUntil(() -> h.assertTrue(!dog.toyPlay().hasJob()
                                    && dog.weatherStage() == PlayStages.Weather.NONE,
                            "Dog kept plowing for the reclaimed toy"))
                    .thenExecuteFor(30, () -> h.assertTrue(dog.getOffhandItem().isEmpty(),
                            "Interrupted fetch gave the dog a copy of the reclaimed toy"));
        } else {
            sequence.thenWaitUntil(() -> h.assertTrue(dog.weatherStage() == PlayStages.Weather.SNOW_PLOW
                                    && dog.position().subtract(plowStart[0]).horizontalDistanceSqr() > 0.04
                                    && loose[0].isAlive() && dog.getOffhandItem().isEmpty(),
                            "Dog did not plow forward through snow while the original toy was loose"))
                    .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getOffhandItem(), toy),
                            "Dog never picked up the named toy after plowing"))
                    .thenExecute(() -> h.assertTrue(loose[0].isRemoved() && owner.getInventory().isEmpty()
                                    && dog.distanceToSqr(owner) > 1.8 * 1.8,
                            "Dog did not advance through snow and pick up the loose toy away from its owner"))
                    .thenWaitUntil(() -> h.assertTrue(dog.distanceToSqr(owner) <= 1.8 * 1.8
                                    && ItemStack.matches(dog.getOffhandItem(), toy),
                            "Dog did not carry the toy back to the stationary owner"))
                    .thenExecute(() -> GameTestPlayers.interact(owner, dog, HAND));
        }
        sequence.thenExecute(() -> {
            h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy)
                            && owner.getInventory().countItem(toy.getItem()) == 1 && dog.getOffhandItem().isEmpty()
                            && h.getLevel().getEntitiesOfClass(ItemEntity.class, yard,
                            item -> item.getItem().is(toy.getItem())).isEmpty(),
                    "Exactly one unchanged named toy should end up with the owner");
            CompanionTravelTests.disconnect(owner);
        }).thenSucceed();
    }

    static void powderWalk(GameTestHelper h) {
        for (var pos : BlockPos.betweenClosed(1, 1, 3, 9, 1, 7)) {
            h.setBlock(pos, pos.getX() >= 3 && pos.getX() <= 7 ? Blocks.POWDER_SNOW : Blocks.STONE);
        }
        for (int z : new int[]{3, 7}) {
            for (var pos : BlockPos.betweenClosed(1, 2, z, 9, 4, z)) h.setBlock(pos, Blocks.STONE);
        }
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 1, 2, 5);
        // Give the real navigator a single destination without competing wander or play goals.
        dog.goalSelector.removeAllGoals(goal -> true);
        var destination = h.absoluteVec(new Vec3(8.5, 2, 5.5));
        var previous = new Vec3[]{dog.position()};
        h.onEachTick(() -> {
            h.assertTrue(dog.getY() >= destination.y - 0.02 && dog.getTicksFrozen() == 0 && !dog.isInPowderSnow,
                    "Dog sank into powder snow or began freezing at " + h.relativeVec(dog.position()));
            h.assertTrue(dog.distanceToSqr(previous[0]) < 2.25, "Dog teleported across the powder snow");
            previous[0] = dog.position();
        });
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Dog did not settle on the starting bank"))
                .thenExecute(() -> {
                    // The default one-block arrival radius includes the last square of powder.
                    var path = dog.getNavigation().createPath(BlockPos.containing(destination), 0);
                    h.assertTrue(dog.getNavigation().moveTo(path, 1), "Navigator rejected the powder-snow crossing");
                })
                .thenWaitUntil(() -> {
                    var pos = h.relativeVec(dog.position());
                    h.assertTrue(pos.x >= 4 && pos.x <= 6 && pos.z > 4 && pos.z < 7 && dog.onGround()
                                    && h.getLevel().getBlockState(dog.blockPosition().below()).is(Blocks.POWDER_SNOW),
                            "Dog did not walk on the surface in the middle of the powder-snow crossing");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.distanceToSqr(destination) < 1 && dog.onGround()
                                && h.getLevel().getBlockState(dog.blockPosition().below()).is(Blocks.STONE),
                        "Dog did not reach the opposite bank via its own navigation")).thenSucceed();
    }

    static void sitOnPowder(GameTestHelper h) {
        var floor = BlockPos.betweenClosed(3, 1, 3, 8, 1, 8);
        for (var pos : floor) h.setBlock(pos, Blocks.STONE);
        var owner = CompanionTravelTests.player(h, 2.5, 5.5);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 2, 5);
        dog.tame(owner);
        dog.standUp();
        var id = dog.getUUID();
        var level = h.getLevel();
        Vec3[] seat = new Vec3[1];
        BlockPos[] support = new BlockPos[1];
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie did not settle on the stone control"))
                .thenExecute(() -> {
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(dog.isOrderedToSit(), "The owner's empty-hand interaction did not order Sit");
                    seat[0] = dog.position();
                    support[0] = BlockPos.containing(seat[0].add(0, -0.25, 0));
                    for (var pos : floor) h.setBlock(pos, Blocks.POWDER_SNOW);
                }).thenExecuteAfter(4, () -> h.assertTrue(dog.onGround(),
                        "Frenchie did not regain footing after the floor swap: " + h.relativeVec(dog.position())))
                .thenExecuteFor(50, () -> {
                    h.assertTrue(dog.isOrderedToSit() && dog.dangerReaction().name().equals("NONE"),
                            "Standing on powder snow triggered an escape and interrupted Sit");
                    h.assertTrue(level.getEntity(id) == dog, "The powder snow triggered an emergency return");
                    h.assertTrue(level.getBlockState(support[0]).is(Blocks.POWDER_SNOW),
                            "The seat's original footing did not change to powder snow");
                    h.assertTrue(dog.onGround() && dog.position().distanceToSqr(seat[0]) < 0.01,
                            "The Frenchie left its powder snow seat: onGround=" + dog.onGround()
                                    + ", initial=" + h.relativeVec(seat[0]) + ", current=" + h.relativeVec(dog.position()));
                }).thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
    }
}
