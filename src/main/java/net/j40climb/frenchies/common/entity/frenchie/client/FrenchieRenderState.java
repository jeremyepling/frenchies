package net.j40climb.frenchies.common.entity.frenchie.client;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.reaction.DangerReaction;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.AnimationState;

import java.util.function.Predicate;

public class FrenchieRenderState extends LivingEntityRenderState {
    private static Predicate<FrenchieRenderState> conductorHatCheck = state -> false;

    public static void setConductorHatCheck(Predicate<FrenchieRenderState> check) {
        conductorHatCheck = check;
    }

    public boolean hasConductorHat() {
        return conductorHatCheck.test(this);
    }

    public boolean captain;
    public boolean logisticsAssigned;
    public int travelOwnerId;
    public boolean hasVest;
    public ExplorerOutfit explorerOutfit = ExplorerOutfit.NONE;
    public boolean hideExplorerHeadwear;
    public float endermanLook;
    public AdventureOutfit outfit = AdventureOutfit.NONE;
    public boolean adventureFlying;
    public float fanAngle;
    public float dragonDuckTime;
    public float turnLean;
    public final ItemStackRenderState mouthItem = new ItemStackRenderState();
    public final ItemStackRenderState backpack = new ItemStackRenderState();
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
    public boolean isSitting;
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState sleepAnimationState = new AnimationState();
    public final AnimationState swimAnimationState = new AnimationState();
    public final AnimationState standToSitAnimationState = new AnimationState();
    public final AnimationState sitToStandAnimationState = new AnimationState();
    public final AnimationState sitPoseAnimationState = new AnimationState();
    public final AnimationState standToSleepAnimationState = new AnimationState();
    public final AnimationState sleepToStandAnimationState = new AnimationState();

}
