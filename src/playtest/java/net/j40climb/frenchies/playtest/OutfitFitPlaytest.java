package net.j40climb.frenchies.playtest;

import com.mojang.logging.LogUtils;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfitPreview;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.function.Supplier;

/** Matched views of the production outfit layers on both loaders. */
final class OutfitFitPlaytest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final BlockPos MARK = new BlockPos(0, 235, 0);
    private static final BlockPos OBSERVER = MARK.offset(5, 0, 5);
    private static final Vec3 SCARF_CAMERA = new Vec3(0, 0.08, 0.98);
    private static final Vec3 HAT_CAMERA = new Vec3(0.84, 0.59, 1.06);

    static void steps(Playtest test) {
        int[] id = new int[1];
        test.server("Teleport the observer to the portrait perch in clear noon light", player -> {
            var level = PlaytestLevel.of(player).getServer().overworld();
            level.setBlockAndUpdate(OBSERVER.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            level.setBlockAndUpdate(MARK.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            AdventureOutfitPlaytest.teleport(player, level, OBSERVER);
            AdventureOutfitPlaytest.prepareObserver(player);
            level.getServer().setWeatherParameters(6000, 0, false, false);
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level), "time set noon");
        });
        test.awaitClient("Confirm the observer and both support blocks reached the client", mc ->
                mc.player.blockPosition().equals(OBSERVER)
                        && mc.level.getBlockState(OBSERVER.below()).is(Blocks.SMOOTH_STONE)
                        && mc.level.getBlockState(MARK.below()).is(Blocks.SMOOTH_STONE));
        test.awaitServer("Spawn the standing fawn once the observer tracks the perch", player -> {
            //? if >=26.3 {
            /*var level = PlaytestLevel.of(player);
            var chunk = net.minecraft.world.level.ChunkPos.containing(MARK);
            if (!level.areEntitiesActuallyLoadedAndTicking(chunk) || !level.isPositionEntityTicking(MARK)
                    || !player.connection.hasClientLoaded()
                    || !level.getChunkSource().chunkMap.isChunkTracked(player, chunk.x(), chunk.z())) return false;
            *///?}
            var dog = AdventureOutfitPlaytest.spawn(player, MARK);
            dog.setAge(0);
            dog.setVariant(FrenchieVariant.FAWN);
            dog.setNoAi(true);
            dog.yBodyRot = 0;
            dog.setYHeadRot(0);
            id[0] = dog.getId();
            return true;
        });
        test.awaitClient("Track the standing fawn at the perch", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.getVariant() == FrenchieVariant.FAWN
                        && dog.getPose() == Pose.STANDING && dog.blockPosition().equals(MARK));
        test.server("Ask the tracked Frenchie to sit",
                player -> ((FrenchieEntity) PlaytestLevel.of(player).getEntity(id[0])).sitDown());
        test.awaitClient("Observe the tracked Frenchie enter its seated pose", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.isSitting());
        awaitSettledPose(test, id, Pose.SITTING, 35);
        test.client("Set the field of view for the portraits", mc -> mc.options.fov().set(49));
        portrait(test, id, "winter-seated-low-front", AdventureOutfit.WINTER, true, false, () -> ItemStack.EMPTY);
        portrait(test, id, "aviator-seated-low-front", AdventureOutfit.AVIATOR, true, false, () -> ItemStack.EMPTY);

        test.server("Have the same Frenchie stand for the headwear portraits",
                player -> ((FrenchieEntity) PlaytestLevel.of(player).getEntity(id[0])).standUp());
        awaitSettledPose(test, id, Pose.STANDING, 25);
        portrait(test, id, "engineer-front-quarter", AdventureOutfit.NONE, false, true, () -> ItemStack.EMPTY);
        portrait(test, id, "miner-front-quarter", AdventureOutfit.MINING, false, false, () -> ItemStack.EMPTY);
        // The client queues these steps before a world has bound its item components.
        portrait(test, id, "courier-front-quarter", AdventureOutfit.NONE, false, false, CourierParcel::parcel);
        test.client("Clear the outfit and parcel previews", mc -> {
            if (mc.level.getEntity(id[0]) instanceof FrenchieEntity dog) {
                AdventureOutfitPreview.apply(dog, AdventureOutfit.NONE);
                dog.syncParcel(ItemStack.EMPTY);
            }
        });
        AdventureOutfitPlaytest.restoreCamera(test);
    }

    private static void awaitSettledPose(Playtest test, int[] id, Pose pose, int ticks) {
        int[] attempts = new int[1];
        test.awaitClient("Wait for the fawn's " + pose + " animation to settle", mc -> {
            var entity = mc.level.getEntity(id[0]);
            var dog = entity instanceof FrenchieEntity frenchie ? frenchie : null;
            boolean seated = pose == Pose.SITTING;
            if (dog != null && dog.getPose() == pose && dog.getPoseTime() >= ticks && dog.blockPosition().equals(MARK)
                    && dog.sitPoseAnimationState.isStarted() == seated && !dog.sitToStandAnimationState.isStarted()) {
                return true;
            }
            if (++attempts[0] % 100 == 0) {
                if (dog == null) {
                    LOG.info("Waiting for outfit fit pose {}. Client has no Frenchie for entity {} at observer {}",
                            pose, id[0], mc.player.position());
                } else {
                    LOG.info("Waiting for outfit fit pose {}. Client sees {} at {} after {} pose ticks and {} entity ticks, "
                                    + "sitting animation {}, stand-up animation {}",
                            pose, dog.getPose(), dog.position(), dog.getPoseTime(), dog.tickCount,
                            dog.sitPoseAnimationState.isStarted(), dog.sitToStandAnimationState.isStarted());
                }
            }
            return false;
        });
    }

    private static void portrait(Playtest test, int[] id, String name, AdventureOutfit outfit,
                                 boolean seated, boolean engineer, Supplier<ItemStack> parcelSupplier) {
        test.client("Set the portrait inputs for " + name, mc -> {
            var dog = (FrenchieEntity) mc.level.getEntity(id[0]);
            AdventureOutfitPreview.apply(dog, outfit);
            dog.syncLogistics(engineer, false, ItemStack.EMPTY);
            dog.syncParcel(parcelSupplier.get());
            var feet = dog.position();
            var eye = feet.add(seated ? SCARF_CAMERA : HAT_CAMERA);
            AdventureOutfitPlaytest.camera(mc, eye, feet.add(0, seated ? 0.40 : 0.45, 0));
        });
        test.settleFrames(8);
        test.screenshot("outfit-fit-" + name, mc -> {
            var dog = (FrenchieEntity) mc.level.getEntity(id[0]);
            Playtest.require(dog != null && dog.getPose() == (seated ? Pose.SITTING : Pose.STANDING)
                    && dog.blockPosition().equals(MARK), "The dog left the intended pose or mark for " + name);
            var renderer = (FrenchieRenderer) mc.getEntityRenderDispatcher().getRenderer(dog);
            var state = renderer.createRenderState();
            renderer.extractRenderState(dog, state, 0);
            Playtest.require(state.isSitting == seated && state.outfit == outfit && state.logisticsAssigned == engineer
                            && !state.hasBackpack && !state.hasConductorHat() && state.explorerOutfit == ExplorerOutfit.NONE,
                    "The renderer received a different pose, outfit, or competing equipment for " + name);
            var parcel = parcelSupplier.get();
            Playtest.require(state.carryingParcel == !parcel.isEmpty() && state.mouthItem.isEmpty() == parcel.isEmpty()
                            && ItemStack.matches(dog.getMouthItem(), parcel),
                    "The renderer did not receive the intended mouth item for " + name);
        });
    }
}
