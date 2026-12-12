package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import static net.j40climb.frenchies.common.entity.frenchie.client.AdventureOutfitModels.*;

final class AdventureOutfitLayer extends RenderLayer<FrenchieRenderState, FrenchieModel> {
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
            "textures/entity/frenchie/adventure_outfits.png");
    private static final Point[] SCUBA_CORNERS = {
            new Point(-SCUBA_HALF_WIDTH, SCUBA_TOP, SCUBA_FRONT),
            new Point(SCUBA_HALF_WIDTH, SCUBA_TOP, SCUBA_FRONT),
            new Point(SCUBA_HALF_WIDTH, SCUBA_BOTTOM, SCUBA_FRONT),
            new Point(-SCUBA_HALF_WIDTH, SCUBA_BOTTOM, SCUBA_FRONT),
            new Point(-SCUBA_HALF_WIDTH, SCUBA_TOP, SCUBA_BACK),
            new Point(SCUBA_HALF_WIDTH, SCUBA_TOP, SCUBA_BACK),
            new Point(SCUBA_HALF_WIDTH, SCUBA_BOTTOM, SCUBA_BACK),
            new Point(-SCUBA_HALF_WIDTH, SCUBA_BOTTOM, SCUBA_BACK)
    };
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
        if (state.isInvisible || !state.logisticsAssigned && state.outfit == AdventureOutfit.NONE && state.explorerOutfit == ExplorerOutfit.NONE) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        var solid = collector.order(2);
        FrenchieModel dog = getParentModel();
        dog.setupAnim(state);

        if (!state.hasConductorHat()) {
            poses.pushPose();
            dog.translateToHead(poses);
            if (state.logisticsAssigned) clothes.submit("engineer", poses, solid, light, overlay);
            else switch (state.outfit) {
                case CAPTAIN -> clothes.submit("captain", poses, solid, light, overlay);
                case MINING -> clothes.submit("mining", poses, solid, light, overlay);
                case NETHER -> clothes.submit("goggles", poses, solid, light, overlay);
                case SCUBA -> {
                    clothes.submit("scuba", poses, solid, light, overlay);
                    collector.order(3).submitCustomGeometry(poses, RenderTypes.entityTranslucent(ATLAS, false),
                            (pose, vertices) -> drawScubaGlass(pose, vertices, light, overlay));
                }
                case ASTRONAUT -> {
                    clothes.submitAstronaut("helmet", poses, solid, light, overlay);
                    collector.order(3).submitCustomGeometry(poses, RenderTypes.entityTranslucent(ATLAS, false),
                            (pose, vertices) -> drawAstronautVisor(pose, vertices, light, overlay));
                }
                case AVIATOR -> clothes.submitAviator(poses, solid, light, overlay, state.ageInTicks, state.adventureFlying);
                default -> {
                    if (!state.outfit.hasHeadwear() && !state.hideExplorerHeadwear && state.explorerOutfit != ExplorerOutfit.NONE) {
                        clothes.submit(state.explorerOutfit == ExplorerOutfit.PIRATE ? "pirate" : "explorer",
                                poses, solid, light, overlay);
                    }
                }
            }
            poses.popPose();
        }

        poses.pushPose();
        dog.translateToChest(poses);
        //? if >=26.1 {
        boolean freeBack = state.backpack.isEmpty();
        //?} else {
        /*boolean freeBack = true;
        *///?}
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

    private static void drawScubaGlass(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay) {
        scubaPane(pose, vertices, light, overlay, Direction.NORTH, 0, 3, 2, 1);
        scubaPane(pose, vertices, light, overlay, Direction.SOUTH, 4, 5, 6, 7);
        scubaPane(pose, vertices, light, overlay, Direction.WEST, 0, 4, 7, 3);
        scubaPane(pose, vertices, light, overlay, Direction.EAST, 1, 2, 6, 5);
        scubaPane(pose, vertices, light, overlay, Direction.DOWN, 0, 1, 5, 4);
        scubaPane(pose, vertices, light, overlay, Direction.UP, 3, 7, 6, 2);
        // Stepped highlights give the flat pane a pixelated reflection.
        visorQuad(pose, vertices, light, overlay, -4.25F, -6.2F, -2.35F, -5.66F, SCUBA_FRONT - 0.02F, 0x76E6F9FF);
        visorQuad(pose, vertices, light, overlay, -4.25F, -5.66F, -3.68F, -4.88F, SCUBA_FRONT - 0.02F, 0x64E6F9FF);
    }

    private static void scubaPane(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay,
                                  Direction normal, int first, int second, int third, int fourth) {
        scubaVertex(pose, vertices, light, overlay, normal, SCUBA_CORNERS[first]);
        scubaVertex(pose, vertices, light, overlay, normal, SCUBA_CORNERS[second]);
        scubaVertex(pose, vertices, light, overlay, normal, SCUBA_CORNERS[third]);
        scubaVertex(pose, vertices, light, overlay, normal, SCUBA_CORNERS[fourth]);
    }

    private static void scubaVertex(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay,
                                    Direction normal, Point corner) {
        glassVertex(pose, vertices, light, overlay, corner.x, corner.y, corner.z,
                normal.getStepX(), normal.getStepY(), normal.getStepZ(), 0x24B1ECFF);
    }

    private static void visorQuad(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay,
                                  float left, float top, float right, float bottom, float z, int color) {
        glassVertex(pose, vertices, light, overlay, left, top, z, 0, 0, -1, color);
        glassVertex(pose, vertices, light, overlay, left, bottom, z, 0, 0, -1, color);
        glassVertex(pose, vertices, light, overlay, right, bottom, z, 0, 0, -1, color);
        glassVertex(pose, vertices, light, overlay, right, top, z, 0, 0, -1, color);
    }

    private static void drawAstronautVisor(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay) {
        visorQuad(pose, vertices, light, overlay, -4.05F, -5.90F, 4.05F, 2.36F, ASTRONAUT_VISOR_Z, 0x4DA8D9FF);
        visorQuad(pose, vertices, light, overlay, -3.61F, -5.43F, -1.65F, -4.98F, ASTRONAUT_VISOR_Z - 0.02F, 0x92EBF5FF);
        visorQuad(pose, vertices, light, overlay, -3.61F, -4.98F, -3.14F, -4.30F, ASTRONAUT_VISOR_Z - 0.02F, 0x79EBF5FF);
    }

    private static void glassVertex(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay,
                                    float x, float y, float z, float nx, float ny, float nz, int color) {
        // Sample the white swatch. Vertex color carries the tint and transparency.
        vertices.addVertex(pose, x / 16, y / 16, z / 16).setColor(color).setUv(0.87F, 0.87F)
                .setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private record Point(float x, float y, float z) {}
}
