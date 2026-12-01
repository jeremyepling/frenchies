package net.j40climb.frenchies.test;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.equipment.hats.EntityHats;
import net.j40climb.frenchies.Frenchies;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.CLIENT)
public final class CreateConductorCapture {
    private record Step(String name, Function<Minecraft, CompletableFuture<Boolean>> action) {}

    private static final long STEP_TIMEOUT = Duration.ofSeconds(45).toNanos();
    private static CreateConductorCapture active;
    private final Path directory;
    private final Deque<Step> steps = new ArrayDeque<>();
    private CompletableFuture<Boolean> pending;
    private long deadline = System.nanoTime() + Duration.ofSeconds(120).toNanos();
    private boolean finished;
    private CreateConductorGameTests.Run course;
    private int dogId;
    private int readyFrames;

    private CreateConductorCapture(Path directory) {
        this.directory = directory;
        client("Open the disposable world", mc -> {
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null
                    || mc.gui.screen() != null) return false;
            try {
                require(mc.gameDirectory.toPath().toRealPath().equals(directory.toRealPath()), "Wrong game directory");
                require(mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toRealPath()
                        .equals(directory.resolve("saves/playtest").toRealPath()), "Wrong copied world");
            } catch (IOException e) {
                throw new IllegalStateException("Cannot verify isolated capture world", e);
            }
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            return true;
        });
        serverWait("Wait for the player to load", player -> player.connection.hasClientLoaded());
        captureCourse(false);
        captureCourse(true);
    }

    private void captureCourse(boolean frenchie) {
        String label = frenchie ? "frenchie" : "wolf";
        BlockPos origin = new BlockPos(frenchie ? 196 : 180, 200, 180);
        server(label + " track", player -> {
            var level = player.level().getServer().overworld();
            level.getServer().setWeatherParameters(6000, 0, false, false);
            var clock = level.dimensionType().defaultClock().orElseThrow();
            require(level.getServer().clockManager().moveToTimeMarker(clock, ClockTimeMarkers.NOON)
                    != ServerClockManager.MoveResult.NO_TIME_MARKER_FOUND, "Overworld lacks a noon time marker");
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.teleportTo(level, origin.getX() + 8.5, origin.getY() + 1, origin.getZ() + 9.5,
                    Set.of(), 90, 0, true);
            course = new CreateConductorGameTests.Run(player, origin, frenchie, CreateConductorCapture::require);
            course.layTrack();
        });
        server(label + " station bound to rails", player -> course.placeStations());
        serverWait(label + " stations attached to the graph", player -> course.stationsReady());
        server(label + " boarded using lead and seat", player -> course.seatDog());
        server(label + " train assembled", player -> course.assemble());
        serverWait(label + " conductor active in both directions", player -> course.aboard()
                && course.train.hasForwardConductor() && course.train.hasBackwardConductor());
        server(label + " fixed dockside camera", player -> {
            var dog = course.dog;
            dog.setNoAi(true);
            dogId = dog.getId();
            dog.setYRot(-90);
            dog.setYHeadRot(-90);
            dog.setYBodyRot(-90);
            Vec3 cameraFeet = dog.position().add(2.45, -1.0, 0.65);
            var platform = BlockPos.containing(cameraFeet).below();
            player.level().setBlockAndUpdate(platform, Blocks.STONE.defaultBlockState());
            player.teleportTo(player.level(), cameraFeet.x, platform.getY() + 1, cameraFeet.z,
                    Set.of(), 90, 0, true);
        });
        frame(label + "-before-schedule", false);
        server(label + " hands the conductor a schedule", player -> course.handOverStationarySchedule());
        frame(label + "-with-schedule", true);
        server(label + " retrieves the schedule", player -> course.retrieveSchedule());
        frame(label + "-after-retrieval", false);
    }

    private void frame(String stem, boolean eligible) {
        client(stem + " client eligibility and camera settled", mc -> {
            if (!(mc.level.getEntity(dogId) instanceof TamableAnimal dog) || !dog.isPassenger()) return false;
            if (mc.player.distanceToSqr(dog) > 16 || EntityHats.shouldRenderTrainHat(dog) != eligible) {
                readyFrames = 0;
                return false;
            }
            mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
            if (++readyFrames < 15) return false;
            readyFrames = 0;
            return true;
        });
        String filename = stem + ".png";
        client("capture " + filename, mc -> {
            Screenshot.grab(mc.gameDirectory, filename, mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
            return true;
        });
        client("write " + filename, mc -> Files.isRegularFile(directory.resolve("screenshots").resolve(filename)));
    }

    private void client(String name, Predicate<Minecraft> ready) {
        steps.add(new Step(name, mc -> CompletableFuture.completedFuture(ready.test(mc))));
    }

    private void server(String name, Consumer<ServerPlayer> action) {
        serverWait(name, player -> {
            action.accept(player);
            return true;
        });
    }

    private void serverWait(String name, Predicate<ServerPlayer> ready) {
        steps.add(new Step(name, mc -> {
            var server = mc.getSingleplayerServer();
            var playerId = mc.player.getUUID();
            return server.submit(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                return player != null && ready.test(player);
            });
        }));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var path = System.getProperty("frenchies.createConductorCapture.directory");
        if (path == null) return;
        if (active == null) active = new CreateConductorCapture(Path.of(path));
        if (!active.finished) active.advance(Minecraft.getInstance());
    }

    private void advance(Minecraft mc) {
        var step = steps.peek();
        var logger = LogUtils.getLogger();
        try {
            if (step == null) {
                finish(mc, "CAPTURED");
                return;
            }
            require(System.nanoTime() < deadline, "Timed out with screen " + mc.gui.screen());
            if (pending == null) pending = step.action().apply(mc);
            if (!pending.isDone()) return;
            if (pending.join()) {
                logger.info("Create conductor capture: {}", step.name());
                steps.remove();
                deadline = System.nanoTime() + STEP_TIMEOUT;
            }
            pending = null;
        } catch (RuntimeException | AssertionError e) {
            logger.error("Create conductor capture failed at {}", step == null ? "completion" : step.name(), e);
            finish(mc, "FAIL " + (step == null ? "completion" : step.name()) + ": " + e);
        }
    }

    private void finish(Minecraft mc, String result) {
        finished = true;
        try {
            Files.writeString(directory.resolve("capture.result"), result + System.lineSeparator());
        } catch (IOException e) {
            LogUtils.getLogger().error("Cannot write Create conductor capture result", e);
        } finally {
            mc.stop();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
