package net.j40climb.frenchies.test;

import com.mojang.logging.LogUtils;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.equipment.hats.EntityHats;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.schedule.ScheduleEntry;
import com.simibubi.create.content.trains.schedule.ScheduleItem;
import com.simibubi.create.content.trains.schedule.ScheduleRuntime;
import com.simibubi.create.content.trains.schedule.condition.ScheduledDelay;
import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

public final class CreateConductorGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final BlockPos HOME_TRACK = new BlockPos(5, 1, 7);
    private static final BlockPos FAR_TRACK = new BlockPos(5, 1, 22);
    private static final int TRACK_LENGTH = 28;
    private static final String HOME = "Conductor Home";
    private static final String FAR = "Conductor Far";

    static void run(GameTestHelper h, boolean frenchie) {
        // GameTest spaces the yards by 17 blocks. A 28-block railway would share track and
        // station positions with later batches. Keep each train on a separate parallel line.
        var course = new Run(GameTestPlayers.connect(h),
                h.absolutePos(BlockPos.ZERO).east(frenchie ? 96 : 192), frenchie, h::assertTrue);
        assemble(h, course).thenExecute(course::handOverSchedule)
                .thenWaitUntil(course::assertHatEligible)
                .thenWaitUntil(() -> course.arrived(FAR))
                .thenWaitUntil(() -> course.arrived(HOME))
                .thenWaitUntil(() -> course.arrived(FAR))
                .thenWaitUntil(() -> course.arrived(HOME))
                .thenExecute(course::recoverSchedule)
                .thenWaitUntil(course::assertHatRemoved)
                .thenExecute(course::disassemble)
                .thenWaitUntil(() -> {
                    course.assertUniqueDog();
                    h.assertTrue(!course.dog.isPassenger(), "Dog stayed mounted after removing the disassembled seat");
                }).thenExecute(() -> course.phase("dog released after disassembly"))
                .thenSucceed();
    }

    static void whistle(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var course = new Run(owner, h.absolutePos(BlockPos.ZERO), true, h::assertTrue);
        assemble(h, course).thenExecute(course::handOverStationarySchedule)
                .thenWaitUntil(course::assertHatEligible)
                .thenExecute(() -> {
                    CompanionRoster.tamed(owner, (FrenchieEntity) course.dog);
                    owner.setItemInHand(HAND, new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get()));
                    owner.getMainHandItem().use(owner.level(), owner, HAND);
                }).thenWaitUntil(() -> {
                    course.assertUniqueDog();
                    h.assertTrue(!course.dog.isPassenger() && course.dog.distanceToSqr(owner) < 36,
                            "The whistle did not return the same Frenchie to its owner");
                    h.assertTrue(!course.train.hasForwardConductor() && !course.train.hasBackwardConductor(),
                            "Create retained a conductor after whistle recall emptied the seat");
                    h.assertTrue(course.train.runtime.getSchedule() != null,
                            "The train lost its schedule after whistle recall emptied the seat");
                }).thenExecute(() -> course.phase("whistle returned the same Frenchie and stopped conducting"))
                .thenSucceed();
    }

    private static GameTestSequence assemble(GameTestHelper h, Run course) {
        // The seat and the ends of the carriage can cross a chunk edge beyond a station.
        var chunks = ChunkPos.rangeClosed(new ChunkPos(course.origin.offset(3, 1, 0)),
                new ChunkPos(course.origin.offset(8, 1, TRACK_LENGTH - 1))).toList();
        var source = h.getLevel().getChunkSource();
        var ticket = net.minecraft.server.level.TicketType.<Long>create("frenchie_rail", Long::compare);
        chunks.forEach(chunk -> source.addRegionTicket(ticket, chunk, 2, chunk.toLong()));
        h.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo from, GameTestInfo to, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { release(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { release(); }
            private void release() {
                chunks.forEach(chunk -> source.removeRegionTicket(ticket, chunk, 2, chunk.toLong()));
            }
        });
        return h.startSequence().thenWaitUntil(() -> h.assertTrue(
                        chunks.stream().allMatch(chunk -> CourierTrips.entitiesReady(h.getLevel(), chunk)),
                        "The railway platform and carriage chunks have not started ticking"))
                .thenExecute(course::layTrack)
                .thenExecuteAfter(10, course::placeStations)
                .thenWaitUntil(() -> h.assertTrue(course.stationsReady(),
                        "Create did not attach both stations to the rail graph"))
                .thenExecute(course::seatDog)
                .thenExecuteAfter(5, course::assemble)
                .thenWaitUntil(() -> {
                    course.assertAboard();
                    h.assertTrue(course.train.hasForwardConductor() && course.train.hasBackwardConductor(),
                            "Create did not recognize the seated dog in both travel directions");
                });
    }

    static final class Run {
        private final BiConsumer<Boolean, String> assertState;
        private final BlockPos origin;
        private final ServerLevel level;
        private final boolean frenchie;
        private final ServerPlayer owner;
        private final BlockPos home;
        private final BlockPos far;
        private final BlockPos seat;
        private StationBlockEntity departure;
        private StationBlockEntity destination;
        TamableAnimal dog;
        private UUID dogId;
        Train train;

        Run(ServerPlayer owner, BlockPos origin, boolean frenchie, BiConsumer<Boolean, String> assertState) {
            this.assertState = assertState;
            this.owner = owner;
            this.level = owner.serverLevel();
            owner.setGameMode(GameType.SURVIVAL);
            this.origin = origin;
            this.frenchie = frenchie;
            home = origin.offset(HOME_TRACK);
            far = origin.offset(FAR_TRACK);
            seat = home.above(2).south(2);
        }

        void layTrack() {
            // Lay out both ends of the line within ticking range of the test.
            for (int z = 0; z < TRACK_LENGTH; z++) {
                BlockPos rail = origin.offset(5, 1, z);
                for (int x = -2; x <= 3; x++) {
                    BlockPos floor = rail.east(x).below();
                    level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
                    for (int dy = 1; dy <= 4; dy++) {
                        level.setBlockAndUpdate(floor.above(dy), Blocks.AIR.defaultBlockState());
                    }
                }
                level.setBlockAndUpdate(rail, block("track").defaultBlockState().setValue(TrackBlock.SHAPE, TrackShape.ZO));
            }
        }

        void placeStations() {
            departure = placeStation(home, Direction.SOUTH);
            destination = placeStation(far, Direction.NORTH);
        }

        private StationBlockEntity placeStation(BlockPos rail, Direction assemblyDirection) {
            placeOwner(rail.east(3));
            owner.setYRot(assemblyDirection.getOpposite().toYRot());
            owner.setXRot(0);
            ItemStack station = new ItemStack(item("track_station"));
            owner.setItemInHand(HAND, station);
            assertState.accept(station.getItem().useOn(new UseOnContext(owner, HAND, hit(rail))).consumesAction(),
                    "The station item did not accept the rail target at " + rail);
            BlockPos pos = rail.east(2);
            assertState.accept(station.getItem().useOn(new UseOnContext(owner, HAND, hit(pos.below()))).consumesAction()
                            && level.getBlockEntity(pos) instanceof StationBlockEntity,
                    "The station item did not place a bound station at " + pos);
            return (StationBlockEntity) level.getBlockEntity(pos);
        }

        void seatDog() {
            departure.getStation().name = HOME;
            destination.getStation().name = FAR;
            assertState.accept(departure.getAssemblyDirection() == Direction.SOUTH
                            && destination.getAssemblyDirection() == Direction.NORTH,
                    "Station targeting did not create opposite directions");
            assertState.accept(departure.enterAssemblyMode(owner), "The station could not enter assembly mode");
            placeOwner(home.east(2));
            owner.setXRot(30);
            owner.setItemInHand(HAND, new ItemStack(item("railway_casing")));
            assertState.accept(useBlock(home.south()).consumesAction()
                            && level.getBlockState(home.south().above()).is(block("small_bogey")),
                    "Clicking the assembly track with railway casing did not place the first bogey");
            level.setBlockAndUpdate(seat.below(), Blocks.OAK_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(seat, block("red_seat").defaultBlockState());
            level.setBlockAndUpdate(seat.north(), block("controls").defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            level.setBlockAndUpdate(seat.south(), block("controls").defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            level.addFreshEntity(new SuperGlueEntity(level, AABB.encapsulatingFullBlocks(seat.north().below(), seat.south())));

            var type = frenchie ? FrenchieRegistry.FRENCHIE.get() : EntityType.WOLF;
            dog = type.spawn(level, origin.offset(7, 1, 9), MobSpawnType.COMMAND);
            assertState.accept(dog != null, "Could not spawn the conductor");
            dog.setAge(0);
            dog.tame(owner);
            dogId = dog.getUUID();
            placeOwner(seat.east(2).below(2));
            owner.setItemInHand(HAND, new ItemStack(Items.LEAD));
            GameTestPlayers.interact(owner, dog, HAND);
            assertState.accept(dog.getLeashHolder() == owner, "The owner could not attach a lead to the dog");
            assertState.accept(useBlock(seat).consumesAction() && dog.getVehicle() instanceof SeatEntity,
                    "Clicking a Create seat with a leashed dog did not board the dog");
            phase("lead and seat interaction");
        }

        void assemble() {
            departure.assemble(owner.getUUID());
            train = departure.getStation().getPresentTrain();
            assertState.accept(train != null, "Create station assembly did not yield a train");
            assertState.accept(departure.exitAssemblyMode(), "Create station could not finish assembly mode");
            phase("train assembled");
        }

        void handOverSchedule() {
            phase("same dog seated as conductor in both directions");
            handOverSchedule(new Schedule(List.of(stop(FAR, 40), stop(HOME, 40)), true, 0));
            var observationPoint = home.east(20);
            level.setBlockAndUpdate(observationPoint.below(), Blocks.STONE.defaultBlockState());
            placeOwner(observationPoint);
            phase("route " + train.graph.getPoints(EdgePointType.STATION).stream()
                    .map(station -> station.name + " " + station.edgeLocation).toList()
                    + " double ended=" + train.doubleEnded + " path to far="
                    + train.navigation.findPathTo(destination.getStation(), Double.MAX_VALUE));
        }

        void handOverStationarySchedule() {
            handOverSchedule(new Schedule(List.of(stop(HOME, 12000)), true, 0));
        }

        private void clickConductor() {
            // The server dispatches the precise hit before falling back to Player.interactOn.
            var hit = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific(
                    owner, HAND, dog, new Vec3(0, dog.getBbHeight() * 0.5, 0));
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(hit);
            if (!hit.isCanceled()) GameTestPlayers.interact(owner, dog, HAND);
        }

        private void handOverSchedule(Schedule schedule) {
            assertState.accept(!EntityHats.shouldRenderTrainHat(dog), "Unscheduled conductor already qualified for a hat");
            ItemStack stack = new ItemStack(item("schedule"));
            stack.set(AllDataComponents.TRAIN_SCHEDULE, schedule.write(level.registryAccess()));
            owner.setItemInHand(HAND, stack);
            clickConductor();
            assertState.accept(train.runtime.getSchedule() != null && owner.getMainHandItem().isEmpty(),
                    "Right-clicking the conductor did not transfer the real schedule item");
            phase("schedule accepted");
        }

        void arrived(String name) {
            assertAboard();
            boolean returningHome = name.equals(HOME);
            var expected = (returningHome ? departure : destination).getStation();
            var platform = Vec3.atBottomCenterOf(returningHome ? home : far);
            int expectedEntry = returningHome ? 1 : 0;
            boolean dwell = train.runtime.currentEntry == expectedEntry && train.runtime.state == ScheduleRuntime.State.POST_TRANSIT;
            boolean nearPlatform = dog.position().subtract(platform).horizontalDistanceSqr() < 36;
            var station = train.getCurrentStation();
            if ((!expected.id.equals(train.currentStation) && !dwell) || !nearPlatform) {
                var next = train.navigation.destination;
                assertState.accept(false, "Scheduled train did not arrive at " + name
                        + " with the dog [current=" + (station == null ? "none" : station.name)
                        + ", target=" + (next == null ? "none" : next.name)
                        + ", entry=" + train.runtime.currentEntry
                        + ", state=" + train.runtime.state
                        + ", position=" + dog.position()
                        + ", speed=" + train.speed
                        + ", derailed=" + train.derailed
                        + ", no path=" + train.status.navigation
                        + ", missing conductor=" + train.status.conductor + "]");
            }
            phase("arrived at " + name);
        }

        private void recoverSchedule() {
            placeOwner(dog.blockPosition().east(2));
            // An embedded player has no client packet loop to advance vanilla item cooldowns.
            for (int tick = 0; tick < 10 && owner.getCooldowns().isOnCooldown(item("schedule")); tick++) {
                owner.getCooldowns().tick();
            }
            retrieveSchedule();
            int recovered = 0;
            for (int i = 0; i < owner.getInventory().getContainerSize(); i++) {
                var stack = owner.getInventory().getItem(i);
                if (!stack.is(item("schedule"))) continue;
                var schedule = ScheduleItem.getSchedule(level.registryAccess(), stack);
                assertState.accept(schedule != null && schedule.cyclic && schedule.entries.stream()
                                .map(entry -> ((DestinationInstruction) entry.instruction).getFilter())
                                .toList().equals(List.of(FAR, HOME)),
                        "The returned schedule did not preserve its cyclic route");
                recovered += stack.getCount();
            }
            assertState.accept(recovered == 1, "Schedule removal did not return exactly one item");
            phase("schedule recovered");
        }

        private void assertHatEligible() {
            assertState.accept(EntityHats.shouldRenderTrainHat(dog), "Scheduled conductor did not qualify for a Create hat");
            phase("hat eligible");
        }

        private void assertHatRemoved() {
            assertState.accept(!EntityHats.shouldRenderTrainHat(dog), "Removing the schedule left hat eligibility active");
            phase("hat eligibility cleared");
        }

        private void disassemble() {
            assertState.accept(departure.tryDisassembleTrain(owner), "Create could not disassemble at the departure station");
            assertState.accept(level.getBlockState(seat).is(block("red_seat")), "The seat was not restored at the platform");
            assertState.accept(owner.gameMode.destroyBlock(seat), "Removing the restored seat failed");
        }

        boolean aboard() {
            return refreshDog() && dog.getRootVehicle() instanceof CarriageContraptionEntity carriage
                    && carriage.getCarriage().train == train
                    && carriage.getContraption().getSeatMapping().containsKey(dogId);
        }

        private void assertAboard() {
            assertState.accept(aboard(), "No live owned dog with UUID " + dogId + " was seated on the Create carriage"
                    + " [position=" + dog.position() + ", vehicle=" + dog.getVehicle()
                    + ", removed=" + dog.getRemovalReason() + ", current=" + level.getEntity(dogId) + "]");
        }

        void retrieveSchedule() {
            owner.setItemInHand(HAND, ItemStack.EMPTY);
            clickConductor();
            assertState.accept(train.runtime.getSchedule() == null, "Empty-hand click did not retrieve the schedule: paused=" + train.runtime.paused + ", cooldown=" + owner.getCooldowns().isOnCooldown(item("schedule")));
        }

        boolean stationsReady() {
            return departure.getStation() != null && destination.getStation() != null;
        }

        private boolean refreshDog() {
            // Create serializes the mob into the carriage and then loads it under the same UUID.
            if (!(level.getEntity(dogId) instanceof TamableAnimal current) || current.getType() != dog.getType()
                    || !current.isAlive() || !current.isOwnedBy(owner)) return false;
            dog = current;
            return true;
        }

        private void assertUniqueDog() {
            assertState.accept(refreshDog(), "The original owned dog was lost or replaced: " + dogId);
        }

        private void placeOwner(BlockPos pos) {
            owner.setPos(Vec3.atBottomCenterOf(pos));
        }

        private net.minecraft.world.InteractionResult useBlock(BlockPos pos) {
            return owner.gameMode.useItemOn(owner, level, owner.getMainHandItem(), HAND, hit(pos));
        }

        private void phase(String phase) {
            LOGGER.info("Create conductor [{}]: {}", frenchie ? "Frenchie" : "wolf", phase);
        }
    }

    private static ScheduleEntry stop(String station, int waitTicks) {
        var destination = new DestinationInstruction();
        destination.getData().putString("Text", station);
        var delay = new ScheduledDelay();
        delay.getData().putInt("Value", waitTicks);
        delay.getData().putInt("TimeUnit", 0);
        return new ScheduleEntry(destination, List.of(List.of(delay)));
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", name));
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", name));
    }

}
