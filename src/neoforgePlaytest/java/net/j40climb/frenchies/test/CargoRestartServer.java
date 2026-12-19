//? if <26.1 {
/*package net.j40climb.frenchies.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static net.j40climb.frenchies.test.CreateLogisticsGameTests.*;

// A dedicated server with a connected embedded Survival player. No entity reconstruction in phase two.
@EventBusSubscriber(modid = Frenchies.MOD_ID, value = Dist.DEDICATED_SERVER)
public final class CargoRestartServer {
    private static final BlockPos PICKUP = new BlockPos(4, 150, 7);
    private static final BlockPos RECEIVER = PICKUP.east(5).above();
    private static final ChunkPos YARD = new ChunkPos(PICKUP);
    private static final UUID OWNER = UUID.fromString("ba314a12-e83b-49d7-9625-f6feae10290d");
    private enum Step { SETUP, PICKUP, PARTIAL, REOPEN, STAND, RESUME, DELIVERED }
    private static Path root;
    private static int phase;
    private static ServerPlayer owner;
    private static UUID id;
    private static Step step;
    private static int ticks;
    private static int since;
    private static FieldDayEndurance endurance;

    @SubscribeEvent
    public static void start(ServerStartedEvent event) throws IOException {
        var path = System.getProperty("frenchies.cargoTest.root");
        if (path == null) return;
        root = Path.of(path).toRealPath();
        var server = event.getServer();
        require(server.getWorldPath(LevelResource.ROOT).toRealPath().equals(root.resolve("server/world")), "Wrong world");
        phase = Integer.parseInt(Files.readString(root.resolve("phase")).trim());
        if (Files.exists(root.resolve("endurance-ticks"))) {
            endurance = new FieldDayEndurance(server.overworld(), root, phase);
            return;
        }
        server.overworld().getChunkSource().addRegionTicket(TicketType.FORCED, YARD, 2, YARD);
        step = phase == 1 ? Step.SETUP : Step.REOPEN;
        if (phase == 2) id = UUID.fromString(Files.readString(root.resolve("dog-id")));
        owner = connect(server.overworld(), OWNER, "CargoOwner");
        if (phase == 1) {
            var level = server.overworld();
            for (var floor : BlockPos.betweenClosed(PICKUP.offset(-3, 0, -4), PICKUP.offset(8, 0, 4))) {
                level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            }
            owner.moveTo(Vec3.atBottomCenterOf(PICKUP.above().east(2).north(2)), 0, 0);
        }
    }

    static ServerPlayer connect(ServerLevel level, UUID id, String name) {
        var server = level.getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(id, name), false);
        var player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        GameTestPlayers.configureConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) throws IOException {
        if (root == null) return;
        var level = event.getServer().overworld();
        String outcome;
        try {
            if (endurance != null) {
                outcome = endurance.tick();
                if (outcome == null) return;
            } else {
                require(++ticks < 600, "Timed out");
                if (!CourierTrips.entitiesReady(level, YARD) || !advance(level)) return;
                outcome = "PASS " + id + (phase == 1 ? " saved paused with 64 chest + 5 carried"
                        : " reopened, stood paused, resumed once with 69 delivered");
            }
        } catch (AssertionError | RuntimeException | IOException error) {
            outcome = "FAIL " + (endurance == null ? step : "Field Day") + " " + error;
            error.printStackTrace();
        }
        Files.writeString(root.resolve("phase-" + phase + ".result"), outcome);
        root = null;
        event.getServer().halt(false);
    }

    private static boolean advance(ServerLevel level) throws IOException {
        if (step == Step.SETUP) {
            level.setBlockAndUpdate(RECEIVER, Blocks.CHEST.defaultBlockState());
            var chest = (ChestBlockEntity) level.getBlockEntity(RECEIVER);
            chest.setItem(0, cargo().copyWithCount(62));
            for (int slot = 1; slot < chest.getContainerSize(); slot++) {
                chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            var dog = FrenchieRegistry.FRENCHIE.get().spawn(level, PICKUP.above(), MobSpawnType.COMMAND);
            dog.tame(owner);
            id = dog.getUUID();
            startSetup(owner, dog);
            owner.setShiftKeyDown(false);
            select(owner, PICKUP, Direction.UP);
            select(owner, RECEIVER, Direction.WEST);
            click(owner, dog);
            require(dog.isLogisticsWorking(), "Wrench did not start route");
            spawnDrop(level, dog.position(), cargo());
            step = Step.PICKUP;
            return false;
        }

        if (!(level.getEntity(id) instanceof FrenchieEntity dog)) {
            require(step == Step.REOPEN, "Lost the original dog");
            return false;
        }
        var chest = (ChestBlockEntity) level.getBlockEntity(RECEIVER);
        var job = dog.logistics();
        require(dog.isOwnedBy(owner) && GlobalPos.of(level.dimension(), PICKUP).equals(job.pickup())
                && GlobalPos.of(level.dimension(), RECEIVER).equals(job.destination()), "Lost owner or route");
        switch (step) {
            case PICKUP -> {
                if (job.cargo().isEmpty()) return false;
                ledger(level, dog, chest, 62, 7);
                step = Step.PARTIAL;
            }
            case PARTIAL -> {
                if (job.cargo().getCount() == 7) return false;
                ledger(level, dog, chest, 64, 5);
                require(job.active(), "Partial insertion stopped the job before the owner did");
                owner.moveTo(dog.position().add(0, 0, -1.5), 0, 0);
                owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                click(owner, dog);
                require(dog.isOrderedToSit() && job.paused() && !dog.isLogisticsWorking(), "Empty-hand stop failed");
                ledger(level, dog, chest, 64, 5);
                // A sitting dog auto-pauses during load. Inspect the writer before that can mask a missing flag.
                var saved = dog.saveWithoutId(new CompoundTag());
                require(saved.getBoolean("LogisticsPaused") && saved.getInt("LogisticsSide") == Direction.WEST.ordinal()
                                && ItemStack.matches(cargo().copyWithCount(5),
                                ItemStack.parseOptional(level.registryAccess(), saved.getCompound("LogisticsCargo"))),
                        "Save did not record the paused route and exact remainder");
                Files.writeString(root.resolve("dog-id"), id.toString());
                return true;
            }
            case REOPEN -> {
                ledger(level, dog, chest, 64, 5);
                require(dog.isOrderedToSit() && job.paused() && !job.active(), "Reopened unpaused or standing");
                require(chest.getItem(1).is(Items.COBBLESTONE), "Missing blocker");
                chest.setItem(1, ItemStack.EMPTY);
                require(owner.getMainHandItem().isEmpty() && dog.canOwnerInteract(owner), "Owner could not stand dog");
                click(owner, dog);
                require(!dog.isOrderedToSit() && job.paused(), "Standing resumed work");
                since = dog.tickCount;
                step = Step.STAND;
            }
            case STAND -> {
                ledger(level, dog, chest, 64, 5);
                require(!dog.isOrderedToSit() && job.paused() && !dog.isLogisticsWorking() && chest.getItem(1).isEmpty(),
                        "Standing dog resumed before wrench");
                if (dog.tickCount - since < 60) return false;
                require(dog.canOwnerInteract(owner), "Dog moved out of reach before wrench");
                startSetup(owner, dog);
                require(job.active() && dog.isLogisticsWorking(), "Wrench did not resume the saved route");
                step = Step.RESUME;
            }
            case RESUME -> {
                if (!job.cargo().isEmpty()) return false;
                ledger(level, dog, chest, 69, 0);
                since = dog.tickCount;
                step = Step.DELIVERED;
            }
            case DELIVERED -> {
                ledger(level, dog, chest, 69, 0);
                return dog.tickCount - since > 40;
            }
        }
        return false;
    }

    private static void ledger(ServerLevel level, FrenchieEntity dog, ChestBlockEntity chest, int stored, int held) {
        var expected = held == 0 ? ItemStack.EMPTY : cargo().copyWithCount(held);
        require(ItemStack.matches(dog.logistics().cargo(), expected) && ItemStack.matches(dog.getMouthItem(), expected),
                "Expected " + held + " original named ingots on dog");
        require(chest.countItem(Items.COPPER_INGOT) == stored
                        && ItemStack.matches(chest.getItem(0), cargo().copyWithCount(Math.min(64, stored)))
                        && (stored <= 64 || ItemStack.matches(chest.getItem(1), cargo().copyWithCount(stored - 64))),
                "Expected " + stored + " original named ingots in chest");
        var yard = new AABB(PICKUP).inflate(12);
        require(owner.getInventory().countItem(Items.COPPER_INGOT) == 0
                        && level.getEntitiesOfClass(FrenchieEntity.class, yard).size() == 1
                        && level.getEntitiesOfClass(ItemEntity.class, yard, e -> e.getItem().is(Items.COPPER_INGOT)).isEmpty(),
                "Unexpected copper outside chest and original dog or duplicate dog");
    }

    private static void require(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }
}
*///?}
