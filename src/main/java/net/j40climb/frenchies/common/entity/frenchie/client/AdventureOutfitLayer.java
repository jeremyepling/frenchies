package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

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
        if (state.isInvisible || !state.hasBackpack && !state.logisticsAssigned
                && state.outfit == AdventureOutfit.NONE && state.explorerOutfit == ExplorerOutfit.NONE) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        var solid = collector.order(2);
        FrenchieModel dog = getParentModel();
        dog.setupAnim(state);

        if (!state.hasConductorHat()) {
            poses.pushPose();
            dog.translateToHead(poses);
            if (state.logisticsAssigned && state.outfit != AdventureOutfit.SCUBA) {
                clothes.submit("engineer", poses, solid, light, overlay);
            } else if (state.outfit.hasHeadwear()) {
                clothes.submitHeadwear(state.outfit, poses, collector, light, overlay, state.ageInTicks, state.adventureFlying);
            } else if (!state.hideExplorerHeadwear && state.explorerOutfit != ExplorerOutfit.NONE) {
                clothes.submit(state.explorerOutfit == ExplorerOutfit.PIRATE ? "pirate" : "explorer",
                        poses, solid, light, overlay);
            }
            poses.popPose();
        }

        poses.pushPose();
        dog.translateToChest(poses);
        boolean freeBack = !state.hasBackpack;
        if (state.hasBackpack) clothes.submitSaddlebags(poses, solid, light, overlay, state);
        if (freeBack && state.explorerOutfit != ExplorerOutfit.NONE) clothes.submit("satchel", poses, solid, light, overlay);
        if (state.outfit == AdventureOutfit.WINTER) clothes.submit("winter_scarf", poses, solid, light, overlay);
        if (freeBack && state.outfit == AdventureOutfit.SCUBA) clothes.submit("air_tank", poses, solid, light, overlay);
        if (state.outfit == AdventureOutfit.ASTRONAUT) {
            clothes.submitAstronaut("suit", poses, solid, light, overlay);
            if (freeBack) clothes.submitAstronaut("life_support", poses, solid, light, overlay);
        }
        if (freeBack && state.outfit == AdventureOutfit.NETHER) {
            clothes.submitCoolingPack(poses, solid, light, overlay, state.fanAngle);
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
