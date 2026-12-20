//? if <26.1 && neoforge {
/*package net.j40climb.frenchies.playtest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfitPreview;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsPlatform;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.DoubleSummaryStatistics;
import java.util.Set;

final class LegacyBackpackVisualPlaytest {
    private static final BlockPos WHEEL = new BlockPos(-45, 64, 26);
    private static final float STATIONARY_SPEED = 0.01F;
    private static final Vec3 REAR = new Vec3(1.42, 0.63, 1.15);
    private static final Vec3 EXPLORER_VIEW = new Vec3(1.35, 0.55, 1.60);
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("frenchies",
            "textures/entity/frenchie/adventure_outfits.png");

    static void steps(Playtest t, int[] id) {
        if (LogisticsPlatform.available()) wheel(t, id);
        t.server("Return Pip to the pen and prepare a village explorer map", owner -> {
            // The sleeping portrait left a bed between Pip and the rear camera.
            var pillow = new BlockPos(-1, 201, 0);
            owner.serverLevel().removeBlock(pillow, false);
            owner.serverLevel().removeBlock(pillow.south(), false);
            var dog = (FrenchieEntity) owner.level().getEntity(id[0]);
            dog.setNoAi(true);
            dog.snapTo(0.5, 201, 0.5, 180, 0);
            dog.setDeltaMovement(Vec3.ZERO);
            owner.teleportTo(owner.serverLevel(), 2.25, 201, 1.75, Set.of(), 125, 20, true);
            var map = MapItem.create(owner.serverLevel(), 0, 0, (byte) 2, true, true);
            MapItemSavedData.addTargetDecoration(map, new BlockPos(47, 64, 81), "+", MapDecorationTypes.PLAINS_VILLAGE);
            owner.setItemInHand(InteractionHand.MAIN_HAND, map);
        });
        t.client("Restore the owner's interaction camera", mc -> mc.setCameraEntity(mc.player));
        t.awaitClient("Wait for the explorer map in the owner's hand", mc -> mc.player.getMainHandItem().is(Items.FILLED_MAP));
        BackpackPlaytest.clickDog(t, id, false);
        t.awaitClient("Render the explorer outfit with Pip's backpack", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || dog.explorerOutfit() != ExplorerOutfit.EXPLORER || dog.adventureOutfit() != AdventureOutfit.NONE
                    || dog.backpackAppearance().isEmpty()) return false;
            verifyExplorerGear(mc, dog, true);
            BackpackPlaytest.frame(mc, id[0], EXPLORER_VIEW);
            return true;
        });
        t.settleFrames(2);
        t.screenshot("legacy-explorer-with-backpack", mc -> BackpackPlaytest.frame(mc, id[0], EXPLORER_VIEW));
        t.server("Remove Pip's backpack while keeping the active village map",
                owner -> ((FrenchieEntity) owner.level().getEntity(id[0])).backpack().remove(owner));
        t.awaitClient("Verify Explorer keeps the hat and mouth map after backpack removal", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || !dog.backpackAppearance().isEmpty() || dog.explorerOutfit() != ExplorerOutfit.EXPLORER
                    || dog.adventureOutfit() != AdventureOutfit.NONE) return false;
            verifyExplorerGear(mc, dog, false);
            return true;
        });
        t.settleFrames(2);
        t.screenshot("legacy-explorer-with-mouth-map", mc -> BackpackPlaytest.frame(mc, id[0], EXPLORER_VIEW));
        t.server("Give Pip a treasure map to select Pirate gear", owner -> {
            var map = MapItem.create(owner.serverLevel(), 0, 0, (byte) 2, true, true);
            MapItemSavedData.addTargetDecoration(map, new BlockPos(47, 64, 81), "+", MapDecorationTypes.RED_X);
            owner.setItemInHand(InteractionHand.MAIN_HAND, map);
            var dog = (FrenchieEntity) owner.level().getEntity(id[0]);
            Playtest.require(dog.mobInteract(owner, InteractionHand.MAIN_HAND).consumesAction(), "Pip rejected the treasure map");
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        t.awaitClient("Verify Pirate keeps its black hat and patch and trades the satchel for a mouth map", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || dog.explorerOutfit() != ExplorerOutfit.PIRATE || dog.adventureOutfit() != AdventureOutfit.NONE) return false;
            var emptyMouth = render(mc, dog).outfit;
            var occupiedMouth = renderWithBundle(mc, dog);
            Playtest.require(emptyMouth.ink > 0 && occupiedMouth.ink == emptyMouth.ink && emptyMouth.hat == 0,
                    "Expected black Pirate headwear instead of the brown Explorer brim: " + emptyMouth + " / " + occupiedMouth);
            verifyMouthMap(emptyMouth, occupiedMouth, false);
            BackpackPlaytest.frame(mc, id[0], EXPLORER_VIEW);
            return true;
        });
        t.settleFrames(2);
        t.screenshot("legacy-pirate-with-mouth-map", mc -> BackpackPlaytest.frame(mc, id[0], EXPLORER_VIEW));
        t.client("Verify the Pirate route map survives a Captain hat while the mouth is free", mc -> {
            var dog = (FrenchieEntity) mc.level.getEntity(id[0]);
            AdventureOutfitPreview.apply(dog, AdventureOutfit.CAPTAIN);
            try {
                verifyMouthMap(render(mc, dog).outfit, renderWithBundle(mc, dog), false);
            } finally {
                AdventureOutfitPreview.apply(dog, AdventureOutfit.NONE);
            }
        });
    }

    private static void verifyExplorerGear(Minecraft mc, FrenchieEntity dog, boolean backpack) {
        var emptyMouth = render(mc, dog).outfit;
        var occupiedMouth = renderWithBundle(mc, dog);
        Playtest.require(emptyMouth.hat > 0 && occupiedMouth.hat == emptyMouth.hat && emptyMouth.ink == 0,
                "Expected the brown Explorer hat with either mouth state: " + emptyMouth + " / " + occupiedMouth);
        verifyMouthMap(emptyMouth, occupiedMouth, backpack);
    }

    private static void verifyMouthMap(Outfit emptyMouth, Outfit occupiedMouth, boolean backpack) {
        Playtest.require(emptyMouth.redDetail > 0 && occupiedMouth.redDetail == 0,
                "Expected the map band only with a free mouth and no satchel: " + emptyMouth + " / " + occupiedMouth);
        Playtest.require((emptyMouth.saddlebags > 0) == backpack && occupiedMouth.saddlebags == emptyMouth.saddlebags,
                "Saddlebags did not match backpack equipment: " + emptyMouth + " / " + occupiedMouth);
    }

    private static Outfit renderWithBundle(Minecraft mc, FrenchieEntity dog) {
        Playtest.require(dog.getMouthItem().isEmpty(), "The portrait needs an empty mouth for its control");
        dog.syncParcel(new ItemStack(Items.BUNDLE));
        try {
            return render(mc, dog).outfit;
        } finally {
            dog.syncParcel(ItemStack.EMPTY);
        }
    }

    private static void wheel(Playtest t, int[] id) {
        t.server("Bring Pip to the Field Day wheel and select him on the whistle", owner -> {
            var dog = (FrenchieEntity) owner.level().getEntity(id[0]);
            dog.setNoAi(true);
            dog.snapTo(-46.5, 64, 26.5, 0, 0);
            dog.setDeltaMovement(Vec3.ZERO);
            owner.teleportTo(owner.serverLevel(), -47.5, 64, 26.5, Set.of(), -90, 20, true);
            CompanionRoster.tamed(owner, dog);
            Playtest.require(CompanionRoster.select(owner, dog.getUUID()), "Could not select Pip on the whistle");
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get()));
        });
        t.awaitClient("Track Pip and the owner beside the Field Day wheel", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog
                        && WHEEL.closerToCenterThan(dog.position(), 3)
                        && WHEEL.closerToCenterThan(mc.player.position(), 4)
                        && dog.walkAnimation.speed(0.5F) < STATIONARY_SPEED);
        t.server("Use the whistle on the Field Day wheel", owner -> {
            useWhistle(owner);
            var dog = (FrenchieEntity) owner.level().getEntity(id[0]);
            Playtest.require(dog.runningOnWheel() && dog.exerciseRpm() > 0, "The Field Day wheel did not take Pip as its runner");
        });
        sampleWheel(t, id, true);
        t.screenshot("legacy-wheel-running", mc -> BackpackPlaytest.frame(mc, id[0], REAR));
        t.server("Use the whistle again to release Pip and stop the wheel", LegacyBackpackVisualPlaytest::useWhistle);
        sampleWheel(t, id, false);
        t.screenshot("legacy-wheel-stopped", mc -> BackpackPlaytest.frame(mc, id[0], REAR));
    }

    private static void useWhistle(ServerPlayer owner) {
        owner.gameMode.useItemOn(owner, owner.serverLevel(), owner.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(WHEEL).add(-0.5, 0, 0), Direction.WEST, WHEEL, false));
    }

    private static void sampleWheel(Playtest t, int[] id, boolean running) {
        t.awaitClient(running ? "Track Pip running on the wheel" : "Track Pip after the wheel stops",
                mc -> mc.level.getEntity(id[0]) instanceof FrenchieEntity dog
                        && dog.runningOnWheel() == running && (dog.exerciseRpm() > 0) == running);
        t.settleFrames(8);
        int[] readinessChecks = {0};
        t.awaitClient("Wait for movement-derived gait to settle at the wheel", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            float speed = dog.walkAnimation.speed(0.5F);
            Playtest.require(++readinessChecks[0] < 80,
                    "Vanilla gait speed did not settle: " + speed + " at " + dog.position());
            return speed < STATIONARY_SPEED;
        });
        var samples = new DoubleSummaryStatistics();
        t.awaitClient(running ? "Verify stationary wheel running swings the front leg" : "Verify the stopped wheel has no running gait", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            Playtest.require(dog.runningOnWheel() == running
                            && dog.walkAnimation.speed(0.5F) < STATIONARY_SPEED
                            && dog.position().subtract(Vec3.atCenterOf(WHEEL)).horizontalDistanceSqr() < 0.0025,
                    "Pip moved or the wheel changed state during the pose samples");
            BackpackPlaytest.frame(mc, id[0], REAR);
            samples.accept(render(mc, dog).frontLegPitch);
            if (samples.getCount() < 20) return false;
            double swing = samples.getMax() - samples.getMin();
            Playtest.require(running ? swing > 0.15 : swing < 0.02,
                    "Front leg pitch range was " + swing + " radians with wheel running=" + running);
            return true;
        });
    }

    private static Frame render(Minecraft mc, FrenchieEntity dog) {
        var renderer = (FrenchieRenderer) mc.getEntityRenderDispatcher().getRenderer(dog);
        var outfitType = RenderType.entityCutout(ATLAS);
        var outfit = new OutfitVertices();
        var other = new OutfitVertices();
        renderer.render(dog, dog.getYRot(), 0.5F, new PoseStack(),
                type -> type == outfitType ? outfit : other, 0xF000F0);
        var leg = renderer.getModel().root().getChild("root").getChild("body").getChild("leg_front_left");
        return new Frame(leg.xRot, new Outfit(outfit.hat, outfit.ink, outfit.redDetail, outfit.saddlebags));
    }

    private record Frame(float frontLegPitch, Outfit outfit) {}

    private record Outfit(int hat, int ink, int redDetail, int saddlebags) {}

    private static final class OutfitVertices implements VertexConsumer {
        private int hat, ink, redDetail, saddlebags;

        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) {
            // The Explorer brim reaches farther across the suede swatch than the mouth roll.
            // Ink identifies the Pirate headwear. Red detects the map band and any old satchel.
            // Saddlebag cube UVs extend at least four pixels down the white swatch.
            // The Captain crown and former satchel details use only the top of that swatch.
            if (u >= 45F / 128 && u < 0.50F && v >= 0.50F && v < 0.75F) hat++;
            if (u < 0.25F && v < 0.25F) ink++;
            if (u >= 0.75F && v >= 0.25F && v < 0.50F) redDetail++;
            if (u >= 100F / 128 && v >= 100F / 128) saddlebags++;
            return this;
        }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    }
}
*///?}
