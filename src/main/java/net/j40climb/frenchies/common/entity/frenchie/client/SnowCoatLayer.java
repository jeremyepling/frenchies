package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.frenchies.Frenchies;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/** Sparse masks use the head and chest UVs of both coats, following the animated parent model. */
final class SnowCoatLayer extends RenderLayer<FrenchieRenderState, FrenchieModel> {
    private static final Identifier[] TEXTURES = new Identifier[5];
    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
                    "textures/entity/frenchie/snow_" + (i + 1) + ".png");
        }
    }

    SnowCoatLayer(RenderLayerParent<FrenchieRenderState, FrenchieModel> parent) {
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
        if (state.snowLayer > 0 && state.snowLayer <= TEXTURES.length) {
            //? if >=26.1 {
            coloredCutoutModelCopyLayerRender(getParentModel(), TEXTURES[state.snowLayer - 1],
                    poses, collector, light, state, -1, 1);
            //?} else {
            /*if (!state.isInvisible) renderColoredCutoutModel(getParentModel(), TEXTURES[state.snowLayer - 1], poses, buffers, light, entity, -1);
            *///?}
        }
    }
}
