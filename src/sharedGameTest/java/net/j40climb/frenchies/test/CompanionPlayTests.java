package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.item.SqueakyToyItem;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;

import static net.j40climb.frenchies.test.CompanionTravelTests.disconnect;
import static net.j40climb.frenchies.test.CompanionTravelTests.player;

final class CompanionPlayTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void fetchReady(GameTestHelper h) {
        var owner = player(h, 5.5, 3.5);
        owner.setOnGround(true);
        var dog = CompanionTravelTests.dog(h, owner);
        dog.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        var start = dog.position();
        var across = new DoubleSummaryStatistics();
        var forward = new DoubleSummaryStatistics();
        var toy = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), "Offhand squeaker");
        var offhand = InteractionHand.OFF_HAND;
        long[] secondRear = new long[1];
        owner.setItemInHand(offhand, new ItemStack(Items.COOKED_BEEF));
        var anticipation = h.startSequence()
                .thenExecuteAfter(12, () -> owner.setItemInHand(HAND, toy.copy()))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.FETCH_RUN
                                && dog.position().distanceToSqr(start) > 0.25,
                        "Equipping the main-hand toy with a treat in the other hand did not start the run; " + playState(h, dog)))
                .thenWaitUntil(() -> {
                    // Glance toward the dog as it crosses to the first side of the lap.
                    Vec3 offset = dog.position().subtract(owner.position());
                    across.accept(offset.x);
                    if (owner.getYRot() == 0 && Math.abs(offset.x) > 0.6) {
                        owner.setYRot(offset.x > 0 ? -20 : 20);
                    }
                    forward.accept(offset.dot(owner.getLookAngle()));
                    h.assertTrue(dog.playPose() == PlayPose.FETCH_REAR, "First rear pose was missing");
                })
                .thenExecute(() -> {
                    h.assertTrue(forward.getMin() > dog.getBbWidth() / 2, "Circle crossed behind the owner: " + forward);
                    h.assertTrue(across.getMin() < -0.6 && across.getMax() > 0.6
                                    && forward.getMax() - forward.getMin() > 1.2,
                            "Expected a loop on both sides in front of the owner, across=" + across + ", forward=" + forward);
                    owner.setYRot(0);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() != PlayPose.FETCH_REAR, "First rear pose never ended"))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.FETCH_REAR, "Second rear pose was missing"))
                .thenExecute(() -> secondRear[0] = h.getLevel().getGameTime())
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.FETCH_READY, "Dog did not settle after rearing"))
                .thenWaitUntil(() -> h.assertTrue(readyInFront(owner.position(), dog, owner.getLookAngle()),
                        "Ready dog did not settle in front, facing the owner; " + playState(h, dog)))
                .thenExecute(() -> h.assertTrue(h.getLevel().getGameTime() - secondRear[0] <= 65,
                        "After the second bounce the dog took over three seconds to settle in front in a clear yard"))
                .thenExecuteFor(35, () -> h.assertTrue(dog.playPose() == PlayPose.FETCH_READY
                                && readyInFront(owner.position(), dog, owner.getLookAngle())
                                && dog.getOffhandItem().isEmpty(),
                        "Ready dog moved out of position or took the equipped toy"))
                .thenExecute(() -> owner.setItemInHand(HAND, ItemStack.EMPTY))
                .thenWaitUntil(() -> h.assertTrue(!dog.playPose().isFetchAnticipation(), "Putting away the toy did not clear the ready pose"))
                .thenExecuteFor(8, () -> h.assertTrue(!dog.playPose().isFetchAnticipation(), "Anticipation restarted with empty hands"))
                .thenExecute(() -> owner.setItemInHand(offhand, toy.copy()))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.FETCH_RUN,
                        "Equipping the offhand toy did not start the run; " + playState(h, dog)))
                .thenExecute(() -> owner.setXRot(35));
        ToyThrowTests.charge(anticipation, h, owner, offhand, toy, 4)
                .thenExecute(() -> h.assertTrue(!dog.toyPlay().hasJob(), "Dog began fetching an airborne toy"))
                .thenWaitUntil(() -> {
                    ToyThrowTests.landedToy(h, owner.getBoundingBox().inflate(6), toy);
                    h.assertTrue(dog.toyPlay().hasJob(), "Landed offhand throw did not start a fetch");
                })
                .thenWaitUntil(() -> h.assertTrue(!dog.playPose().isFetchAnticipation(),
                        "Fetch did not interrupt the equip animation"))
                .thenExecuteFor(10, () -> h.assertTrue(!dog.playPose().isFetchAnticipation(),
                        "Fetch resumed the equip animation after the throw"))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getOffhandItem(), toy), "Dog missed the early throw"))
                .thenExecute(() -> disconnect(owner))
                .thenSucceed();
    }

    static void frontBlocked(GameTestHelper h) {
        var owner = player(h, 3.5, 5.5);
        owner.setYRot(-90);
        owner.setOnGround(true);
        // Only a straight approach is safe. The dog can still face the toy between the walls.
        for (int z : new int[]{4, 6}) {
            for (var wall : BlockPos.betweenClosed(3, 1, z, 9, 2, z)) h.setBlock(wall, Blocks.STONE);
        }
        var dog = CompanionTravelTests.dog(h, owner);
        var health = dog.getHealth();
        owner.setItemInHand(HAND, new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.playPose() == PlayPose.FETCH_READY
                        && readyInFront(owner.position(), dog, owner.getLookAngle()),
                "Blocked circle did not fall back to waiting in front; " + playState(h, dog)))
                .thenExecuteFor(20, () -> h.assertTrue(dog.playPose() == PlayPose.FETCH_READY
                                && dog.getHealth() == health && dog.onGround() && dog.getOffhandItem().isEmpty(),
                        "Dog failed to wait safely in the narrow lane"))
                .thenExecute(() -> disconnect(owner))
                .thenSucceed();
    }

    private static boolean readyInFront(Vec3 owner, FrenchieEntity dog, Vec3 forward) {
        Vec3 offset = dog.position().subtract(owner).multiply(1, 0, 1);
        Vec3 dogFacing = Vec3.directionFromRotation(0, dog.getYHeadRot());
        return offset.horizontalDistanceSqr() >= 1.75 * 1.75 && offset.horizontalDistanceSqr() <= 3.35 * 3.35
                && offset.normalize().dot(forward) >= 0.6 && offset.normalize().dot(dogFacing) <= -0.7;
    }

    static String playState(GameTestHelper h, FrenchieEntity dog) {
        var owner = dog.getOwner();
        var goals = dog.goalSelector.getAvailableGoals().stream().filter(goal -> goal.isRunning())
                .map(goal -> goal.getGoal().getClass().getSimpleName()).toList();
        var neighbors = dog.level().getEntities(dog, dog.getBoundingBox().inflate(8)).stream()
                .map(entity -> entity.getType().toShortString() + "@" + h.relativePos(entity.blockPosition())).toList();
        return "pose=" + dog.playPose() + ", dog=" + h.relativeVec(dog.position()) + ", ticks=" + dog.tickCount
                + ", owner=" + (owner == null ? "-" : h.relativeVec(owner.position()))
                + ", ground=" + dog.onGround() + ", asleep=" + dog.isFrenchieSleeping()
                + ", sit=" + dog.isOrderedToSit() + ", warned=" + dog.isWarningFlash()
                + ", goals=" + goals + ", nearby=" + neighbors;
    }

    static void audience(GameTestHelper h) {
        var owner = player(h, 5.5, 5.5);
        var listeners = new ArrayList<FrenchieEntity>();
        for (int x = 3; x <= 7; x++) {
            var listener = h.spawn(FrenchieRegistry.FRENCHIE.get(), x, 1, 6);
            listener.tame(owner);
            listener.standUp();
            listeners.add(listener);
        }
        var puppy = listeners.get(2);
        puppy.setAge(-24000);
        var seated = listeners.getLast();
        seated.sitDown();
        var toy = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), "Audience squeaker");
        owner.setItemInHand(HAND, toy.copy());
        ToyThrowTests.beginCharge(h, owner, HAND, toy);
        owner.releaseUsingItem();
        h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy) && owner.getCooldowns().isOnCooldown(toy),
                "Tapping should squeak, retain the named toy and start its cooldown");
        h.assertTrue(puppy.toyEarLift(0) > 0 && seated.toyEarLift(0) == 0
                        && listeners.stream().noneMatch(dog -> dog.toyPlay().watching(owner)),
                "First squeak should perk the puppy's ears and respect the sitting order");
        // GameTest's EmbeddedChannel is outside the server network tick loop. In a real
        // connection ServerGamePacketListenerImpl calls player.doTick(), advancing item cooldowns.
        h.startSequence().thenExecuteFor(20, owner.getCooldowns()::tick).thenExecute(() -> {
            h.assertTrue(!owner.getCooldowns().isOnCooldown(owner.getMainHandItem()), "Second squeak is still on cooldown");
            ToyThrowTests.beginCharge(h, owner, HAND, toy);
            for (int i = 0; i < 3; i++) owner.doTick();
            owner.releaseUsingItem();
            h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy) && owner.getInventory().countItem(toy.getItem()) == 1,
                    "Releasing at three ticks should still keep the only named toy in hand");
            long count = listeners.stream().filter(dog -> dog.toyPlay().watching(owner)).count();
            h.assertTrue(count == 3 && !seated.toyPlay().watching(owner),
                    "Expected three available audience members, found " + count);
        }).thenExecuteAfter(80, () -> {
            SqueakyToyItem.squeak(h.getLevel(), puppy);
        }).thenExecuteAfter(18, () -> {
            SqueakyToyItem.squeak(h.getLevel(), puppy);
            h.assertTrue(listeners.stream().noneMatch(dog -> dog.toyPlay().watching(puppy)),
                    "A dog's own squeaks recruited another audience");
            disconnect(owner);
        }).thenSucceed();
    }
}
