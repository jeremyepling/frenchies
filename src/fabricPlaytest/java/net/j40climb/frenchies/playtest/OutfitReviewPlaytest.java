package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpack;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderState;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class OutfitReviewPlaytest {
    private static final BlockPos FEET = new BlockPos(0, 235, 0);
    private static final Vec3 TARGET = Vec3.atBottomCenterOf(FEET).add(0, 0.40, 0);
    private static final View FRONT_QUARTER = new View("front-quarter", 42, 0.27);
    private static final View[] VIEWS = {
            new View("front", 0, 0),
            FRONT_QUARTER,
            new View("side", 90, 0),
            new View("rear-quarter", 140, 0.27),
            new View("opposite-rear-quarter", -140, 0.27)
    };
    private static final Look[] LOOKS = {
            new Look("bare", AdventureOutfit.NONE),
            new Look("engineer", AdventureOutfit.NONE, ExplorerOutfit.NONE, true, false, false),
            new Look("aviator", AdventureOutfit.AVIATOR),
            new Look("nether", AdventureOutfit.NETHER),
            new Look("captain-vest", AdventureOutfit.CAPTAIN, ExplorerOutfit.NONE, false, true, false),
            new Look("mining", AdventureOutfit.MINING),
            new Look("pirate", AdventureOutfit.NONE, ExplorerOutfit.PIRATE, false, false, false),
            new Look("explorer", AdventureOutfit.NONE, ExplorerOutfit.EXPLORER, false, false, false),
            new Look("winter", AdventureOutfit.WINTER),
            new Look("winter-explorer", AdventureOutfit.WINTER, ExplorerOutfit.EXPLORER, false, false, false),
            new Look("scuba", AdventureOutfit.SCUBA),
            new Look("astronaut", AdventureOutfit.ASTRONAUT),
            new Look("saddlebags", AdventureOutfit.NONE, ExplorerOutfit.NONE, false, false, true)
    };
    private static final Look COURIER = new Look("courier", AdventureOutfit.NONE);
    private static DogBackpack.Colors bagColors;
    private static int portraitDog = -1;
    private static Look portraitLook;
    private static float portraitHeadYaw;

    static void steps(Playtest test) {
        int[] id = new int[1];
        test.server("Stage one standing fawn Frenchie on a dry noon platform", player -> {
            var level = PlaytestLevel.of(player).getServer().overworld();
            player.teleportTo(level, 5.5, FEET.getY(), 5.5, Set.of(), 180, 0, true);
            player.setGameMode(GameType.CREATIVE);
            player.getInventory().clearContent();
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1800, 0, false, false));
            level.getServer().setWeatherParameters(6000, 0, false, false);
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level), "time set noon");
            for (BlockPos floor : BlockPos.betweenClosed(FEET.offset(-8, -1, -8), FEET.offset(8, -1, 8))) {
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
            }
            var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not create the portrait Frenchie");
            dog.setAge(0);
            dog.setVariant(FrenchieVariant.FAWN);
            dog.setNoAi(true);
            dog.setPersistenceRequired();
            dog.snapTo(Vec3.atBottomCenterOf(FEET), 0, 0);
            Playtest.require(level.addFreshEntity(dog), "Could not place the portrait Frenchie");
            id[0] = dog.getId();
        });
        test.awaitClient("Track the fawn Frenchie", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.getVariant() == FrenchieVariant.FAWN);
        test.client("Resolve the leather saddlebag colors after joining", mc ->
                bagColors = DogBackpack.colors(new ItemStack(Items.LEATHER)));
        for (Look look : LOOKS) {
            capture(test, id, look);
        }
        capture(test, id, COURIER);
        test.client("Restore the observer camera and clear the portrait state", mc -> {
            if (mc.level.getEntity(id[0]) instanceof FrenchieEntity dog) dog.syncParcel(ItemStack.EMPTY);
            portraitDog = -1;
            portraitLook = null;
            mc.setCameraEntity(mc.player);
        });
    }

    private static void capture(Playtest test, int[] id, Look look) {
        test.awaitClient("Select the visual outfit " + look.name, mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            portraitDog = id[0];
            portraitLook = look;
            portraitHeadYaw = 0;
            if (look == COURIER) {
                var gift = CourierParcel.parcel();
                dog.syncParcel(gift);
                Playtest.require(ItemStack.matches(dog.getMouthItem(), gift), "The courier mouth layer did not receive the filled bundle");
            }
            return true;
        });
        for (View view : VIEWS) {
            test.client("Set the " + view.name + " camera for " + look.name,
                    mc -> AdventureOutfitPlaytest.camera(mc, TARGET.add(view.offset()), TARGET));
            test.settleFrames(look == LOOKS[0] && view == VIEWS[0] ? 12 : 3);
            test.screenshot("outfit-review-" + look.name + "-" + view.name);
        }
        if (look.outfit == AdventureOutfit.SCUBA) {
            test.client("Turn the scuba dog's head toward the quarter camera", mc -> {
                portraitHeadYaw = -25;
                AdventureOutfitPlaytest.camera(mc, TARGET.add(FRONT_QUARTER.offset()), TARGET);
            });
            test.settleFrames(3);
            test.screenshot("outfit-review-scuba-head-turn-front-quarter");
        }
    }

    public static void applyPortraitPose(FrenchieEntity dog, FrenchieRenderState state) {
        var look = portraitLook;
        if (look == null || dog.getId() != portraitDog) return;
        state.outfit = look.outfit;
        state.explorerOutfit = look.map;
        state.logisticsAssigned = look.engineer;
        state.hasVest = look.vest;
        state.hasBackpack = look.bags;
        state.bagColor = bagColors.main();
        state.flapColor = bagColors.accent();
        state.captain = false;
        state.adventureFlying = false;
        state.fanAngle = 0;
        state.dragonDuckTime = 0;
        state.bodyRot = state.xRot = 0;
        state.yRot = portraitHeadYaw;
        state.walkAnimationSpeed = 0;
        state.idleAnimationState.stop();
    }

    private record Look(String name, AdventureOutfit outfit, ExplorerOutfit map, boolean engineer, boolean vest, boolean bags) {
        private Look(String name, AdventureOutfit outfit) {
            this(name, outfit, ExplorerOutfit.NONE, false, false, false);
        }
    }

    private record View(String name, double degrees, double rise) {
        private Vec3 offset() {
            double yaw = Math.toRadians(degrees);
            double radius = Math.sqrt(1.30 * 1.30 - rise * rise);
            return new Vec3(radius * Math.sin(yaw), rise, radius * Math.cos(yaw));
        }
    }
}
