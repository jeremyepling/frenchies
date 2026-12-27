package net.j40climb.frenchies.playtest;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Drives one real client and its integrated server. Only loaded by the playtest run. */
public final class Playtest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final long TIMEOUT = Duration.ofSeconds(35).toNanos();
    private static Playtest active;
    private final Deque<Step> steps = new ArrayDeque<>();
    private final Path directory;
    private final String scenario;
    private final int phase;
    private long deadline;
    private CompletableFuture<Boolean> pending;
    private boolean finished;
    private int framesLeft;
    //? if >=26.3 {
    /*private final CopyUpgradePrompt upgrade = new CopyUpgradePrompt();
    *///?}

    private record Step(String name, Function<Minecraft, CompletableFuture<Boolean>> run) {}

    private Playtest(Path directory, String scenario, int phase) {
        this.directory = directory;
        this.scenario = scenario;
        this.phase = phase;
        awaitClient("Join the copied world", mc -> {
            //? if >=26.3 {
            /*upgrade.handle(mc, () -> verifyCopyDirectory(mc));
            *///?}
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || mc.screen != null) return false;
            try {
                Path expected = directory.resolve("saves/playtest").toRealPath();
                verifyCopyDirectory(mc);
                require(mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toRealPath().equals(expected), "Wrong save");
            } catch (IOException e) {
                throw new IllegalStateException("Cannot verify the copied world", e);
            }
            return true;
        });
        //? if >=26.3 {
        /*// The server ignores interaction packets until the client acknowledges the level load.
        awaitServer("Wait for the server to accept player input", player -> player.connection.hasClientLoaded());
        *///?}
        if (scenario.equals("delivery")) {
            server(phase == 1 ? "Record the courier owner's UUID" : "Rejoin as the original courier owner",
                    player -> verifyPlayerIdentity(player.getUUID()));
        }
        switch (scenario) {
            case "adventure" -> AdventureOutfitPlaytest.steps(this, phase);
            case "adventureswim" -> AdventureSwimPlaytest.steps(this);
            case "mininglight" -> AdventureOutfitPlaytest.miningLight(this);
            case "outfitfit" -> OutfitFitPlaytest.steps(this);
            //? if fabric && >=26.3 && <26.4 {
            /*case "scarfreview" -> OutfitReviewPlaytest.scarves(this);
            *///?}
            //? if fabric {
            /*case "outfitreview" -> OutfitReviewPlaytest.steps(this);
            *///?}
            case "adventurecarried" -> AdventureOutfitPlaytest.carriedHeadwear(this, phase);
            //? if neoforge {
            case "backpack" -> BackpackPlaytest.steps(this, phase);
            //?}
            //? if >=26.1 {
            case "kitchen" -> DogTreatKitchenPlaytest.steps(this, phase);
            case "adventureflight" -> AdventureOutfitPlaytest.flight(this, phase);
            //?}
            case "adventurenether" -> AdventureOutfitPlaytest.nether(this, phase);
            case "adventureend" -> AdventureOutfitPlaytest.end(this, phase);
            case "companions" -> CompanionIconsPlaytest.steps(this);
            case "ownermenu" -> OwnerMenuPlaytest.steps(this);
            case "delivery" -> DeliveryPlaytest.steps(this, phase);
            //? if fabric && >=26.3 && <26.4 {
            /*case "couriermedia" -> DeliveryPlaytest.media(this);
            *///?}
            case "frontpack" -> FrontpackPlaytest.steps(this, phase);
            case "rest" -> RestPosePlaytest.steps(this);
            case "weather" -> WeatherCoatPlaytest.steps(this);
            case "toycharge" -> ToyChargePlaytest.steps(this);
            case "frenchie" -> FrenchiePlaytest.steps(this, phase);
            default -> throw new IllegalArgumentException("Unknown playtest " + scenario);
        }
        deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos();
    }

    private void verifyPlayerIdentity(UUID player) {
        Path identity = directory.resolve("delivery-owner.uuid");
        try {
            if (phase == 1) {
                Files.writeString(identity, player.toString());
            } else {
                String previousPlayer = Files.readString(identity).trim();
                require(previousPlayer.equals(player.toString()),
                        "Courier owner UUID changed across the restart: " + previousPlayer + " -> " + player);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot verify the courier owner's UUID", e);
        }
    }

    private void verifyCopyDirectory(Minecraft mc) {
        try {
            require(mc.gameDirectory.toPath().toRealPath().equals(directory.toRealPath()), "Wrong game directory");
            require(Files.readString(directory.resolve(".frenchies-playtest")).trim().equals(scenario), "Missing test marker");
        } catch (IOException e) {
            throw new IllegalStateException("Cannot verify the copy's game directory", e);
        }
    }

    void client(String name, Consumer<Minecraft> action) {
        awaitClient(name, mc -> { action.accept(mc); return true; });
    }

    void awaitClient(String name, Predicate<Minecraft> ready) {
        steps.add(new Step(name, mc -> CompletableFuture.completedFuture(ready.test(mc))));
    }

    // Several client ticks can precede a single render, especially when the world first loads.
    void settleFrames(int count) {
        client("Prepare the next view", mc -> framesLeft = count);
        awaitClient("Wait for the view to render", mc -> framesLeft == 0);
    }

    static void afterFrame() {
        if (active != null && active.framesLeft > 0) active.framesLeft--;
    }

    void screenshot(String stem) {
        screenshot(stem, mc -> {});
    }

    void screenshot(String stem, Consumer<Minecraft> prepare) {
        String filename = stem + ".png";
        var written = new AtomicBoolean();
        client("Capture " + filename, mc -> {
            prepare.accept(mc);
            //? if >=26.3 {
            /*Screenshot.grab(mc.gameDirectory, filename, mc.gameRenderer.mainRenderTarget(), 1, ignored -> written.set(true));
            *///?} else {
            Screenshot.grab(mc.gameDirectory, filename, mc.getMainRenderTarget(), 1, ignored -> written.set(true));
            //?}
        });
        awaitClient("Write " + filename, mc ->
                written.get() && Files.isRegularFile(directory.resolve("screenshots").resolve(filename)));
    }

    void server(String name, Consumer<ServerPlayer> action) {
        awaitServer(name, player -> { action.accept(player); return true; });
    }

    void awaitServer(String name, Predicate<ServerPlayer> ready) {
        steps.add(new Step(name, mc -> {
            var server = mc.getSingleplayerServer();
            if (server == null || mc.player == null) return CompletableFuture.completedFuture(false);
            UUID id = mc.player.getUUID();
            return server.submit(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                return player != null && ready.test(player);
            });
        }));
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static void tick() {
        String path = System.getProperty("frenchies.playtest.directory");
        if (path == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (active == null) {
            active = new Playtest(Path.of(path), System.getProperty("frenchies.playtest.scenario"),
                    Integer.getInteger("frenchies.playtest.phase"));
        }
        if (!active.finished) active.advance(mc);
    }

    private void advance(Minecraft mc) {
        Step step = steps.peek();
        try {
            if (step == null) {
                finish(mc, "PASS");
                return;
            }
            if (mc.screen instanceof PauseScreen) mc.setScreen(null);
            if (System.nanoTime() > deadline) {
                Screen screen = mc.screen;
                throw new AssertionError("Timed out; screen=" + (screen == null ? "none"
                        : screen.getClass().getSimpleName() + " (" + screen.getTitle().getString() + ")"));
            }
            if (pending == null) pending = step.run().apply(mc);
            if (!pending.isDone()) return;
            if (pending.join()) {
                LOG.info("PLAYTEST {} phase {} OK: {}", scenario, phase, step.name());
                steps.remove();
                deadline = System.nanoTime() + ((scenario.equals("weather") || scenario.equals("rest")) ? Duration.ofSeconds(120).toNanos() : TIMEOUT);
            }
            pending = null;
        } catch (AssertionError | RuntimeException e) {
            LOG.error("Playtest failed at {}", step == null ? "completion" : step.name(), e);
            finish(mc, "FAIL " + (step == null ? "completion" : step.name()) + ": " + e);
        }
    }

    private void finish(Minecraft mc, String result) {
        finished = true;
        LOG.info("PLAYTEST {} phase {}: {}", scenario, phase, result);
        try {
            Files.writeString(directory.resolve("phase-" + phase + ".result"), result + System.lineSeparator());
        } catch (IOException e) {
            LOG.error("Cannot write playtest result", e);
        } finally {
            mc.stop(); // Normal game shutdown saves the world and player before the next phase starts.
        }
    }
}
