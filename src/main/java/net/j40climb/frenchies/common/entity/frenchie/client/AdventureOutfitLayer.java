package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class AdventureOutfitLayer extends RenderLayer<FrenchieRenderState, FrenchieModel> {
    private final AdventureOutfitModels clothes = new AdventureOutfitModels();

    AdventureOutfitLayer(RenderLayerParent<FrenchieRenderState, FrenchieModel> parent) {
        super(parent);
    }

    //? if >=26.1 {
    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light, FrenchieRenderState state,
                       float yaw, float pitch) {
    //?} else {
    /*@Override public void render(PoseStack poses, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                 net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity entity, float walk, float speed,
                                 float partialTick, float age, float yaw, float pitch) {
        var state = getParentModel().state;
        var collector = new net.j40climb.frenchies.compat.client.ModelBuffers(buffers);
    *///?}
        if (state.isInvisible || !state.hasBackpack && !state.logisticsAssigned && !state.carryingParcel
                && state.outfit == AdventureOutfit.NONE && state.explorerOutfit == ExplorerOutfit.NONE) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        var solid = collector.order(2);
        FrenchieModel dog = getParentModel();
        dog.setupAnim(state);

        Vector3f hosePort = null;
        poses.pushPose();
        dog.translateToHead(poses);
        boolean visor = false;
        if (!state.hasConductorHat()) {
            if (state.logisticsAssigned && state.outfit != AdventureOutfit.SCUBA) {
                poses.pushPose();
                poses.translate(0, 1F / 16, 0);
                clothes.submit("engineer", poses, solid, light, overlay);
                poses.popPose();
            } else if (state.outfit.hasHeadwear()) {
                visor = state.outfit == AdventureOutfit.SCUBA || state.outfit == AdventureOutfit.ASTRONAUT;
                clothes.submitHeadwear(state.outfit, poses, collector, light, overlay);
                if (state.miningLampLit) {
                    clothes.submitLampGlow(poses, collector, overlay);
                }
                if (state.outfit == AdventureOutfit.SCUBA && !state.hasBackpack) {
                    hosePort = poses.last().pose().transformPosition(new Vector3f(4.15F, 1.62F, -0.51F).div(16));
                }
            } else if (!state.eyesUnderwater && state.explorerOutfit != ExplorerOutfit.NONE) {
                clothes.submit(state.explorerOutfit == ExplorerOutfit.PIRATE ? "pirate" : "explorer",
                        poses, solid, light, overlay);
            } else if (state.carryingParcel && !state.eyesUnderwater) {
                clothes.submit("courier", poses, solid, light, overlay);
            }
        }
        // A route can outlast a hat change. Actual mouth items always take priority.
        if (state.explorerOutfit != ExplorerOutfit.NONE && state.hasFreeMouth()) {
            if (visor) {
                // Tuck a smaller roll between the muzzle and glass, just above the chin rail.
                poses.translate(0, 2.22F / 16, -4.94F / 16);
                poses.scale(0.9F, 0.72F, 0.38F);
                poses.translate(0, -2.38F / 16, 5.25F / 16);
            }
            clothes.submit("mouth_map", poses, solid, light, overlay);
        }
        poses.popPose();

        poses.pushPose();
        dog.translateToChest(poses);
        // The fitted suit sits under the leather strap. Only its life-support pack competes for space.
        if (state.outfit == AdventureOutfit.ASTRONAUT) {
            clothes.submitAstronaut("suit", poses, solid, light, overlay);
        }
        if (state.hasBackpack) {
            clothes.submitSaddlebags(poses, solid, light, overlay, state);
        } else {
            switch (state.outfit) {
                case WINTER -> clothes.submitWinterScarf(poses, solid, light, overlay);
                case AVIATOR -> clothes.submitScarf(poses, solid, light, overlay, state.ageInTicks, state.adventureFlying);
                case SCUBA -> {
                    clothes.submit("air_tank", poses, solid, light, overlay);
                    if (hosePort != null) {
                        new Matrix4f(poses.last().pose()).invert().transformPosition(hosePort);
                        clothes.submitHose(poses, solid, light, overlay, hosePort.mul(16));
                    }
                }
                case ASTRONAUT -> clothes.submitAstronaut("life_support", poses, solid, light, overlay);
                case NETHER -> clothes.submitCoolingPack(poses, solid, light, overlay, state.fanAngle);
                default -> {}
            }
        }
        poses.popPose();

        if (state.outfit == AdventureOutfit.WINTER || state.outfit == AdventureOutfit.SCUBA
                || state.outfit == AdventureOutfit.ASTRONAUT) {
            for (int foot = 0; foot < 4; foot++) {
                poses.pushPose();
                dog.translateToFoot(poses, foot);
                switch (state.outfit) {
                    case ASTRONAUT -> clothes.submitAstronaut(foot < 2 ? "front_boot" : "boot", poses, solid, light, overlay);
                    case WINTER -> clothes.submit("boot", poses, solid, light, overlay);
                    case SCUBA -> clothes.submit("flipper", poses, solid, light, overlay);
                    default -> {}
                }
                poses.popPose();
            }
        }
    }

}
