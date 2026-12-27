package net.j40climb.frenchies.common.entity.frenchie.client;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.reaction.DangerReaction;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;

import com.mojang.blaze3d.vertex.PoseStack;
//? if >=26.1 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//?}
//? if >=26.1 {
import net.minecraft.client.renderer.item.ItemStackRenderState;
//?}
import net.minecraft.world.entity.AnimationState;

//? if >=26.1 {
public class FrenchieRenderState extends LivingEntityRenderState {
//?} else {
/*public class FrenchieRenderState {
    public net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity dog;
    public boolean isBaby, isInvisible;
    public float ageInTicks, xRot, yRot, bodyRot, walkAnimationSpeed, walkAnimationPos;
*///?}
    public boolean hasConductorHat() {
        //? if <26.1 && neoforge {
        /*return dog != null && net.neoforged.fml.ModList.get().isLoaded("create")
                && com.simibubi.create.content.equipment.hats.EntityHats.shouldRenderTrainHat(dog);
        *///?} else {
        return false;
        //?}
    }

    boolean hasFreeMouth() {
        return mouthItem.isEmpty() && noseBubbleFacing == null;
    }

    boolean canShowTongue() {
        return explorerOutfit == ExplorerOutfit.NONE && hasFreeMouth();
    }

    public boolean hasBackpack;
    public int bagColor;
    public int flapColor;
    public float wheelRpm;
    public float extraRunPhase;

    // Resolve after vanilla supplies its gait. A wheel runner is stationary in world space.
    float gaitPhase() {
        if (wheelRpm > 0) return ageInTicks * 0.58F * wheelRpm / 8F;
        return walkAnimationPos + (isSitting || isSleeping ? 0F : extraRunPhase);
    }

    float gaitRate() {
        // Quicker ground steps per block. Keep exercise-wheel timing tied to RPM.
        return wheelRpm > 0 ? 2.5F : 2.875F;
    }

    float gaitSpeed() {
        return wheelRpm > 0 ? 0.65F : walkAnimationSpeed;
    }

    public boolean captain;
    public boolean logisticsAssigned;
    public int travelOwnerId;
    public boolean hasVest;
    public ExplorerOutfit explorerOutfit = ExplorerOutfit.NONE;
    public boolean eyesUnderwater;
    public float endermanLook;
    public AdventureOutfit outfit = AdventureOutfit.NONE;
    public boolean miningLampLit;
    public boolean adventureFlying;
    public boolean inNether;
    public float fanAngle;
    public float dragonDuckTime;
    public float turnLean;
    //? if >=26.1 {
    public final ItemStackRenderState mouthItem = new ItemStackRenderState();
    //?} else {
    /*public net.minecraft.world.item.ItemStack mouthItem;
    *///?}
    public boolean carryingParcel;
    public boolean toyStick;
    public boolean presenting;
    public float toyEarLift;
    public float celebrationBow;
    public FrenchieVariant variant;
    public int digStage;
    public float digStageAge;
    public int trickStage;
    public float trickAge;
    public int bellyStage;
    public float bellyAge;
    public PlayPose playPose = PlayPose.NONE;
    public float playPoseAge;
    public DangerReaction dangerReaction = DangerReaction.NONE;
    public float dangerAge;
    public int weatherStage;
    public int snowLayer;
    public float weatherAge;
    public PoseStack.Pose noseBubbleFacing;
    public boolean isSleeping;
    public float sideSleepAmount;
    public boolean isSwimming;
    public float diveAmount;
    public boolean isSitting;
    //? if >=26.1 {
    public final AnimationState idleAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState idleAnimationState;
    *///?}
    //? if >=26.1 {
    public final AnimationState sleepAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState sleepAnimationState;
    *///?}
    //? if >=26.1 {
    public final AnimationState swimAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState swimAnimationState;
    *///?}
    //? if >=26.1 {
    public final AnimationState standToSitAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState standToSitAnimationState;
    *///?}
    //? if >=26.1 {
    public final AnimationState sitToStandAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState sitToStandAnimationState;
    *///?}
    //? if >=26.1 {
    public final AnimationState sitPoseAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState sitPoseAnimationState;
    *///?}
    //? if >=26.1 {
    public final AnimationState standToSleepAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState standToSleepAnimationState;
    *///?}
    //? if >=26.1 {
    public final AnimationState sleepToStandAnimationState = new AnimationState();
    //?} else {
    /*public AnimationState sleepToStandAnimationState;
    *///?}

}
