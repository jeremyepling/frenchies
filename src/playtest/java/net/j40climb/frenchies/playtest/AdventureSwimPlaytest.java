package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieModel;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderState;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.phys.Vec3;

import static net.j40climb.frenchies.playtest.SwimPool.POOL;
import static net.j40climb.frenchies.playtest.AdventureOutfitPlaytest.teleport;
import static net.j40climb.frenchies.playtest.Playtest.require;

/** Observe one dog follow its owner down, then float back up when the owner leaves. */
final class AdventureSwimPlaytest {
    private static final Vec3 PROFILE = new Vec3(1.65, 0.7, 0.6);
    private static final float EPSILON = 0.03F;

    static void steps(Playtest test) {
        var dogId = new int[1];
        var model = new FrenchieModel[1];
        var dock = POOL.south(4).above(6);
        test.server("Set a swimming Frenchie next to the dry owner", player -> {
            AdventureOutfitPlaytest.prepareObserver(player);
            var level = PlaytestLevel.of(player);
            teleport(player, level, dock);
            SwimPool.deepPool(level);
            level.getServer().setWeatherParameters(6000, 0, false, false);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 6000, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 6000, 0, false, false));
            var dog = AdventureOutfitPlaytest.spawn(player, POOL.above(5));
            dog.standUp();
            dog.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
            dogId[0] = dog.getId();
        });
        test.client("Bake the same Frenchie model used by the game renderer", mc ->
                model[0] = new FrenchieModel(mc.getEntityModels().bakeLayer(FrenchieModel.FRENCHIE)));
        stroke(test, dogId, model, false);
        AdventureOutfitPlaytest.portrait(test, dogId, AdventureOutfit.CAPTAIN, "swim-surface-profile", PROFILE);
        test.server("Move the owner deep into the pool and let the dog follow", player -> {
            teleport(player, PlaytestLevel.of(player), POOL.south().above());
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        });
        transition(test, dogId, model, true);
        stroke(test, dogId, model, true);
        AdventureOutfitPlaytest.portrait(test, dogId, AdventureOutfit.SCUBA, "swim-dive-profile", PROFILE);
        test.server("Bring the owner back to the dry dock and leave the dog at depth", player -> {
            teleport(player, PlaytestLevel.of(player), dock);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        });
        test.awaitClient("Observe scuba on the submerged dog while its owner is already dry", mc -> {
            var dog = dog(mc, dogId[0]);
            if (dog == null || !mc.player.blockPosition().equals(dock) || mc.player.isInWater()) return false;
            require(AdventureOutfit.deepWater(dog, 1) && dog.adventureOutfit() == AdventureOutfit.SCUBA,
                    "The submerged dog lost scuba when the owner returned to the dock");
            return true;
        });
        transition(test, dogId, model, false);
        stroke(test, dogId, model, false);
        AdventureOutfitPlaytest.portrait(test, dogId, AdventureOutfit.CAPTAIN, "swim-resurfaced-profile", PROFILE);
        AdventureOutfitPlaytest.restoreCamera(test);
    }

    private static void transition(Playtest test, int[] dogId, FrenchieModel[] model, boolean diving) {
        test.awaitClient(diving ? "Render a blended stroke while the dog dives"
                : "Render a blended stroke while the dog resurfaces", mc -> {
            var dog = dog(mc, dogId[0]);
            if (dog == null || !dog.isSwimming()) return false;
            return blended(mc, dog, model[0], diving);
        });
    }

    static boolean blended(Minecraft mc, FrenchieEntity dog, FrenchieModel model, boolean diving) {
        var start = state(mc, dog, 0F);
        var middle = state(mc, dog, 0.5F);
        var end = state(mc, dog, 1F);
        if (end.diveAmount < 0.1F || end.diveAmount > 0.9F) return false;
        require(diving
                        ? start.diveAmount < middle.diveAmount && middle.diveAmount < end.diveAmount
                        : start.diveAmount > middle.diveAmount && middle.diveAmount > end.diveAmount,
                "The render state advanced without interpolating between tick endpoints");

        // Freeze the kick cycle so the only pose change between samples is the dive blend.
        start.ageInTicks = end.ageInTicks = middle.ageInTicks;
        float first = pose(model, start).bodyPitch;
        float half = pose(model, middle).bodyPitch;
        float last = pose(model, end).bodyPitch;
        require(diving ? first < half && half < last : first > half && half > last,
                "The model did not smoothly change pitch between frames: " + first + ", " + half + ", " + last);
        return true;
    }

    private static void stroke(Playtest test, int[] dogId, FrenchieModel[] model, boolean diving) {
        var outfit = diving ? AdventureOutfit.SCUBA : AdventureOutfit.CAPTAIN;
        var strokeEnds = new Pose[2];
        test.awaitClient("Observe both sides of the " + outfit + " swim stroke", mc -> {
            var dog = dog(mc, dogId[0]);
            if (dog == null || !dog.isSwimming() || dog.adventureOutfit() != outfit
                    || (diving ? !AdventureOutfit.deepWater(dog, 1) || !mc.player.isEyeInFluid(FluidTags.WATER)
                            : mc.player.isInWater())) return false;
            var state = state(mc, dog, 0.5F);
            if (diving ? state.diveAmount < 0.99F : state.diveAmount > 0.01F) return false;
            require(state.isSwimming && !state.captain && state.outfit == outfit && state.hasVest != diving,
                    "Unexpected free-swim render state for " + outfit);
            var pose = pose(model[0], state);
            float front = pose.frontLeft - pose.frontRight;
            float rear = pose.rearLeft - pose.rearRight;
            if (diving) {
                require(Math.abs(pose.bodyPitch) < EPSILON && Math.abs(pose.headPitch) < EPSILON,
                        "The scuba dog did not swim level: " + pose);
                require(Math.abs(front) < 0.2F || Math.abs(rear) > 0.1F && front * rear < 0F,
                        "The scuba dog's hind paws did not drive opposite diagonal strokes: " + pose);
            } else {
                require(pose.bodyPitch < -0.07F && !state.eyesUnderwater,
                        "The captain did not paddle nose-up at the waterline: " + pose);
                require(Math.abs(pose.rearLeft - (float) Math.toRadians(32.5)) < EPSILON
                                && Math.abs(pose.rearRight - (float) Math.toRadians(30)) < EPSILON,
                        "The surface dog moved its hind paws: " + pose);
            }
            if (front < -0.3F) strokeEnds[0] = pose;
            if (front > 0.3F) strokeEnds[1] = pose;
            var first = strokeEnds[0];
            var opposite = strokeEnds[1];
            if (first == null || opposite == null) return false;
            require(opposite.frontLeft - first.frontLeft > 0.2F && first.frontRight - opposite.frontRight > 0.2F,
                    "Both forepaws must travel through the stroke: " + first + " -> " + opposite);
            if (diving) {
                require(first.rearLeft - opposite.rearLeft > 0.2F && opposite.rearRight - first.rearRight > 0.2F,
                        "Both hind paws must travel through the diagonal kick: " + first + " -> " + opposite);
            }
            return true;
        });
    }

    private static FrenchieEntity dog(Minecraft mc, int id) {
        return mc.level.getEntity(id) instanceof FrenchieEntity dog ? dog : null;
    }

    static FrenchieRenderState state(Minecraft mc, FrenchieEntity dog, float partialTick) {
        var renderer = (FrenchieRenderer) mc.getEntityRenderDispatcher().getRenderer(dog);
        var state = renderer.createRenderState();
        renderer.extractRenderState(dog, state, partialTick);
        //? if <26.1 {
        /*// The legacy renderer supplies animation age in the model's entity-based setupAnim overload.
        state.ageInTicks = dog.tickCount + partialTick;
        *///?}
        return state;
    }

    static Pose pose(FrenchieModel model, FrenchieRenderState state) {
        model.setupAnim(state);
        var root = model.root().getChild("root");
        var body = root.getChild("body");
        return new Pose(model.root().xRot + root.xRot + body.xRot, body.getChild("head").xRot,
                pitch(body, "leg_front_left"), pitch(body, "leg_front_right"),
                pitch(body, "leg_back_left"), pitch(body, "leg_back_right"));
    }

    private static float pitch(ModelPart body, String leg) {
        return body.getChild(leg).xRot;
    }

    record Pose(float bodyPitch, float headPitch, float frontLeft, float frontRight,
                        float rearLeft, float rearRight) {}
}
