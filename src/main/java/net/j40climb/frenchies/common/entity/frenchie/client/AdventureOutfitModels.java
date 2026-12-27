package net.j40climb.frenchies.common.entity.frenchie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.Direction;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Small pieces in Frenchie model pixels. Both dog models use the same head geometry and anchors. */
public final class AdventureOutfitModels {
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
            "textures/entity/frenchie/adventure_outfits.png");
    private static final Identifier HEADWEAR_DETAILS = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
            "textures/entity/frenchie/headwear_details.png");
    private static final Identifier ASTRONAUT_ATLAS = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID,
            "textures/entity/frenchie/astronaut_suit.png");
    private static final int INK = 0, IVORY = 1, GOLD = 2, ORANGE = 3, TEAL = 4, AQUA = 5,
            BLUE = 6, RED = 7, LEATHER = 8, SUEDE = 9, METAL = 10, SILVER = 11,
            LENS = 12, AMBER = 13, GREEN = 14, WHITE = 15;
    private static final float SCUBA_HALF_WIDTH = 3.88F, SCUBA_TOP = -3.82F, SCUBA_BOTTOM = 3.06F,
            SCUBA_FRONT = -5.38F, SCUBA_BACK = 0.42F;
    private static final float ASTRONAUT_VISOR_Z = -5.24F;
    private static final float FAN_SIDE_X = 4.42F, FAN_CENTER_Y = -1.12F, FAN_CENTER_Z = 0.8F;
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
    private final ModelPart parts = bake();
    private final ModelPart details = bakeHeadwearDetails();
    private final ModelPart astronaut = bakeAstronaut();

    private static ModelPart bake() {
        // Continuous crowns let the animated ears pass through without exposing the coat.
        Shape captain = new Shape()
                .box(INK, -3.52F, -3.22F, -5.02F, 7.04F, 0.56F, 2.22F)
                .box(INK, -3.20F, -3.52F, -3.95F, 6.40F, 0.82F, 4.31F)
                .box(IVORY, -3.10F, -4.90F, -4.07F, 6.20F, 1.42F, 4.34F)
                .box(WHITE, -2.68F, -5.18F, -3.73F, 5.36F, 0.37F, 2.38F)
                .box(GOLD, -0.43F, -4.77F, -4.22F, 0.86F, 0.88F, 0.17F);
        Shape mining = new Shape()
                .box(ORANGE, -3.48F, -3.45F, -4.7F, 6.96F, 0.65F, 5.21F)
                .box(GOLD, -3.06F, -4.72F, -3.96F, 6.12F, 1.35F, 4.26F)
                .box(GOLD, -2.2F, -5.26F, -3.05F, 4.4F, 0.54F, 1.76F);
        Shape scuba = scubaFrame();
        Shape aviatorCap = new Shape()
                .box(LEATHER, -3.15F, -4.35F, -3.9F, 6.3F, 1.5F, 4.0F)
                .box(SUEDE, -2.55F, -4.9F, -3.35F, 5.1F, 0.58F, 3.2F)
                .box(LEATHER, -3.38F, -3.15F, -2.9F, 0.62F, 3.25F, 2.65F)
                .box(LEATHER, 2.76F, -3.15F, -2.9F, 0.62F, 3.25F, 2.65F);
        aviatorCap.box(SUEDE, -3.45F, -0.28F, -2.45F, 0.7F, 0.54F, 1.6F)
                .box(SUEDE, 2.75F, -0.28F, -2.45F, 0.7F, 0.54F, 1.6F);
        addAviatorGoggles(aviatorCap);
        Shape netherGoggles = new Shape()
                .box(INK, -3.18F, -2.33F, -4.25F, 6.40F, 2.06F, 4.48F)
                .box(LENS, -2.86F, -2.05F, -4.43F, 2.42F, 1.48F, 0.27F)
                .box(LENS, 0.48F, -2.05F, -4.43F, 2.42F, 1.48F, 0.27F);
        Shape coolingVest = new Shape()
                .box(BLUE, -3.63F, -4.47F, -1.97F, 7.26F, 0.40F, 5.54F)
                .box(AQUA, -3.68F, -4.53F, -1.79F, 7.36F, 0.23F, 0.37F)
                .box(AQUA, -3.68F, -4.53F, 3.02F, 7.36F, 0.23F, 0.37F);
        for (int side : new int[]{-1, 1}) {
            coolingVest.side(BLUE, side, 3.43F, -4.46F, -1.97F, 0.35F, 6.28F, 5.54F)
                    .side(SILVER, side, 3.74F, -3.40F, -1.48F, 0.48F, 4.56F, 4.56F)
                    .side(INK, side, 4.20F, -3.12F, -1.20F, 0.12F, 4.0F, 4.0F)
                    .side(AQUA, side, 3.75F, -4.14F, -1.47F, 0.14F, 0.35F, 4.54F);
        }
        Shape fan = new Shape()
                .box(AQUA, -0.09F, -1.72F, -0.32F, 0.18F, 3.44F, 0.64F)
                .box(AQUA, -0.09F, -0.32F, -1.72F, 0.18F, 0.64F, 3.44F)
                .box(SILVER, -0.18F, -0.43F, -0.43F, 0.36F, 0.86F, 0.86F);
        // Adjacent swatches share one footprint so the cuff and sole sit flush.
        Shape boot = new Shape()
                .box(IVORY, -1.20F, 0.98F, -1.40F, 2.40F, 0.42F, 2.55F)
                .box(BLUE, -1.20F, 1.40F, -1.40F, 2.40F, 1.33F, 2.55F)
                .box(INK, -1.20F, 2.73F, -1.40F, 2.40F, 0.30F, 2.55F);
        Shape flipper = new Shape()
                .box(TEAL, -1.14F, 1.72F, -1.13F, 2.28F, 1.34F, 2.28F)
                .box(AQUA, -1.34F, 2.60F, -3.23F, 2.68F, 0.46F, 2.32F);
        Shape hose = new Shape().box(INK, -0.17F, -0.17F, 0, 0.34F, 0.34F, 1);
        Shape airTank = new Shape()
                .box(TEAL, -1.62F, -4.60F, -1.02F, 3.24F, 0.44F, 5.33F)
                .box(GOLD, -1.28F, -6.38F, -0.68F, 2.56F, 1.86F, 4.63F)
                .box(GOLD, -0.92F, -6.71F, -0.68F, 1.84F, 2.48F, 4.63F)
                .box(AMBER, -1.04F, -6.38F, 3.91F, 2.08F, 1.86F, 0.58F)
                .box(METAL, -0.79F, -6.23F, -1.26F, 1.58F, 1.57F, 0.64F)
                .box(SILVER, -0.42F, -5.93F, -1.67F, 0.84F, 0.87F, 0.45F)
                .box(RED, -0.30F, -6.50F, -1.42F, 0.60F, 0.32F, 0.58F)
                .box(INK, -1.32F, -6.42F, 1.88F, 2.64F, 1.92F, 0.54F)
                .box(INK, -0.94F, -6.76F, 1.88F, 1.88F, 0.40F, 0.54F)
                .box(SILVER, -0.27F, -6.87F, 1.81F, 0.54F, 0.20F, 0.68F);
        Shape scarfTail = new Shape()
                .box(RED, -0.30F, -0.55F, -0.15F, 0.60F, 1.10F, 3.83F)
                .box(IVORY, -0.30F, -0.55F, 3.68F, 0.60F, 1.10F, 0.55F)
                .box(RED, -0.30F, -0.55F, 4.23F, 0.60F, 1.10F, 0.32F);
        Shape explorer = new Shape()
                .box(SUEDE, -3.70F, -3.39F, -5.10F, 7.40F, 0.48F, 5.78F)
                .box(LEATHER, -3.08F, -3.94F, -4.02F, 6.16F, 0.57F, 4.32F)
                .box(SUEDE, -2.83F, -4.92F, -3.82F, 5.66F, 1.02F, 4.04F)
                .box(SUEDE, -2.62F, -5.22F, -3.51F, 1.78F, 0.34F, 2.16F)
                .box(SUEDE, 0.84F, -5.22F, -3.51F, 1.78F, 0.34F, 2.16F);
        Shape mouthMap = new Shape()
                .box(IVORY, -2.73F, 1.79F, -5.83F, 5.46F, 1.18F, 1.15F)
                .box(RED, -0.38F, 1.71F, -5.90F, 0.76F, 1.34F, 1.29F)
                .box(SUEDE, -2.76F, 2.08F, -5.55F, 5.52F, 0.60F, 0.58F)
                .box(IVORY, -2.78F, 2.24F, -5.40F, 5.56F, 0.28F, 0.28F);
        // A high center and upturned tips give the bicorne its silhouette around the ears.
        Shape pirate = new Shape()
                .box(INK, -3.14F, -3.95F, -4.00F, 6.28F, 1.64F, 4.38F)
                .box(GOLD, -3.16F, -4.08F, -0.59F, 6.32F, 0.21F, 1.00F)
                .box(INK, -4.25F, -3.79F, -4.45F, 8.50F, 1.09F, 1.45F)
                .box(INK, -2.46F, -4.50F, -4.46F, 4.92F, 0.72F, 2.06F)
                .box(INK, -1.70F, -5.18F, -4.47F, 3.40F, 0.69F, 2.08F)
                .box(GOLD, -1.72F, -5.36F, -4.51F, 3.44F, 0.25F, 0.60F)
                .box(INK, -2.81F, -1.72F, -4.18F, 1.96F, 1.80F, 0.31F)
                .box(IVORY, -0.78F, -4.92F, -4.55F, 1.56F, 1.04F, 0.12F)
                .box(IVORY, -0.48F, -3.88F, -4.54F, 0.96F, 0.39F, 0.12F);
        for (int side : new int[]{-1, 1}) {
            pirate.side(GOLD, side, 1.70F, -4.66F, -4.51F, 0.78F, 0.24F, 0.60F)
                    .side(GOLD, side, 2.46F, -3.98F, -4.51F, 1.18F, 0.26F, 0.60F)
                    .side(INK, side, 3.63F, -4.30F, -4.44F, 0.82F, 1.15F, 1.74F)
                    .side(GOLD, side, 3.61F, -4.48F, -4.50F, 0.86F, 0.27F, 1.82F)
                    .side(INK, side, 0.15F, -4.57F, -4.61F, 0.39F, 0.43F, 0.09F)
                    .side(IVORY, side, 0.53F, -3.44F, -4.55F, 0.54F, 0.24F, 0.12F)
                    .side(IVORY, side, 0.53F, -2.96F, -4.55F, 0.54F, 0.24F, 0.12F);
        }
        pirate.box(IVORY, -0.54F, -3.20F, -4.55F, 1.08F, 0.24F, 0.12F);
        Shape courier = new Shape()
                .box(BLUE, -3.125F, -3.45F, -4.00F, 6.25F, 0.45F, 4.25F)
                .box(INK, -3.125F, -3.00F, -5.25F, 6.25F, 0.40F, 5.50F);
        // A narrow leather bridge joins the two bags behind the shoulders.
        Shape harness = new Shape()
                .box(LEATHER, -3.78F, -4.74F, 0.54F, 7.56F, 0.54F, 1.16F);
        Shape bags = new Shape();
        Shape flaps = new Shape();
        for (int side : new int[]{-1, 1}) {
            harness.side(LEATHER, side, 3.48F, -4.70F, 0.54F, 0.50F, 2.50F, 1.16F)
                    .side(LEATHER, side, 5.02F, -2.02F, 0.76F, 0.33F, 1.85F, 0.72F)
                    .side(GOLD, side, 5.30F, -1.11F, 0.65F, 0.17F, 0.60F, 0.94F);
            bags.side(WHITE, side, 3.45F, -2.70F, -1.00F, 1.60F, 3.70F, 4.24F);
            flaps.side(WHITE, side, 3.44F, -2.98F, -1.14F, 1.79F, 1.30F, 4.52F);
        }
        MeshDefinition mesh = new MeshDefinition();
        harness.add(mesh, "harness");
        bags.add(mesh, "bags");
        flaps.add(mesh, "flaps");
        Shape engineer = new Shape()
                .box(INK, -3.24F, -2.25F, -3.90F, 0.25F, 0.65F, 4.35F)
                .box(INK, 2.99F, -2.25F, -3.90F, 0.25F, 0.65F, 4.35F)
                .box(INK, -3.24F, -2.25F, 0.20F, 6.48F, 0.65F, 0.25F)
                .box(GOLD, -0.64F, -2.33F, -4.05F, 1.28F, 0.61F, 0.46F);
        engineer.add(mesh, "engineer");
        captain.add(mesh, "captain");
        mining.add(mesh, "mining");
        scuba.add(mesh, "scuba");
        aviatorCap.add(mesh, "aviator");
        netherGoggles.add(mesh, "goggles");
        coolingVest.add(mesh, "cooling_vest");
        fan.add(mesh, "fan");
        boot.add(mesh, "boot");
        hose.add(mesh, "hose");
        mouthMap.add(mesh, "mouth_map");
        flipper.add(mesh, "flipper");
        airTank.add(mesh, "air_tank");
        // Wrap past the underside of the chest. The front pack only exposes the head.
        scarf(7.08F, -5.46F, 0.62F).add(mesh, "scarf");
        scarf(7.08F, -5.46F, 0.83F).add(mesh, "winter_scarf");
        scarf(5.02F, -5.54F, 0.70F).add(mesh, "packed_scarf");
        scarfTail.add(mesh, "scarf_tail");
        explorer.add(mesh, "explorer");
        pirate.add(mesh, "pirate");
        courier.add(mesh, "courier");
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    private static Shape scarf(float height, float frontZ, float bandDepth) {
        // Start just behind the chest face at -5.50 so only the rim shows. The pack has no chest mesh.
        float stripeZ = frontZ + bandDepth;
        return new Shape()
                .box(RED, -3.54F, -4.29F, frontZ, 7.08F, height, bandDepth)
                .box(IVORY, -3.54F, -4.29F, stripeZ, 7.08F, height, 0.18F)
                .box(RED, -3.54F, -4.29F, stripeZ + 0.18F, 7.08F, height, 0.18F)
                .box(RED, 3.50F, -3.62F, -5.46F, 0.96F, 1.32F, 1.08F);
    }

    private static ModelPart bakeAstronaut() {
        MeshDefinition mesh = new MeshDefinition();
        // Both the walking and carried ears pass through the continuous white crown.
        mesh.getRoot().addOrReplaceChild("helmet", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-3.94F, -3.80F, -5.32F, 7.88F, 0.30F, 5.74F)
                .texOffs(0, 28).addBox(-3.94F, 2.78F, -5.32F, 7.88F, 0.46F, 5.74F)
                .texOffs(34, 20).addBox(-3.94F, -3.50F, -5.32F, 0.53F, 6.28F, 5.74F)
                .texOffs(34, 20).addBox(3.41F, -3.50F, -5.32F, 0.53F, 6.28F, 5.74F)
                .texOffs(0, 36).addBox(-3.94F, -3.50F, 0.41F, 7.88F, 6.28F, 0.50F)
                .texOffs(0, 55).addBox(-3.74F, 2.88F, -5.39F, 7.48F, 0.21F, 0.14F)
                .texOffs(20, 55).addBox(3.88F, -2.48F, -2.12F, 0.60F, 2.15F, 2.26F)
                .texOffs(0, 55).addBox(4.42F, -2.11F, -1.63F, 0.16F, 1.34F, 1.30F)
                .texOffs(20, 55).addBox(3.86F, -2.87F, -1.47F, 0.64F, 0.44F, 0.90F)
                .texOffs(0, 55).addBox(4.06F, -4.90F, -1.18F, 0.26F, 2.08F, 0.30F)
                .texOffs(40, 55).addBox(3.84F, -5.32F, -1.39F, 0.70F, 0.48F, 0.72F), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("suit", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -4.25F, -5.5F, 7, 7, 11, new CubeDeformation(0.16F))
                .texOffs(35, 44).addBox(-1.5F, -0.4F, -6F, 3, 2, 1), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("life_support", CubeListBuilder.create()
                .texOffs(35, 36).addBox(-2.5F, -6.12F, 0.35F, 5, 2, 5), PartPose.ZERO);
        CubeDeformation bootPadding = new CubeDeformation(0.15F, 0.01F, 0.15F);
        mesh.getRoot().addOrReplaceChild("boot", CubeListBuilder.create().texOffs(24, 36)
                .addBox(-1, 0, -1, 2, 3, 2, bootPadding), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("front_boot", CubeListBuilder.create().texOffs(24, 44)
                .addBox(-1, 0, -1, 2, 3, 2, bootPadding), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    private static Shape scubaFrame() {
        float rail = 0.16F;
        float width = SCUBA_HALF_WIDTH * 2;
        float height = SCUBA_BOTTOM - SCUBA_TOP;
        float depth = SCUBA_BACK - SCUBA_FRONT;
        float[] sides = {-SCUBA_HALF_WIDTH, SCUBA_HALF_WIDTH};
        float[] levels = {SCUBA_TOP, SCUBA_BOTTOM};
        float[] ends = {SCUBA_FRONT, SCUBA_BACK};
        Shape frame = new Shape();
        for (float x : sides) {
            for (float y : levels) {
                frame.box(LENS, x - rail / 2, y - rail / 2, SCUBA_FRONT, rail, rail, depth);
            }
            for (float z : ends) {
                frame.box(LENS, x - rail / 2, SCUBA_TOP, z - rail / 2, rail, height, rail);
            }
        }
        for (float y : levels) {
            for (float z : ends) {
                // Leave the neck opening clear even when the dog tips its nose down.
                if (y == SCUBA_BOTTOM && z == SCUBA_BACK) {
                    for (float x : new float[]{-SCUBA_HALF_WIDTH, SCUBA_HALF_WIDTH - 0.65F}) {
                        frame.box(LENS, x, y - rail / 2, z - rail / 2, 0.65F, rail, rail);
                    }
                } else {
                    frame.box(LENS, -SCUBA_HALF_WIDTH, y - rail / 2, z - rail / 2, width, rail, rail);
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            float moduleX = side < 0 ? -SCUBA_HALF_WIDTH - 0.52F : SCUBA_HALF_WIDTH - 0.12F;
            float ventX = side < 0 ? moduleX - 0.08F : moduleX + 0.60F;
            frame.box(TEAL, moduleX, 1.22F, -2.38F, 0.64F, 1.82F, 2.1F)
                    .box(AQUA, ventX, 1.63F, -2.09F, 0.12F, 0.28F, 1.52F)
                    .box(METAL, ventX, 2.15F, -2.09F, 0.12F, 0.24F, 1.52F);
        }
        return frame;
    }

    // Each detail is painted directly on its supporting cube, at eight texels per model unit.
    private static ModelPart bakeHeadwearDetails() {
        MeshDefinition mesh = new MeshDefinition();
        var frames = CubeListBuilder.create();
        for (float x : new float[]{-2.93F, 0.57F}) {
            frames.texOffs(0, 0).addBox(x, -2.9F, -4.25F, 2.36F, 2.05F, 0.67F);
        }
        mesh.getRoot().addOrReplaceChild("engineer", frames, PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("mining", CubeListBuilder.create().texOffs(8, 0)
                .addBox(-1.35F, -4.95F, -4.85F, 2.7F, 1.9F, 1.3F), PartPose.ZERO);
        // Keep the envelope UVs while fitting the flat crown to the 6.25 by 4.25 band.
        mesh.getRoot().addOrReplaceChild("courier", CubeListBuilder.create().texOffs(0, 6)
                .addBox(-3.31F, -4.52F, -3.365F, 6.62F, 1.07F, 2.98F,
                        new CubeDeformation(-0.185F, 0, 0.635F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 16).bakeRoot();
    }

    private static void addAviatorGoggles(Shape shape) {
        for (float x : new float[]{-2.93F, 0.57F}) {
            shape.box(INK, x, -2.9F, -4.25F, 2.36F, 2.05F, 0.67F)
                    .box(LENS, x + 0.31F, -2.60F, -4.42F, 1.74F, 1.45F, 0.3F)
                    .box(IVORY, x + 0.51F, -2.46F, -4.46F, 0.63F, 0.23F, 0.07F);
        }
        shape.box(INK, -0.64F, -2.33F, -4.05F, 1.28F, 0.61F, 0.46F);
    }

    void submit(String part, PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay) {
        collector.submitModelPart(parts.getChild(part), pose, RenderTypes.entityCutout(ATLAS), light, overlay, null);
        if (details.hasChild(part)) {
            collector.submitModelPart(details.getChild(part), pose, RenderTypes.entityCutout(HEADWEAR_DETAILS), light, overlay, null);
        }
    }

    void submitAstronaut(String part, PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay) {
        collector.submitModelPart(astronaut.getChild(part), pose, RenderTypes.entityCutout(ASTRONAUT_ATLAS), light, overlay, null);
    }

    void submitSaddlebags(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay,
                          FrenchieRenderState state) {
        submit("harness", pose, collector, light, overlay);
        submitDyed("bags", pose, collector, light, overlay, state.bagColor);
        submitDyed("flaps", pose, collector, light, overlay, state.flapColor);
    }

    private void submitDyed(String name, PoseStack pose, OrderedSubmitNodeCollector collector,
                            int light, int overlay, int color) {
        var part = parts.getChild(name);
        var layer = RenderTypes.entityCutout(ATLAS);
        //? if >=26.3 {
        /*collector.submitModelPart(part, pose, layer, light, overlay, null, color, 0);
        *///?} else if >=26.1 {
        collector.submitModelPart(part, pose, layer, light, overlay, null, false, false, color, null, 0);
        //?} else {
        /*part.render(pose, collector.buffers().getBuffer(layer), light, overlay, color);
        *///?}
    }

    void submitCoolingPack(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay, float angle) {
        submit("cooling_vest", pose, collector, light, overlay);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * FAN_SIDE_X / 16, FAN_CENTER_Y / 16, FAN_CENTER_Z / 16);
            rotateX(pose, side * angle);
            submit("fan", pose, collector, light, overlay);
            pose.popPose();
        }
    }

    public void submitHeadwear(AdventureOutfit outfit, PoseStack poses, SubmitNodeCollector collector,
                               int light, int overlay) {
        var solid = collector.order(2);
        switch (outfit) {
            case CAPTAIN -> submit("captain", poses, solid, light, overlay);
            case MINING -> submit("mining", poses, solid, light, overlay);
            case NETHER -> submit("goggles", poses, solid, light, overlay);
            case SCUBA -> submitScuba(poses, collector, light, overlay);
            case ASTRONAUT -> submitSpaceHelmet(poses, collector, light, overlay);
            case AVIATOR -> {
                poses.pushPose();
                poses.translate(0, 1F / 16, 0);
                submit("aviator", poses, solid, light, overlay);
                poses.popPose();
            }
            case NONE, WINTER -> {}
        }
    }

    void submitLampGlow(PoseStack poses, SubmitNodeCollector collector, int overlay) {
        collector.order(3).submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(ATLAS), (pose, vertices) -> {
            // Match the painted 16 x 10 rim and 10 x 6 lens at eight texels per model unit.
            // The emissive pass ignores the lightmap. Keep the dark housing under normal lighting.
            glassQuad(pose, vertices, 0, overlay, -1F, -4.625F, 1F, -3.375F, -4.86F, 0x55FFB747);
            glassQuad(pose, vertices, 0, overlay, -0.625F, -4.375F, 0.625F, -3.625F, -4.87F, 0xF2FFF3BF);
        });
    }

    private void submitScuba(PoseStack poses, SubmitNodeCollector collector, int light, int overlay) {
        var solid = collector.order(2);
        submit("scuba", poses, solid, light, overlay);
        collector.order(3).submitCustomGeometry(poses, RenderTypes.entityTranslucent(ATLAS, false),
                (pose, vertices) -> drawScubaGlass(pose, vertices, light, overlay));
    }

    private void submitSpaceHelmet(PoseStack poses, SubmitNodeCollector collector, int light, int overlay) {
        var solid = collector.order(2);
        submitAstronaut("helmet", poses, solid, light, overlay);
        collector.order(3).submitCustomGeometry(poses, RenderTypes.entityTranslucent(ATLAS, false),
                (pose, vertices) -> drawAstronautVisor(pose, vertices, light, overlay));
    }

    private static void drawScubaGlass(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay) {
        scubaPane(pose, vertices, light, overlay, Direction.NORTH, 0, 3, 2, 1);
        scubaPane(pose, vertices, light, overlay, Direction.SOUTH, 4, 5, 6, 7);
        scubaPane(pose, vertices, light, overlay, Direction.WEST, 0, 4, 7, 3);
        scubaPane(pose, vertices, light, overlay, Direction.EAST, 1, 2, 6, 5);
        scubaPane(pose, vertices, light, overlay, Direction.DOWN, 0, 1, 5, 4);
        scubaPane(pose, vertices, light, overlay, Direction.UP, 3, 7, 6, 2);
        // Stepped highlights give the flat pane a pixelated reflection.
        glassQuad(pose, vertices, light, overlay, -3.48F, -3.40F, -2.03F, -3.02F, SCUBA_FRONT - 0.02F, 0x76E6F9FF);
        glassQuad(pose, vertices, light, overlay, -3.48F, -3.02F, -3.05F, -2.41F, SCUBA_FRONT - 0.02F, 0x64E6F9FF);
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

    private static void glassQuad(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay,
                                  float left, float top, float right, float bottom, float z, int color) {
        glassVertex(pose, vertices, light, overlay, left, top, z, 0, 0, -1, color);
        glassVertex(pose, vertices, light, overlay, left, bottom, z, 0, 0, -1, color);
        glassVertex(pose, vertices, light, overlay, right, bottom, z, 0, 0, -1, color);
        glassVertex(pose, vertices, light, overlay, right, top, z, 0, 0, -1, color);
    }

    private static void drawAstronautVisor(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay) {
        glassQuad(pose, vertices, light, overlay, -3.42F, -3.51F, 3.42F, 2.79F, ASTRONAUT_VISOR_Z, 0x4DA8D9FF);
        glassQuad(pose, vertices, light, overlay, -3.12F, -3.22F, -1.65F, -2.86F, ASTRONAUT_VISOR_Z - 0.02F, 0x92EBF5FF);
        glassQuad(pose, vertices, light, overlay, -3.12F, -2.86F, -2.74F, -2.32F, ASTRONAUT_VISOR_Z - 0.02F, 0x79EBF5FF);
    }

    private static void glassVertex(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay,
                                    float x, float y, float z, float nx, float ny, float nz, int color) {
        // Sample the white swatch. Vertex color carries the tint and transparency.
        vertices.addVertex(pose, x / 16, y / 16, z / 16).setColor(color).setUv(0.87F, 0.87F)
                .setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private record Point(float x, float y, float z) {}

    void submitWinterScarf(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay) {
        submit("winter_scarf", pose, collector, light, overlay);
        submitScarfTail(pose, collector, light, overlay, 0, false);
    }

    void submitScarf(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay,
                     float age, boolean flying) {
        submit("scarf", pose, collector, light, overlay);
        submitScarfTail(pose, collector, light, overlay, age, flying);
    }

    public void submitPackedScarf(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay,
                                  float age, boolean flying) {
        submit("packed_scarf", pose, collector, light, overlay);
        submitScarfTail(pose, collector, light, overlay, age, flying);
    }

    private void submitScarfTail(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay,
                                 float age, boolean flying) {
        pose.pushPose();
        pose.translate(3.98F / 16, -2.96F / 16, -4.60F / 16);
        rotateY(pose, flying ? 0.31F : 0.10F);
        rotateX(pose, flying ? -0.12F + 0.16F * Mth.sin(age * 0.41F) : -0.55F);
        submit("scarf_tail", pose, collector, light, overlay);
        pose.popPose();
    }

    void submitHose(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay, Vector3f port) {
        // Start at the tank valve, arc over the shoulder and follow the moving helmet fitting.
        Vector3f valve = new Vector3f(0, -5.52F, -1.58F);
        Vector3f elbow = new Vector3f(3.25F, -5.40F, -2.10F);
        Vector3f bend = new Vector3f(Math.max(4.34F, port.x + 0.18F), -3.71F, -3.85F);
        hoseSection(pose, collector, light, overlay, valve, elbow);
        hoseSection(pose, collector, light, overlay, elbow, bend);
        hoseSection(pose, collector, light, overlay, bend, port);
    }

    private void hoseSection(PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay,
                             Vector3f from, Vector3f to) {
        float x = to.x - from.x, y = to.y - from.y, z = to.z - from.z;
        pose.pushPose();
        pose.translate(from.x / 16, from.y / 16, from.z / 16);
        rotateY(pose, (float) Math.atan2(x, z));
        rotateX(pose, (float) Math.atan2(-y, Math.hypot(x, z)));
        pose.translate(0, 0, -0.11F / 16);
        pose.scale(1, 1, from.distance(to) + 0.22F);
        submit("hose", pose, collector, light, overlay);
        pose.popPose();
    }

    static void rotateX(PoseStack pose, float radians) {
        //? if <26.3 {
        pose.mulPose(Axis.XP.rotation(radians));
        //?} else {
        /*pose.rotate(Axis.XP.rotation(radians));
        *///?}
    }

    static void rotateY(PoseStack pose, float radians) {
        //? if <26.3 {
        pose.mulPose(Axis.YP.rotation(radians));
        //?} else {
        /*pose.rotate(Axis.YP.rotation(radians));
        *///?}
    }

    private static final class Shape {
        private final CubeListBuilder cubes = CubeListBuilder.create();

        Shape side(int swatch, int side, float x, float y, float z, float width, float height, float depth) {
            return box(swatch, side > 0 ? x : -x - width, y, z, width, height, depth);
        }

        Shape box(int swatch, float x, float y, float z, float width, float height, float depth) {
            cubes.texOffs(32 * (swatch % 4), 32 * (swatch / 4)).addBox(x, y, z, width, height, depth);
            return this;
        }

        void add(MeshDefinition mesh, String name) {
            mesh.getRoot().addOrReplaceChild(name, cubes, PartPose.ZERO);
        }
    }
}
