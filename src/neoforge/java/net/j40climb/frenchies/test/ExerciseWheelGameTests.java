package net.j40climb.frenchies.test;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.netty.channel.embedded.EmbeddedChannel;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.compat.create.ExerciseWheelEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Arrays;
import java.util.UUID;
import java.util.function.Consumer;

@EventBusSubscriber(modid = Frenchies.MOD_ID)
public final class ExerciseWheelGameTests {
    public static final Identifier WHEEL = id("exercise_wheel");
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        if (!Arrays.asList(System.getProperty("neoforge.enabledGameTestNamespaces", "").split(",")).contains(Frenchies.MOD_ID)) return;
        if (ModList.get().isLoaded("create")) {
            register(event, "exercise_wheel_power", 1550, Native::power);
            register(event, "exercise_wheel_dog_custody", 420, Native::custody);
        } else {
            register(event, "exercise_wheel_absent", 20, h -> {
                h.assertTrue(!BuiltInRegistries.BLOCK.containsKey(WHEEL)
                                && !BuiltInRegistries.ITEM.containsKey(WHEEL)
                                && !BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(WHEEL),
                        "The exercise wheel registered without Create");
                h.succeed();
            });
        }
    }

    private static void register(RegisterGameTestsEvent event, String name, int duration, Consumer<GameTestHelper> test) {
        var environment = event.registerEnvironment(id(name), new TestEnvironmentDefinition.AllOf());
        //? if >=26.3 {
        /*var data = new TestData<>(environment, net.minecraft.world.level.Level.OVERWORLD, id("companion_yard"),
                duration, 20, true, Rotation.NONE, false, 1, 1, false, 0);
        *///?} else {
        var data = new TestData<>(environment, id("companion_yard"), duration, 20, true,
                Rotation.NONE, false, 1, 1, false, 0);
        //?}
        event.registerTest(id(name), new SimpleGameTestInstance(data, test));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, path);
    }

    private static final class Native {
        private static void power(GameTestHelper h) {
            var owner = player(h, "WheelOwner", 5, 2);
            var visitor = player(h, "WheelGuest", 7, 2);
            var left = station(h, 4);
            var right = station(h, 7);
            var first = dog(h, owner, 3.5, 3.5, "Copper");
            var second = dog(h, owner, 7.5, 3.5, "Maple");
            CompanionRoster.tamed(owner, first);

            h.startSequence().thenExecuteAfter(5, () -> {
                left.speed(0);
                right.speed(0);
                click(visitor, left.pos, ItemStack.EMPTY);
                left.unassigned(first.getUUID());
                click(owner, left.pos, new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get()));
                left.assigned(first);
            }).thenWaitUntil(() -> {
                left.speed(8);
                h.assertTrue(left.wheel().getOrCreateNetwork().calculateCapacity() == 64,
                        "Create network did not expose 64 SU");
            }).thenExecute(() -> {
                click(visitor, left.pos, ItemStack.EMPTY);
                left.assigned(first);
                owner.setItemInHand(HAND, new ItemStack(Items.LEAD));
                GameTestPlayers.interact(owner, second, HAND);
                h.assertTrue(second.getLeashHolder() == owner, "Leashing the second dog failed");
                click(owner, right.pos, ItemStack.EMPTY);
                right.assigned(second);
                h.assertTrue(!second.isLeashed(), "Boarding did not release the lead");
            }).thenWaitUntil(() -> {
                left.speed(8);
                right.speed(8);
            }).thenExecute(() -> {
                click(owner, right.pos, ItemStack.EMPTY);
                right.unassigned(second.getUUID());
                h.assertTrue(second.exerciseWheel() == null && second.isAlive(),
                        "Releasing the second dog lost the dog or its assignment");
            }).thenWaitUntil(() -> {
                left.speed(8);
                right.speed(0);
            }).thenWaitUntil(() -> {
                left.assigned(first);
                left.speed(0);
                h.assertTrue(!first.runningOnWheel(), "The dog kept running through its scheduled break");
                h.assertTrue(h.getTick() >= 1200 && h.getTick() < 1230, "The first break occurred outside the 1200-tick duty cycle");
            }).thenWaitUntil(() -> {
                left.assigned(first);
                left.speed(8);
                h.assertTrue(first.runningOnWheel() && h.getTick() >= 1360 && h.getTick() < 1390,
                        "The dog did not restart after its 160-tick break");
            }).thenExecute(() -> {
                move(owner, left.pos.north(2));
                h.assertTrue(owner.gameMode.destroyBlock(left.pos), "Breaking the occupied wheel failed");
            }).thenWaitUntil(() -> {
                h.assertTrue(left.shaft().getSpeed() == 0 && first.exerciseWheel() == null,
                        "Breaking the occupied wheel retained rotation or a dog's wheel job");
                h.assertTrue(h.getLevel().getEntity(first.getUUID()) == first && first.isOwnedBy(owner),
                        "Breaking the wheel lost its original dog");
            }).thenSucceed();
        }

        private static void custody(GameTestHelper h) {
            var owner = player(h, "WheelRecall", 5, 2);
            var station = station(h, 4);
            var original = dog(h, owner, 3.5, 3.5, "Brass");
            UUID dogId = original.getUUID();
            CompanionRoster.tamed(owner, original);
            var whistle = new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get());
            h.startSequence().thenExecuteAfter(5, () -> click(owner, station.pos, whistle))
                    .thenWaitUntil(() -> {
                        station.assigned(original);
                        station.speed(8);
                    }).thenExecute(() -> owner.getMainHandItem().use(owner.level(), owner, HAND))
                    .thenWaitUntil(() -> {
                        station.unassigned(dogId);
                        station.speed(0);
                        var recalled = live(h, owner, dogId);
                        h.assertTrue(recalled.exerciseWheel() == null, "Whistle returned a wheel assignment to the dog");
                    }).thenExecute(() -> click(owner, station.pos, whistle))
                    .thenWaitUntil(() -> {
                        station.assigned(live(h, owner, dogId));
                        station.speed(8);
                    }).thenExecute(() -> {
                        owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
                        owner.setItemInHand(HAND, ItemStack.EMPTY);
                        move(owner, station.pos.north(2));
                        var runner = live(h, owner, dogId);
                        owner.setShiftKeyDown(true);
                        GameTestPlayers.interact(owner, runner, HAND);
                        owner.setShiftKeyDown(false);
                        station.assigned(runner);
                        h.assertTrue(!FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                                "Opening the owner menu moved the runner into the pack");
                        h.assertTrue(OwnerMenu.respond(owner, dogId, OwnerMenu.Action.CARRY) == 1,
                                "The owner menu refused to carry the wheel runner");
                        var packed = FrontpackAttachments.pack(owner);
                        h.assertTrue(packed.hasCarriedFrenchie()
                                        && packed.frenchieNBT().read("UUID", UUIDUtil.CODEC).filter(dogId::equals).isPresent()
                                        && h.getLevel().getEntity(dogId) == null,
                                "Frontpack pickup did not move the original dog to the pack");
                        station.unassigned(dogId);
                    }).thenWaitUntil(() -> station.speed(0)).thenExecute(() -> {
                        move(owner, station.pos.north(2));
                        owner.setYRot(180);
                        FrontpackEvents.putDown(owner);
                    }).thenWaitUntil(() -> {
                        var restored = live(h, owner, dogId);
                        h.assertTrue(restored.exerciseWheel() == null && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                                "Frontpack release duplicated the dog or restored a stale wheel assignment");
                    }).thenSucceed();
        }

        private static FrenchieEntity live(GameTestHelper h, ServerPlayer owner, UUID id) {
            var entity = h.getLevel().getEntity(id);
            h.assertTrue(entity instanceof FrenchieEntity dog && dog.isAlive() && dog.isOwnedBy(owner),
                    "The original owned dog " + id + " did not return");
            return (FrenchieEntity) entity;
        }

        private static Station station(GameTestHelper h, int x) {
            var pos = h.absolutePos(new BlockPos(x, 1, 5));
            var level = h.getLevel();
            var wheel = BuiltInRegistries.BLOCK.getValue(WHEEL).defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            var shaft = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("create", "shaft"))
                    .defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            level.setBlock(pos, wheel, Block.UPDATE_ALL);
            level.setBlock(pos.south(), shaft, Block.UPDATE_ALL);
            return new Station(h, pos);
        }

        private record Station(GameTestHelper h, BlockPos pos) {
            ExerciseWheelEntity wheel() {
                return (ExerciseWheelEntity) h.getLevel().getBlockEntity(pos);
            }

            KineticBlockEntity shaft() {
                return (KineticBlockEntity) h.getLevel().getBlockEntity(pos.south());
            }

            void speed(int rpm) {
                h.assertTrue(shaft() != null && Math.abs(shaft().getSpeed()) == rpm && wheel().getGeneratedSpeed() == rpm,
                        "Expected wheel and native shaft at " + rpm + " RPM, got "
                                + wheel().getGeneratedSpeed() + " and " + shaft().getSpeed());
            }

            void assigned(FrenchieEntity dog) {
                h.assertTrue(wheel().hasRunner(dog.getUUID())
                                && GlobalPos.of(h.getLevel().dimension(), pos).equals(dog.exerciseWheel())
                                && h.getLevel().getEntity(dog.getUUID()) == dog,
                        "Wheel and original dog did not retain reciprocal links");
            }

            void unassigned(UUID dog) {
                h.assertTrue(!wheel().hasRunner(dog), "Wheel retained a released or unowned dog");
            }
        }

        private static FrenchieEntity dog(GameTestHelper h, ServerPlayer owner, double x, double z, String name) {
            var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), new Vec3(x, 1, z));
            dog.setAge(0);
            dog.tame(owner);
            dog.setCustomName(Component.literal(name));
            return dog;
        }

        private static void click(ServerPlayer owner, BlockPos pos, ItemStack item) {
            owner.setItemInHand(HAND, item);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
            owner.gameMode.useItemOn(owner, owner.level(), item, HAND, hit);
        }

        private static ServerPlayer player(GameTestHelper h, String name, int x, int z) {
            ServerLevel level = h.getLevel();
            var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
            var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {};
            var conn = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(conn);
            NetworkRegistry.configureMockConnection(conn);
            level.getServer().getPlayerList().placeNewPlayer(conn, player, cookie);
            player.setGameMode(GameType.SURVIVAL);
            move(player, h.absolutePos(new BlockPos(x, 1, z)));
            h.testInfo.addListener(new GameTestListener() {
                @Override public void testStructureLoaded(GameTestInfo info) {}
                @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
                @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { CompanionTravelTests.disconnect(player); }
                @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { CompanionTravelTests.disconnect(player); }
            });
            return player;
        }

        private static void move(ServerPlayer owner, BlockPos pos) {
            owner.setPos(Vec3.atBottomCenterOf(pos));
        }
    }
}
