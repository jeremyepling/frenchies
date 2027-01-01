package net.j40climb.frenchies.test;

//? if >=26.3 {
/*import net.minecraft.world.phys.Vec3;
*///?}
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryGoal;
import net.j40climb.frenchies.common.entity.frenchie.recall.RosterAssertions;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;

import java.util.concurrent.atomic.AtomicInteger;

final class FrenchieRecallGameTests {
    static void recallParkedDog(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        var stranger = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 3);
        var id = dog.getUUID();
        dog.tame(owner);
        dog.sitDown();
        owner.getInventory().clearContent();
        owner.snapTo(dog.position().add(1, 0, 0), 0, 0);
        owner.setRespawnPosition(null, false);
        command(owner, "home");
        h.assertTrue(!dog.hasCompanionJob() && dog.isOrderedToSit(), "Missing bed must preserve the sit order");

        var bed = ChunkPos.containing(dog.blockPosition().west(640)).getMiddleBlockPosition(dog.getBlockY() + 12);
        var remote = ChunkPos.containing(bed);
        FrenchieDeliveryGameTests.prepareRemoteBed(h, bed);
        //? if >=26.1 {
        owner.setRespawnPosition(new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(level.dimension(), bed, 0, 0), false), false);
        //?} else {
        /*owner.setRespawnPosition(level.dimension(), bed, 0, false, false);
        *///?}
        var pacer = new GameTestPacer();
        class Recall implements GameTestListener {
            FrenchieEntity parked;
            Runnable stopWatching = () -> {};
            final AtomicInteger joins = new AtomicInteger();
            int strangerResult = -1;
            int ownerResult = -1;

            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { stopWatching.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) {
                stopWatching.run();
                var live = level.getEntity(id);
                com.mojang.logging.LogUtils.getLogger().error(
                        "frenchie_home_recall bed={} loaded={} ticking={} dog={} parkedRemoval={} joins={} "
                                + "strangerResult={} ownerResult={} owner={} empty={} live={} {}",
                        bed, level.hasChunkAt(bed), CourierTrips.entitiesReady(level, remote), id,
                        parked == null ? null : parked.getRemovalReason(), joins.get(), strangerResult, ownerResult,
                        owner.position(), owner.getInventory().isEmpty(), live, RosterAssertions.describe(level, id));
            }
        }
        var recall = new Recall();
        h.testInfo.addListener(recall);
        command(owner, "home");
        h.assertTrue(dog.isGoingHome() && !dog.isDelivering(), "Send home required a parcel");
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) == null, "Dog never departed"))
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity parked
                                && parked.isGoingHome() && parked.isOrderedToSit()
                                //? if <26.3 {
                                && parked.position().distanceToSqr(bed.getBottomCenter()) < 16,
                                //?} else {
                                /*&& parked.position().distanceToSqr(Vec3.atBottomCenterOf(bed)) < 16,
                                *///?}
                        "Dog did not park beside the owner's bed"))
                .thenExecute(() -> recall.parked = (FrenchieEntity) level.getEntity(id))
                .thenWaitUntil(() -> h.assertTrue(!level.hasChunkAt(bed) && level.getEntity(id) == null
                                && recall.parked.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK,
                        "Waiting dog did not unload with its bed"))
                .thenExecute(() -> {
                    // Observe only. A fixture ticket or a chunk fetch would hide a broken recall request.
                    recall.stopWatching = KennelReload.watch(level, remote, id, recall.joins::incrementAndGet);
                    h.assertTrue(DeliveryGoal.available(stranger) && !stranger.getUUID().equals(owner.getUUID())
                                    && level.getServer().getPlayerList().getPlayer(stranger.getUUID()) == stranger,
                            "Invalid recall visitor");
                    recall.strangerResult = command(stranger, "recall");
                    h.assertTrue(recall.strangerResult == 0, "Another player queued a recall");
                })
                .thenExecuteFor(30, () -> h.assertTrue(!level.hasChunkAt(bed) && level.getEntity(id) == null
                                && recall.joins.get() == 0, "Another player recalled the dog"))
                .thenExecute(() -> {
                    h.assertTrue(!level.hasChunkAt(bed) && level.getEntity(id) == null && recall.joins.get() == 0,
                            "Bed reloaded before the owner's recall");
                    recall.ownerResult = command(owner, "recall");
                    h.assertTrue(recall.ownerResult == 1, "The owner could not queue the unloaded dog's recall");
                    command(owner, "recall");
                })
                .thenWaitUntil(() -> {
                    if (recall.joins.get() == 0) pacer.yieldToWorkers();
                    h.assertTrue(recall.joins.get() == 1, "Recall did not reload the original dog at its bed");
                })
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity back
                                && back.isOwnedBy(owner) && !back.hasCompanionJob() && !back.isOrderedToSit()
                                && back.distanceToSqr(owner) < 36 && owner.getInventory().isEmpty(),
                        "Recall did not return the original empty dog from its unloaded bed"))
                .thenExecuteAfter(10, () -> {
                    h.assertTrue(recall.joins.get() == 1 && level.getEntity(id) instanceof FrenchieEntity back
                                    && back.isOwnedBy(owner) && !back.hasCompanionJob() && !back.isOrderedToSit()
                                    && back.distanceToSqr(owner) < 36 && owner.getInventory().isEmpty()
                                    && level.getEntities(FrenchieRegistry.FRENCHIE.get(), d -> d.isOwnedBy(owner)).size() == 1,
                            "Duplicate recall changed or duplicated the returned dog");
                    level.getServer().getPlayerList().remove(owner);
                    level.getServer().getPlayerList().remove(stranger);
                }).thenSucceed();
    }

    static void sendUsingBed(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        try {
            var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
            dog.tame(owner);
            dog.sitDown();
            var bed = dog.blockPosition().east(2);
            var state = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
            level.setBlock(bed.west(), state.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
            level.setBlock(bed, state.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
            //? if >=26.1 {
            owner.setRespawnPosition(new ServerPlayer.RespawnConfig(
                    LevelData.RespawnData.of(level.dimension(), bed, 0, 0), false), false);
            //?} else {
            /*owner.setRespawnPosition(level.dimension(), bed, 0, false, false);
            *///?}
            owner.snapTo(dog.position().add(1, 0, -1), 0, 0);
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            owner.setShiftKeyDown(true);
            //? if <26.3 {
            var hit = new BlockHitResult(bed.west().getCenter(), Direction.UP, bed.west(), false);
            //?} else {
            /*var hit = new BlockHitResult(Vec3.atCenterOf(bed.west()), Direction.UP, bed.west(), false);
            *///?}
            owner.gameMode.useItemOn(owner, level, owner.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            h.assertTrue(dog.isGoingHome() && !dog.isDelivering() && !owner.isSleeping(),
                    "Sneak-use on the foot of the owner's bed did not send the unladen Frenchie home");
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(owner);
        }
    }

    private static int command(ServerPlayer owner, String order) {
        int[] result = {-1};
        var source = owner.createCommandSourceStack().withCallback((success, value) -> result[0] = success ? value : -1);
        owner.level().getServer().getCommands().performPrefixedCommand(source, "frenchie " + order);
        return result[0];
    }
}
