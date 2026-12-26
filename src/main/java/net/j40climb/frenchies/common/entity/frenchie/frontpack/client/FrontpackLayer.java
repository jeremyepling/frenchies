package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.client.AdventureOutfitModels;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renders the Frenchie frontpack on players who are carrying a Frenchie.
 * This layer is added to the player renderer and checks the FrenchFrontpackData attachment.
 * Uses variant-specific textures for fawn and brindle Frenchies.
 * The texture for this model is the same as the frenchie entity
 */
//? if >=26.1 {
public class FrontpackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
//?} else {
/*public class FrontpackLayer extends RenderLayer<net.minecraft.client.player.AbstractClientPlayer, PlayerModel<net.minecraft.client.player.AbstractClientPlayer>> {
*///?}
    private final AdventureOutfitModels clothes = new AdventureOutfitModels();

    static final Identifier FABRIC = Identifier.withDefaultNamespace("textures/block/white_wool.png");

    private final FrontpackModel frontpackModel;
    private final FrontpackModel dyedFabricModel;

    // Variant-specific textures for the entire frontpack model
    static final Identifier FAWN_TEXTURE =
            Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
                    "textures/entity/frenchie/frenchie_fawn_texture.png");

    private static final Identifier BRINDLE_TEXTURE =
            Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
                    "textures/entity/frenchie/frenchie_brindle_texture.png");

    //? if >=26.1 {
    public FrontpackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet modelSet) {
    //?} else {
    /*public FrontpackLayer(RenderLayerParent<net.minecraft.client.player.AbstractClientPlayer, PlayerModel<net.minecraft.client.player.AbstractClientPlayer>> parent, EntityModelSet modelSet) {
    *///?}
        super(parent);

        // Bake the frontpack model from registered layer definition
        this.frontpackModel = new FrontpackModel(
                modelSet.bakeLayer(FrontpackModel.LAYER_LOCATION)
        );
        this.dyedFabricModel = new FrontpackModel(modelSet.bakeLayer(FrontpackModel.LAYER_LOCATION), true);
    }

    @Override
    //? if >=26.1 {
    public void submit(PoseStack poseStack, SubmitNodeCollector nodeCollector,
                      int packedLight, AvatarRenderState renderState, float yRot, float xRot) {
    //?} else {
    /*public void render(PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers, int packedLight,
                       net.minecraft.client.player.AbstractClientPlayer player, float walk, float speed, float partialTick, float age, float yaw, float pitch) {
        var renderState = new AvatarRenderState(player, partialTick);
        var nodeCollector = new net.j40climb.frenchies.compat.client.ModelBuffers(buffers);
    *///?}

        var pack = FrontpackRenderData.get(renderState);
        if (pack == null || renderState.isInvisible) return;

        Identifier texture = pack.coat() == FrenchieVariant.BRINDLE ? BRINDLE_TEXTURE : FAWN_TEXTURE;

        // Position the frontpack model on the player's front
        poseStack.pushPose();

        // Align with the player's body part (this positions us at the player's torso)
        this.getParentModel().body.translateAndRotate(poseStack);

        // Adjust position: Y negative = up, X negative = left, Z positive = toward back
        poseStack.translate(0.0, -0.8, 0.0);

        // Render the frontpack model with the variant-specific texture
        //? if >=26.1 {
        renderColoredCutoutModel(
                this.frontpackModel,
                texture,
                poseStack,
                nodeCollector,
                packedLight,
                renderState,
                0xFFFFFFFF, // White (no color tint)
                0 // No outline
        );

        Integer tint = pack.tint();
        if (tint != null) {
            renderColoredCutoutModel(dyedFabricModel, FABRIC, poseStack, nodeCollector, packedLight,
                    renderState, tint, renderState.outlineColor);
        }
        //?} else {
        /*frontpackModel.setupAnim(renderState);
        renderColoredCutoutModel(frontpackModel, texture, poseStack, buffers, packedLight, player, -1);
        if (pack.tint() != null) {
            dyedFabricModel.setupAnim(renderState);
            renderColoredCutoutModel(dyedFabricModel, FABRIC, poseStack, buffers, packedLight, player, pack.tint());
        }
        *///?}
        if (pack.headwear().hasHeadwear()) {
            frontpackModel.setupAnim(renderState);
            int overlay = LivingEntityRenderer.getOverlayCoords(renderState, 0);
            frontpackModel.translateToHead(poseStack);
            clothes.submitHeadwear(pack.headwear(), poseStack, nodeCollector, packedLight, overlay);
            if (pack.headwear() == AdventureOutfit.AVIATOR) {
                // Only the head pivot is exposed above the pouch. Fit the collar around its base.
                poseStack.translate(0, 0.80F / 16, 4.85F / 16);
                poseStack.scale(0.91F, 0.60F, 1);
                var solid = nodeCollector.order(2);
                clothes.submitPackedScarf(poseStack, solid, packedLight, overlay,
                        renderState.ageInTicks, pack.flying());
            }
        }
        poseStack.popPose();
    }

}
