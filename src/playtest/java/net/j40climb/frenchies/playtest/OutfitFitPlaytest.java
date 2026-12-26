package net.j40climb.frenchies.playtest;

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

import java.util.function.Supplier;

/** Matched views of the production outfit layers on both loaders. */
final class OutfitFitPlaytest {
    private static final BlockPos MARK = new BlockPos(0, 235, 0);
    private static final Vec3 SCARF_CAMERA = new Vec3(0, 0.08, 0.98);
    private static final Vec3 HAT_CAMERA = new Vec3(0.84, 0.59, 1.06);

    static void steps(Playtest test) {
        int[] id = new int[1];
        test.server("Set a fawn Frenchie on a perch in clear noon light and ask it to sit", player -> {
            var level = PlaytestLevel.of(player).getServer().overworld();
            var observer = MARK.offset(5, 0, 5);
            level.setBlockAndUpdate(observer.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            AdventureOutfitPlaytest.teleport(player, level, observer);
            AdventureOutfitPlaytest.prepareObserver(player);
            level.getServer().setWeatherParameters(6000, 0, false, false);
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level), "time set noon");
            level.setBlockAndUpdate(MARK.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            var dog = AdventureOutfitPlaytest.spawn(player, MARK);
            dog.setAge(0);
            dog.setVariant(FrenchieVariant.FAWN);
            dog.setNoAi(true);
            dog.yBodyRot = 0;
            dog.setYHeadRot(0);
            dog.sitDown();
            id[0] = dog.getId();
        });
        test.awaitClient("Wait for the seated fawn to settle", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.getVariant() == FrenchieVariant.FAWN
                        && dog.isSitting() && dog.getPoseTime() >= 35 && dog.sitPoseAnimationState.isStarted());
        test.client("Set the field of view for the portraits", mc -> mc.options.fov().set(49));
        portrait(test, id, "winter-seated-low-front", AdventureOutfit.WINTER, true, false, () -> ItemStack.EMPTY);
        portrait(test, id, "aviator-seated-low-front", AdventureOutfit.AVIATOR, true, false, () -> ItemStack.EMPTY);

        test.server("Have the same Frenchie stand for the headwear portraits",
                player -> ((FrenchieEntity) PlaytestLevel.of(player).getEntity(id[0])).standUp());
        test.awaitClient("Wait for the standing pose to settle", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.getPose() == Pose.STANDING
                        && dog.getPoseTime() >= 25 && !dog.sitToStandAnimationState.isStarted());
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
