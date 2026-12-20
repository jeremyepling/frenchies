package bench;

import com.google.gson.JsonObject;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.world.level.gamerules.GameRules;

/** Disposable superflat server only. Every control runs the same world setup and sampling. */
public final class Bench implements DedicatedServerModInitializer {
    private final int count = Integer.getInteger("bench.dogs", -2);
    private final int warmup = Integer.getInteger("bench.warmup", 200);
    private final int ticks = Integer.getInteger("bench.ticks", 600);
    private final List<Mob> dogs = new ArrayList<>();
    private final List<Vec3> last = new ArrayList<>();
    private final double[] distances = new double[20];
    private final StringBuilder csv = new StringBuilder("tick,mspt\n");
    private final JsonObject result = new JsonObject();
    private int setup, elapsed;
    private final boolean players = Boolean.getBoolean("bench.players");
    private final boolean courier = Boolean.getBoolean("bench.courier");
    private BenchRoute route;
    private int warmupCompletions;
    private boolean done;

    @Override
    public void onInitializeServer() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (done) return;
            try {
                tick(server);
            } catch (Exception failure) {
                done = true;
                failure.printStackTrace();
                System.out.println("BENCH FAIL " + failure);
            }
        });
    }

    private void tick(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        if (setup == 0) {
            if ((players && count != 0) || (courier && !players) || count < -1 || count > 20 || ticks < 100 || warmup < 20
                    || FabricLoader.getInstance().isModLoaded("frenchies") != (count >= 0)) {
                throw new IllegalArgumentException("Check bench.dogs, installed mods, warmup and ticks");
            }
            level.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                level.setChunkForced(x, z, true);
                level.getChunk(x, z);
            }
            for (BlockPos p : BlockPos.betweenClosed(-14, 79, -14, 29, 79, 29)) {
                level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
            }
            setup++;
            return;
        }
        if (elapsed == 0) {
            if (++setup > 1200) throw new IllegalStateException("Arena did not begin ticking");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                if (!level.areEntitiesActuallyLoadedAndTicking(new ChunkPos(x, z))) return;
            }
            for (int i = 0; i < count; i++) {
                var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("frenchies:frenchie"));
                if (!(type.spawn(level, new BlockPos(0, 80, -11 + 2 * i), EntitySpawnReason.COMMAND)
                        instanceof Mob dog)) throw new IllegalStateException("Dog spawn failed");
                dog.setPersistenceRequired();
                dogs.add(dog);
                last.add(dog.position());
            }
            if (players) route = new BenchRoute(level, courier);
            System.out.println("BENCH READY");
        }
        for (int i = 0; i < dogs.size(); i++) {
            Mob dog = dogs.get(i);
            if (!dog.isAlive() || dog.getY() < 79) throw new IllegalStateException("Dog left arena " + i);
            if (elapsed > warmup && elapsed <= warmup + ticks) {
                distances[i] += dog.position().distanceTo(last.get(i));
            }
            last.set(i, dog.position());
            if (elapsed % 40 == 0) {
                double x = dog.getX() < 8 ? 23 : -7;
                dog.getNavigation().moveTo(x, 80, -10.5 + 2 * i, 1.0);
            }
        }
        if (route != null && elapsed <= warmup + ticks) route.tick(level, true);
        if (elapsed == warmup) {
            snapshot(level, "Warmup");
            if (route != null) warmupCompletions = route.completed;
        }
        // At END_SERVER_TICK the current tick has not yet been written to the vanilla ring.
        int end = warmup + ticks + 1;
        if (elapsed > warmup + 1 && elapsed <= end) {
            long[] times = server.getTickTimesNanos();
            long nanos = times[(server.getTickCount() - 1) % times.length];
            if (nanos <= 0) throw new IllegalStateException("Missing tick timing");
            csv.append(elapsed - warmup - 1).append(',').append(nanos / 1_000_000.0).append('\n');
        }
        if (elapsed == end) {
            snapshot(level, "End");
            double total = 0;
            int moving = 0;
            for (double distance : distances) {
                total += distance;
                if (distance > 1.0) moving++;
            }
            int completed = route == null ? 0 : route.completed - warmupCompletions;
            result.addProperty("players", players ? 2 : 0);
            result.addProperty("courier", courier);
            result.addProperty("completedDeliveries", completed);
            result.addProperty("dogs", count);
            result.addProperty("warmup", warmup);
            result.addProperty("ticks", ticks);
            result.addProperty("movingDogs", moving);
            result.addProperty("distanceBlocks", total);
            result.addProperty("seed", level.getSeed());
            if (courier && completed < 2) throw new IllegalStateException("Need two measured route completions");
            if (moving != dogs.size()) throw new IllegalStateException("Inactive dogs " + result);
        }
        if (elapsed >= end) {
            // A dog is absent from the live entity list while in transit. Stop issuing trips
            // and require the last parcel and original dog to return without extending the sample.
            if (courier && !route.tick(level, false)) {
                if (elapsed - end >= 500) throw new IllegalStateException("Final courier never returned");
                elapsed++;
                return;
            }
            if (courier) snapshot(level, "Settled");
            result.addProperty("drainTicks", elapsed - end);
            Files.writeString(Path.of("bench.csv"), csv);
            Files.writeString(Path.of("bench.json"), result.toString());
            done = true;
            System.out.println("BENCH PASS " + result);
        }
        elapsed++;
    }

    private void snapshot(ServerLevel level, String phase) {
        int entities = 0;
        var types = new TreeMap<String, Integer>();
        for (var entity : level.getAllEntities()) {
            entities++;
            types.merge(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), 1, Integer::sum);
        }
        var histogram = new JsonObject();
        types.forEach(histogram::addProperty);
        result.add("types" + phase, histogram);
        System.out.println("BENCH " + phase + " " + histogram);
        result.addProperty("entities" + phase, entities);
        result.addProperty("chunks" + phase, level.getChunkSource().getLoadedChunksCount());
        var runtime = Runtime.getRuntime();
        result.addProperty("heapBytes" + phase, runtime.totalMemory() - runtime.freeMemory());
    }
}
