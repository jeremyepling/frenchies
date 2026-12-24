package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieModel;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static net.j40climb.frenchies.playtest.AdventureSwimPlaytest.pose;
import static net.j40climb.frenchies.playtest.AdventureSwimPlaytest.state;
import static net.j40climb.frenchies.playtest.Playtest.require;

@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT)
public final class SwimClient {
    private static final String ROLE = System.getProperty("frenchies.swimTest.client");
    private static FrenchieModel model;
    private static FrenchieEntity tracked;
    private static boolean surface;
    private static boolean blended;
    private static int airTicks;
    private static int riseTicks;
    private static boolean finished;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) throws IOException {
        if (ROLE == null) return;
        var mc = Minecraft.getInstance();
        Path directory = mc.gameDirectory.toPath().toAbsolutePath().normalize();
        if (Files.exists(directory.resolveSibling("phase-1.result"))) {
            mc.stop();
            return;
        }
        if (finished || mc.level == null || mc.player == null) return;
        var entity = mc.level.getEntity(SwimServer.DOG);
        if ("Owner".equals(ROLE)) {
            if (!(entity instanceof FrenchieEntity dog)) return;
            if (!surface && dog.isSwimming() && dog.adventureOutfit() == AdventureOutfit.CAPTAIN) {
                Files.writeString(directory.resolve("surface"), "captain");
                surface = true;
            } else if (surface && dog.adventureOutfit() == AdventureOutfit.SCUBA && dog.diveAmount(0F) == 1F) {
                Files.writeString(directory.resolve("dive"), "scuba");
                finished = true;
            }
            return;
        }
        try {
            if (tracked != null) require(entity == tracked, "Visitor lost the original swimmer");
            if (!(entity instanceof FrenchieEntity dog) || dog.tickCount == 0) return;
            mc.player.lookAt(Anchor.EYES, dog.getBoundingBox().getCenter());
            // Never wait for scuba, a loaded screen or a level pose. A replay would settle in eight ticks.
            if (tracked == null) {
                require(dog.tickCount == 1, "Missed the visitor's first swimmer tick: " + dog.tickCount);
                model = new FrenchieModel(mc.getEntityModels().bakeLayer(FrenchieModel.FRENCHIE));
                for (float partial : new float[]{0F, 0.5F, 1F}) {
                    var state = state(mc, dog, partial);
                    require(state.isSwimming && state.outfit == AdventureOutfit.SCUBA && !state.hasVest
                                    && state.diveAmount == 1F,
                            "First visitor tick at " + partial + ": " + state.outfit + ", dive=" + state.diveAmount);
                    var pose = pose(model, state);
                    require(Math.abs(pose.bodyPitch()) < 0.03F && Math.abs(pose.headPitch()) < 0.03F,
                            "Visitor saw a tilted diver on tick one: " + pose);
                }
                tracked = dog;
                Files.writeString(directory.resolve("first"), "tick=1 scuba dive=1 level");
                return;
            }
            // Like adventureswim, sample the stroke in water. The float goal can bob clear of
            // the waterline. An airborne tick cannot establish either interpolation or recovery.
            if (!dog.isSwimming()) airTicks++;
            require(++riseTicks <= 240, "No return to nose-up captain within 240 visitor ticks");
            if (!dog.isSwimming()) return;
            if (!blended && AdventureSwimPlaytest.blended(mc, dog, model, false)) {
                blended = true;
                Files.writeString(directory.resolve("blend"), observation(dog));
            }
            var state = state(mc, dog, 0.5F);
            if (state.outfit != AdventureOutfit.CAPTAIN || state.diveAmount > 0.01F) return;
            require(blended, "Visitor reached captain without interpolated dive amount and pitch");
            var pose = pose(model, state);
            require(!state.eyesUnderwater && state.hasVest && pose.bodyPitch() < -0.07F,
                    "Expected nose-up captain with vest, got eyesUnderwater=" + state.eyesUnderwater
                            + ", vest=" + state.hasVest + ", pose=" + pose);
            Files.writeString(directory.resolve("resurfaced"), observation(dog));
            finished = true;
        } catch (AssertionError | RuntimeException failure) {
            Files.writeString(directory.resolve("failure"), failure
                    + (entity instanceof FrenchieEntity dog ? " " + observation(dog) : " missing swimmer"));
            finished = true;
        }
    }

    private static String observation(FrenchieEntity dog) {
        return "tick=" + dog.tickCount + ", pos=" + dog.position() + ", swimming=" + dog.isSwimming()
                + ", outfit=" + dog.adventureOutfit() + ", dive=" + dog.diveAmount(0F) + " -> " + dog.diveAmount(1F)
                + ", blended=" + blended + ", ticks out of water=" + airTicks;
    }
}
