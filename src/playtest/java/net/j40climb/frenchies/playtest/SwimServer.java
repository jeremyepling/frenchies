package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import static net.j40climb.frenchies.playtest.SwimPool.POOL;

@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.DEDICATED_SERVER)
public final class SwimServer {
    static final UUID DOG = UUID.fromString("0e97b382-0ae7-4c61-8596-47b24a71008b");
    private enum Step { JOIN, SURFACE, DIVE, TRACK, RISE, EXIT }
    private static Step step = Step.JOIN;
    private static long deadline;
    private static Path root;
    private static FrenchieEntity dog;

    @SubscribeEvent
    public static void started(ServerStartedEvent event) throws IOException {
        String path = System.getProperty("frenchies.swimTest.root");
        if (path == null) return;
        root = Path.of(path).toRealPath();
        if (!event.getServer().getWorldPath(LevelResource.ROOT).toRealPath().equals(root.resolve("server/world"))) {
            throw new IllegalStateException("Wrong disposable server world");
        }
        Files.writeString(root.resolve("ready-1"), "ready");
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) throws IOException {
        if (root == null) return;
        var server = event.getServer();
        if (step == Step.EXIT) {
            if (server.getPlayerList().getPlayerCount() == 0) server.halt(false);
            return;
        }
        ServerPlayer owner = server.getPlayerList().getPlayerByName("FFOwner");
        ServerPlayer visitor = server.getPlayerList().getPlayerByName("FFVisitor");
        if (owner == null || visitor == null || !owner.connection.hasClientLoaded()
                || !visitor.connection.hasClientLoaded()) return;
        var level = PlaytestLevel.of(owner);
        long now = level.getGameTime();
        var dock = POOL.south(4).above(6);
        try {
            if (Files.exists(root.resolve("Visitor/failure"))) {
                throw new AssertionError(Files.readString(root.resolve("Visitor/failure")));
            }
            if (step != Step.JOIN && (now > deadline || level.getEntity(DOG) != dog)) {
                throw new AssertionError("Timeout or swimmer replaced");
            }
            switch (step) {
                case JOIN -> {
                    visitor.setGameMode(GameType.SPECTATOR);
                    visitor.teleportTo(level, 128.5, 200, 5.5, Set.of(), 180, 0, true);
                    owner.setGameMode(GameType.CREATIVE);
                    SwimPool.deepPool(level);
                    owner.teleportTo(level, 5.5, dock.getY(), 9.5, Set.of(), 180, 0, true);
                    dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
                    if (dog == null) throw new AssertionError("Could not create swimmer");
                    dog.setUUID(DOG);
                    dog.setPersistenceRequired();
                    dog.tame(owner);
                    dog.standUp();
                    dog.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
                    dog.snapTo(Vec3.atBottomCenterOf(POOL.above(5)), 0, 0);
                    if (!level.addFreshEntity(dog)) throw new AssertionError("Could not add swimmer");
                    step = Step.SURFACE;
                }
                case SURFACE -> {
                    if (!Files.exists(root.resolve("Owner/surface"))) return;
                    owner.teleportTo(level, 5.5, 199, 6.5, Set.of(), 180, 0, true);
                    owner.getAbilities().flying = true;
                    owner.onUpdateAbilities();
                    step = Step.DIVE;
                }
                case DIVE -> {
                    if (!Files.exists(root.resolve("Owner/dive")) || !submerged()) return;
                    visitor.teleportTo(level, 7.5, 199, 6.5, Set.of(), 180, 0, true);
                    step = Step.TRACK;
                }
                case TRACK -> {
                    if (!submerged()) throw new AssertionError("Dog left scuba before visitor readback");
                    if (!Files.exists(root.resolve("Visitor/first"))) return;
                    owner.teleportTo(level, 5.5, dock.getY(), 9.5, Set.of(), 180, 0, true);
                    owner.getAbilities().flying = false;
                    owner.onUpdateAbilities();
                    step = Step.RISE;
                }
                case RISE -> {
                    if (!Files.exists(root.resolve("Visitor/resurfaced"))) return;
                    Files.writeString(root.resolve("phase-1.result"), "PASS");
                    step = Step.EXIT;
                }
                case EXIT -> {}
            }
            deadline = now + 400;
        } catch (AssertionError | RuntimeException failure) {
            Files.writeString(root.resolve("phase-1.result"), "FAIL " + step + ": " + failure);
            step = Step.EXIT;
        }
    }

    private static boolean submerged() {
        return dog.adventureOutfit() == AdventureOutfit.SCUBA && AdventureOutfit.deepWater(dog, 1)
                && dog.diveAmount(0F) == 1F;
    }
}
