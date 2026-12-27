package net.j40climb.frenchies.common.entity.frenchie.client;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieStatusIcon;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpack;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;

import com.google.common.collect.Maps;
import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.frenchies.Frenchies;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Util;
import net.minecraft.util.Mth;
//? if >=26.1 {
import net.minecraft.client.renderer.item.ItemModelResolver;
//?}
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

//? if >=26.1 {
public class FrenchieRenderer extends MobRenderer<FrenchieEntity, FrenchieRenderState, FrenchieModel> {
//?} else {
/*public class FrenchieRenderer extends MobRenderer<FrenchieEntity, FrenchieModel> {
*///?}

    // Scale factors for Frenchie entity - adjust these to resize the model
    // 1.0 = normal size, 0.5 = half size, 1.5 = 1.5x size
    private static final float ADULT_SCALE = 0.8f;
    private static final float BABY_SCALE = 0.4f;

    private static final Map<FrenchieVariant, Identifier> TEXTURE_LOCATION_BY_VARIANT =
            Util.make(Maps.newEnumMap(FrenchieVariant.class), map -> {
                map.put(FrenchieVariant.FAWN,
                        Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "textures/entity/frenchie/frenchie_fawn_texture.png"));
                map.put(FrenchieVariant.BRINDLE,
                        Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "textures/entity/frenchie/frenchie_brindle_texture.png"));
            });

    //? if >=26.1 {
    private final ItemModelResolver itemResolver;
    //?}

    public FrenchieRenderer(EntityRendererProvider.Context context) {
        super(context, new FrenchieModel(context.bakeLayer(FrenchieModel.FRENCHIE)), 0.4f);
        addLayer(new SnowCoatLayer(this));
        addLayer(new FlotationVestLayer(this));
        addLayer(new AdventureOutfitLayer(this));
        //? if >=26.1 {
        itemResolver = context.getItemModelResolver();
        //?}
        addLayer(new FrenchieMouthLayer(this));
    }

    //? if >=26.1 {
    @Override
    protected @Nullable Component getNameTag(FrenchieEntity dog) {
        var status = FrenchieStatusIcon.of(dog);
        return status == null ? super.getNameTag(dog) : status.label(dog.hasCustomName() ? dog.getDisplayName() : null);
    }

    @Override
    public Identifier getTextureLocation(FrenchieRenderState renderState) {
        return TEXTURE_LOCATION_BY_VARIANT.get(renderState.variant);
    }

    @Override
    public void submit(FrenchieRenderState renderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        renderState.noseBubbleFacing = null;
        if (renderState.playPose == PlayPose.BUBBLE_NOSE) {
            poseStack.pushPose();
            //? if <26.3 {
            poseStack.mulPose(cameraRenderState.orientation);
            //?} else {
            /*poseStack.rotate(cameraRenderState.orientation);
            *///?}
            renderState.noseBubbleFacing = poseStack.last().copy();
            poseStack.popPose();
        }
        if(renderState.isBaby) {
            poseStack.scale(BABY_SCALE, BABY_SCALE, BABY_SCALE);
        } else {
            poseStack.scale(ADULT_SCALE, ADULT_SCALE, ADULT_SCALE);
        }
        super.submit(renderState, poseStack, submitNodeCollector, cameraRenderState);
    }

    @Override
    public FrenchieRenderState createRenderState() {
        return new FrenchieRenderState();
    }

    @Override
    public void extractRenderState(FrenchieEntity entity, FrenchieRenderState reusedState, float partialTick) {
        super.extractRenderState(entity, reusedState, partialTick);
    //?} else {
    /*@Override
    protected boolean shouldShowName(FrenchieEntity dog) {
        return super.shouldShowName(dog) || FrenchieStatusIcon.of(dog) != null;
    }

    @Override
    protected void renderNameTag(FrenchieEntity dog, Component name, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, float partialTick) {
        var status = FrenchieStatusIcon.of(dog);
        super.renderNameTag(dog, status == null ? name : status.label(dog.hasCustomName() ? name : null), pose, buffers, light, partialTick);
    }

    @Override public Identifier getTextureLocation(FrenchieEntity dog) { return TEXTURE_LOCATION_BY_VARIANT.get(dog.getVariant()); }

    @Override protected void scale(FrenchieEntity dog, PoseStack poses, float partialTick) {
        float scale = dog.isBaby() ? BABY_SCALE : ADULT_SCALE;
        poses.scale(scale, scale, scale);
    }

    @Override public void render(FrenchieEntity dog, float yaw, float partialTick, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        var state = createRenderState(dog, partialTick);
        if (state.playPose == PlayPose.BUBBLE_NOSE) {
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            state.noseBubbleFacing = pose.last().copy();
            pose.popPose();
        }
        model.state = state;
        super.render(dog, yaw, partialTick, pose, buffers, light);
    }

    public FrenchieRenderState createRenderState() { return new FrenchieRenderState(); }

    public FrenchieRenderState createRenderState(FrenchieEntity dog, float partialTick) {
        var state = createRenderState();
        extractRenderState(dog, state, partialTick);
        return state;
    }

    public void extractRenderState(FrenchieEntity entity, FrenchieRenderState reusedState, float partialTick) {
        reusedState.dog = entity;
        reusedState.isBaby = entity.isBaby();
        reusedState.isInvisible = entity.isInvisible();
    *///?}
        reusedState.extraRunPhase = entity.extraRunStride.position(partialTick);
        reusedState.wheelRpm = entity.runningOnWheel() ? entity.exerciseRpm() : 0;
        var backpack = entity.backpackAppearance();
        reusedState.hasBackpack = !backpack.isEmpty();
        if (reusedState.hasBackpack) {
            var colors = DogBackpack.colors(backpack);
            reusedState.bagColor = colors.main();
            reusedState.flapColor = colors.accent();
        }
        reusedState.captain = false;
        reusedState.logisticsAssigned = entity.hasLogisticsAssignment() && !entity.isPassenger();
        reusedState.turnLean = 0F;
        if (entity.getVehicle() instanceof AbstractBoat boat) {
            reusedState.captain = true;
            var owner = entity.getOwner();
            reusedState.travelOwnerId = owner == null ? entity.getId() : owner.getId();
            reusedState.bodyRot = Mth.rotLerp(partialTick, boat.yRotO, boat.getYRot());
            reusedState.turnLean = Math.clamp(Mth.wrapDegrees(boat.getYRot() - boat.yRotO) * 0.023F, -0.16F, 0.16F);
        }
        reusedState.hasVest = entity.hasFlotationVest();
        reusedState.explorerOutfit = entity.explorerOutfit();
        reusedState.eyesUnderwater = entity.isEyeInFluid(FluidTags.WATER);
        reusedState.endermanLook = entity.endermanLook(partialTick);
        reusedState.outfit = entity.adventureOutfit();
        reusedState.miningLampLit = entity.miningLightLevel() > 0;
        reusedState.inNether = entity.level().dimension() == Level.NETHER;
        reusedState.adventureFlying = entity.adventureFlying();
        reusedState.fanAngle = entity.adventureFanAngle(partialTick);
        reusedState.dragonDuckTime = entity.dragonDuckTime(partialTick);
        //? if >=26.1 {
        itemResolver.updateForLiving(reusedState.mouthItem, entity.getMouthItem(),
                ItemDisplayContext.GROUND, entity);
        //?} else {
        /*reusedState.mouthItem = entity.getMouthItem();
        *///?}
        reusedState.carryingParcel = !entity.getParcel().isEmpty();
        reusedState.toyStick = entity.getOffhandItem().is(Items.STICK) || entity.isShowingToyStick();
        reusedState.presenting = entity.handoffPhase() != 0;
        reusedState.toyEarLift = entity.toyEarLift(partialTick);
        reusedState.celebrationBow = entity.onGround() ? entity.celebrationBow(partialTick) : 0f;
        reusedState.variant = entity.getVariant();
        reusedState.digStage = entity.digStage();
        reusedState.digStageAge = entity.digStageAge(partialTick);
        reusedState.trickStage = entity.trickStage();
        reusedState.trickAge = entity.level().getGameTime() - entity.trickStageStart() + partialTick;
        reusedState.bellyStage = entity.bellyStage();
        reusedState.bellyAge = entity.level().getGameTime() - entity.bellyStageStart() + partialTick;
        reusedState.playPose = entity.playPose();
        reusedState.playPoseAge = entity.playPoseAge(partialTick);
        reusedState.dangerReaction = entity.dangerReaction();
        reusedState.dangerAge = entity.dangerReactionAge(partialTick);
        reusedState.weatherStage = entity.weatherStage();
        reusedState.snowLayer = entity.snowLayer();
        reusedState.weatherAge = entity.weatherAge(partialTick);

        reusedState.isSleeping = entity.isFrenchieSleeping();
        reusedState.sideSleepAmount = entity.sideSleepAmount(partialTick);
        reusedState.isSwimming = entity.isSwimming();
        reusedState.diveAmount = entity.diveAmount(partialTick);
        reusedState.isSitting = entity.getPose() == Pose.SITTING;
        //? if >=26.1 {
        reusedState.idleAnimationState.copyFrom(entity.idleAnimationState);
        reusedState.sleepAnimationState.copyFrom(entity.sleepAnimationState);
        reusedState.swimAnimationState.copyFrom(entity.swimAnimationState);
        reusedState.standToSitAnimationState.copyFrom(entity.standToSitAnimationState);
        reusedState.sitToStandAnimationState.copyFrom(entity.sitToStandAnimationState);
        reusedState.sitPoseAnimationState.copyFrom(entity.sitPoseAnimationState);
        reusedState.standToSleepAnimationState.copyFrom(entity.standToSleepAnimationState);
        reusedState.sleepToStandAnimationState.copyFrom(entity.sleepToStandAnimationState);
        //?} else {
        /*reusedState.idleAnimationState = entity.idleAnimationState;
        reusedState.sleepAnimationState = entity.sleepAnimationState;
        reusedState.swimAnimationState = entity.swimAnimationState;
        reusedState.standToSitAnimationState = entity.standToSitAnimationState;
        reusedState.sitToStandAnimationState = entity.sitToStandAnimationState;
        reusedState.sitPoseAnimationState = entity.sitPoseAnimationState;
        reusedState.standToSleepAnimationState = entity.standToSleepAnimationState;
        reusedState.sleepToStandAnimationState = entity.sleepToStandAnimationState;
        *///?}
    }
}
