package net.j40climb.frenchies.test;

import com.mojang.logging.LogUtils;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

final class WaystonesGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos SOURCE = new BlockPos(4, 1, 3);
    private static final String WAYSTONES = "net.blay09.mods.waystones.";
    private static Consumer<WarpResult> onWarpComplete;
    private static ServerPlayer cancelledOwner;
    private static boolean observing;

    private enum Warp {
        DEFAULT("DISABLED", false, false, false),
        ENABLED("ENABLED", false, true, false),
        CROSS_DIMENSION_SAME_DIMENSION_ONLY("SAME_DIMENSION", true, false, false),
        CROSS_DIMENSION_ENABLED("ENABLED", true, true, false),
        LEASHED("DISABLED", false, false, true),
        DENIED_LEASH("ENABLED", false, false, false),
        CANCELLED("ENABLED", false, false, false),
        WORKING_AND_PASSENGER("ENABLED", false, true, false);

        private final String petMode;
        private final boolean crossDimension;
        private final boolean petsTravel;
        private final boolean leadTravels;

        Warp(String petMode, boolean crossDimension, boolean petsTravel, boolean leadTravels) {
            this.petMode = petMode;
            this.crossDimension = crossDimension;
            this.petsTravel = petsTravel;
            this.leadTravels = leadTravels;
        }
    }

    static void travel(GameTestHelper h) {
        var sourceLevel = h.getLevel();
        var nether = sourceLevel.getServer().getLevel(Level.NETHER);
        h.assertTrue(nether != null, "The Waystones fixture requires the Nether");
        var rules = Rules.load();
        h.assertTrue(rules.petMode().equals("DISABLED") && rules.leadMode().equals("ENABLED"),
                "Run against a fresh Waystones config with the released pet and lead defaults");
        observeWarpCompletion();

        var sourcePos = h.absolutePos(SOURCE);
        var source = placeWaystone(sourceLevel, sourcePos);
        var distant = Landing.prepare(sourceLevel, sourcePos.offset(128, 12, 0));
        var crossDimension = Landing.prepare(nether, new BlockPos(sourcePos.getX(), 150, sourcePos.getZ()));
        var trial = new Trial(h, rules, source, distant, crossDimension);
        h.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup(); }

            private void cleanup() {
                onWarpComplete = null;
                cancelledOwner = null;
                trial.clear();
                rules.set("DISABLED", "ENABLED");
                distant.release();
                crossDimension.release();
            }
        });

        var sequence = h.startSequence().thenWaitUntil(() -> h.assertTrue(distant.ticking() && crossDimension.ticking(),
                "The prepared Waystone destinations are not entity-ticking yet"));
        // Each phase uses new players and dogs. Only this opt-in test changes Waystones' server rules.
        for (var warp : Warp.values()) {
            sequence.thenExecute(() -> trial.start(warp))
                    .thenWaitUntil(() -> h.assertTrue(trial.result != null, warp + ": Waystones never completed the warp"))
                    .thenExecute(() -> trial.verify(warp));
            if (warp == Warp.WORKING_AND_PASSENGER) {
                // Cross the roster's 40-tick follow check before disposing of the source vehicle.
                sequence.thenExecuteFor(60, trial::verifyPassenger);
            }
            sequence.thenExecute(trial::clear);
        }
        sequence.thenSucceed();
    }

    private static final class Trial {
        private final GameTestHelper h;
        private final Rules rules;
        private final Object source;
        private final Landing distant;
        private final Landing crossDimension;
        private final List<Pet> pets = new ArrayList<>();
        private ServerPlayer owner;
        private ServerPlayer visitor;
        //? if neoforge {
        private SophisticatedBackpackGameTests.PackedBag travelBag;
        private UUID bagDog;
        //?}
        private Entity cart;
        private FrenchieEntity passenger;
        private WarpResult result;

        private Trial(GameTestHelper h, Rules rules, Object source, Landing distant, Landing crossDimension) {
            this.h = h;
            this.rules = rules;
            this.source = source;
            this.distant = distant;
            this.crossDimension = crossDimension;
        }

        private void start(Warp warp) {
            rules.set(warp.petMode, warp == Warp.DENIED_LEASH ? "DISABLED" : "ENABLED");
            owner = player("WarpBagOwner", 4.5);
            visitor = player("WarpBagVisitor", 6.5);
            h.assertTrue(!h.getLevel().getServer().getPlayerList().isOp(owner.nameAndId()),
                    "The warp initiator must be a non-op Survival player");
            owner.giveExperiencePoints(100);
            var landing = warp.crossDimension ? crossDimension : distant;
            var follower = CompanionTravelTests.dog(h, owner);
            addPet("following Frenchie", follower, warp.petsTravel);
            //? if neoforge {
            if (warp == Warp.ENABLED || warp == Warp.CROSS_DIMENSION_ENABLED) addBackpack(follower);
            //?}
            var wolf = h.spawn(EntityType.WOLF, 4, 1, 5);
            wolf.tame(owner);
            addPet("following vanilla wolf", wolf, warp.petsTravel);
            var seated = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 5);
            seated.tame(owner);
            seated.sitDown();
            addPet("seated Frenchie", seated, false);
            var other = h.spawn(FrenchieRegistry.FRENCHIE.get(), 6, 1, 5);
            other.tame(visitor);
            addPet("visitor's Frenchie", other, false);
            var far = h.spawn(FrenchieRegistry.FRENCHIE.get(), 7, 1, 5);
            far.tame(owner);
            far.snapTo(far.position().add(0, 14, 0), 0, 0);
            far.setNoGravity(true);
            far.setNoAi(true); // Keep the dog beyond Waystones' pet search until the warp starts.
            addPet("distant Frenchie", far, false);
            if (warp.leadTravels || warp == Warp.DENIED_LEASH) {
                var leashed = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
                leashed.tame(owner);
                leashed.setLeashedTo(owner, true);
                addPet("leashed Frenchie", leashed, warp.leadTravels);
            }
            if (warp == Warp.WORKING_AND_PASSENGER) addWorkingAndPassengerPets();

            activate(owner, source);
            activate(owner, landing.waystone);
            onWarpComplete = outcome -> {
                if (outcome.initiator == owner) result = outcome;
            };
            if (warp == Warp.CANCELLED) cancelledOwner = owner;
            h.useBlock(SOURCE, owner);
            h.assertTrue(owner.containerMenu.getClass().getName().equals(WAYSTONES + "menu.WaystoneSelectionMenu"),
                    "Non-op use of the activated Waystone did not open its destination menu");
            select(owner, landing.waystone);
        }

        private ServerPlayer player(String name, double x) {
            //? if neoforge {
            if (net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration.enabled()) {
                return SophisticatedBackpackGameTests.player(h, name, x);
            }
            //?}
            return CompanionTravelTests.player(h, x, 4.5);
        }

        //? if neoforge {
        private void addBackpack(FrenchieEntity dog) {
            if (!net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration.enabled()) return;
            travelBag = SophisticatedBackpackGameTests.packedBag();
            bagDog = dog.getUUID();
            owner.setItemInHand(InteractionHand.MAIN_HAND, travelBag.stack());
            GameTestPlayers.interact(owner, dog, InteractionHand.MAIN_HAND);
            h.assertTrue(owner.getMainHandItem().isEmpty(), "The owner did not equip the original provider backpack");
            travelBag.assertExact(h, dog.backpack().wornStack());
        }
        //?}

        private void addWorkingAndPassengerPets() {
            var tracking = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
            tracking.tame(owner);
            owner.setLastDeathLocation(Optional.of(GlobalPos.of(h.getLevel().dimension(), h.absolutePos(SOURCE).south(32))));
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RECOVERY_COMPASS));
            GameTestPlayers.interact(owner, tracking, InteractionHand.MAIN_HAND);
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.assertTrue(tracking.isDeathTracking() && !tracking.isOrderedToSit(),
                    "The owner's recovery compass did not start the death-trail job");
            addPet("Frenchie tracking a death trail", tracking, false);

            passenger = h.spawn(FrenchieRegistry.FRENCHIE.get(), 7, 1, 3);
            passenger.tame(owner);
            cart = h.spawn(EntityType.MINECART, 7, 1, 3);
            h.assertTrue(passenger.startRiding(cart) && passenger.getVehicle() == cart,
                    "The Frenchie did not board the nearby minecart");
            addPet("Frenchie riding a minecart", passenger, false);
            //? if neoforge {
            if (net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsPlatform.available()) {
                var courier = CreateLogisticsGameTests.assignedNearWaystone(h, owner);
                addPet("Frenchie on a workshop route", courier, false);
                addBackpack(courier);
            }
            //?}
        }

        private void addPet(String label, TamableAnimal mob, boolean travels) {
            pets.add(new Pet(label, mob, mob.position(), travels));
        }

        private void verify(Warp warp) {
            var origin = h.getLevel();
            var landing = warp.crossDimension ? crossDimension : distant;
            var expectedError = switch (warp) {
                case DENIED_LEASH -> "LeashedWarpDenied";
                case CANCELLED -> "CancelledByEvent";
                default -> "";
            };
            h.assertTrue(result.error.equals(expectedError),
                    warp + ": expected warp error '" + expectedError + "' but got '" + result.error + "'");
            boolean ownerTravels = expectedError.isEmpty();
            h.assertTrue(result.count(owner.getUUID()) == (ownerTravels ? 1 : 0),
                    warp + ": unexpected player result count from Waystones");
            h.assertTrue(owner.level() == (ownerTravels ? landing.level : origin)
                            && (!ownerTravels || owner.distanceToSqr(Vec3.atCenterOf(landing.pos)) <= 16),
                    warp + ": the owner did not land in the expected place");
            if (!ownerTravels) {
                h.assertTrue(owner.distanceToSqr(Vec3.atCenterOf(h.absolutePos(SOURCE))) <= 16,
                        warp + ": denied warp moved the owner away from the source");
            }
            var unexpectedTransfers = new ArrayList<String>();
            for (var pet : pets) {
                var id = pet.mob.getUUID();
                var transferred = result.count(id);
                if (transferred != (pet.travels ? 1 : 0)) {
                    unexpectedTransfers.add(pet.label + " (" + id + ") transferred " + transferred + " times");
                    continue;
                }
                if (pet.travels) {
                    var arrived = landing.level.getEntity(id);
                    h.assertTrue(arrived instanceof TamableAnimal animal && animal.isOwnedBy(owner)
                                    && arrived.distanceToSqr(owner) <= 16,
                            warp + ": " + pet.label + " did not arrive with its owner and original identity");
                    if (warp.crossDimension) {
                        h.assertTrue(origin.getEntity(id) == null && pet.mob.isRemoved(),
                                warp + ": " + pet.label + " is duplicated in the source dimension");
                    }
                    if (warp.leadTravels) {
                        h.assertTrue(((TamableAnimal) arrived).getLeashHolder() == owner,
                                "Lead warp failed to restore the original leash holder");
                    }
                } else {
                    h.assertTrue(origin.getEntity(id) == pet.mob
                                    && pet.mob.position().distanceToSqr(pet.departure) <= 64
                                    && (!warp.crossDimension || landing.level.getEntity(id) == null),
                            warp + ": excluded " + pet.label + " left the source area");
                }
            }
            h.assertTrue(unexpectedTransfers.isEmpty(), warp + ": " + String.join(", ", unexpectedTransfers));
            //? if neoforge {
            if (travelBag != null) {
                var carrying = (warp.petsTravel ? landing.level : origin).getEntity(bagDog);
                h.assertTrue(carrying instanceof FrenchieEntity && owner.getInventory().countItem(travelBag.stack().getItem()) == 0,
                        warp + ": the original dog lost or duplicated its equipped backpack");
                travelBag.assertExact(h, ((FrenchieEntity) carrying).backpack().wornStack());
                if (warp == Warp.WORKING_AND_PASSENGER) {
                    h.assertTrue(((FrenchieEntity) carrying).isLogisticsWorking(),
                            "The owner's Waystone warp interrupted the excluded workshop route");
                }
            }
            //?}
            LOGGER.info("Waystones GameTest passed {}", warp);
        }

        private void verifyPassenger() {
            h.assertTrue(h.getLevel().getEntity(passenger.getUUID()) == passenger && passenger.getVehicle() == cart
                            && cart.isAlive() && cart.distanceToSqr(owner) > 48 * 48,
                    "Automatic catch-up removed the passenger from its original minecart after the Waystone warp");
        }

        private void clear() {
            for (var pet : pets) {
                var id = pet.mob.getUUID();
                for (var level : h.getLevel().getServer().getAllLevels()) {
                    var mob = level.getEntity(id);
                    if (mob != null) mob.discard();
                }
            }
            pets.clear();
            //? if neoforge {
            travelBag = null;
            bagDog = null;
            //?}
            if (cart != null) cart.discard();
            if (owner != null) CompanionTravelTests.disconnect(owner);
            if (visitor != null) CompanionTravelTests.disconnect(visitor);
            cancelledOwner = null;
            cart = null;
            passenger = null;
            owner = null;
            visitor = null;
            result = null;
        }
    }

    private record Pet(String label, TamableAnimal mob, Vec3 departure, boolean travels) {}

    private record Landing(ServerLevel level, BlockPos pos, Object waystone) {
        static Landing prepare(ServerLevel level, BlockPos pos) {
            var chunk = ChunkPos.containing(pos);
            // Pre-load terrain before the timed warp and keep the destination ticking for entity readback.
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) level.getChunk(chunk.x() + dx, chunk.z() + dz);
            }
            level.getChunkSource().addTicketWithRadius(TicketType.FORCED, chunk, 2);
            for (var floor : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, -1, 4))) {
                level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            }
            return new Landing(level, pos, placeWaystone(level, pos));
        }

        boolean ticking() {
            return level.areEntitiesActuallyLoadedAndTicking(ChunkPos.containing(pos));
        }

        void release() {
            level.getChunkSource().removeTicketWithRadius(TicketType.FORCED, ChunkPos.containing(pos), 2);
        }
    }

    private record WarpResult(Entity initiator, List<?> teleported, String error) {
        long count(UUID id) {
            return teleported.stream().map(Entity.class::cast).filter(entity -> entity.getUUID().equals(id)).count();
        }
    }

    // Reflect only at the optional provider boundary so the regular suite compiles without the provider jars.
    private static Object placeWaystone(ServerLevel level, BlockPos pos) {
        var type = field(provider("api.WaystoneTypes"), "ANDESITE", null);
        var placed = (Optional<?>) invoke(provider("api.WaystonesAPI"), "placeWaystone", null,
                new Class<?>[]{ServerLevel.class, BlockPos.class, provider("api.WaystoneType")}, level, pos, type);
        return placed.orElseThrow(() -> new IllegalStateException("Waystones could not place a stone at " + pos));
    }

    private static void activate(ServerPlayer player, Object stone) {
        invoke(provider("api.WaystonesAPI"), "activateWaystone", null,
                new Class<?>[]{ServerPlayer.class, provider("api.Waystone")}, player, stone);
    }

    private static void select(ServerPlayer player, Object stone) {
        var packetType = provider("network.message.ServerboundSelectWaystonePacket");
        try {
            var uid = invoke(provider("api.Waystone"), "getWaystoneUid", stone, new Class<?>[0]);
            var packet = packetType.getConstructor(UUID.class).newInstance(uid);
            invoke(packetType, "handle", null, new Class<?>[]{ServerPlayer.class, packetType}, player, packet);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not send the Waystones destination selection", e);
        }
    }

    private static void observeWarpCompletion() {
        if (observing) return;
        var beforeType = provider("api.event.WaystoneTeleportEvent$Before");
        registerEvent(beforeType, before -> {
            if (cancelledOwner != null && getInitiator(beforeType, before) == cancelledOwner) {
                invoke(beforeType, "setCanceled", before, new Class<?>[]{boolean.class}, true);
            }
        });
        var eventType = provider("api.event.WaystoneTeleportEvent$Complete");
        registerEvent(eventType, completion -> {
            if (onWarpComplete == null) return;
            var teleported = (List<?>) invoke(eventType, "getTeleportedEntities", completion, new Class<?>[0]);
            var error = (Optional<?>) invoke(eventType, "getTeleportError", completion, new Class<?>[0]);
            onWarpComplete.accept(new WarpResult(getInitiator(eventType, completion), teleported,
                    error.map(value -> value.getClass().getSimpleName()).orElse("")));
        });
        observing = true;
    }

    private static Entity getInitiator(Class<?> eventType, Object event) {
        var context = invoke(eventType, "getContext", event, new Class<?>[0]);
        return (Entity) invoke(provider("api.WaystoneTeleportContext"), "getEntity", context, new Class<?>[0]);
    }

    private static void registerEvent(Class<?> eventType, Consumer<Object> listener) {
        var event = field(eventType, "EVENT", null);
        invoke(classNamed("net.blay09.mods.balm.platform.event.EventMapper"), "register", event,
                new Class<?>[]{Object.class}, listener);
    }

    private record Rules(Object rules) {
        static Rules load() {
            var configType = provider("config.WaystonesConfig");
            var config = invoke(configType, "getActive", null, new Class<?>[0]);
            return new Rules(field(configType, "rules", config));
        }

        String petMode() {
            return mode("transportPets");
        }

        String leadMode() {
            return mode("transportLeashed");
        }

        private String mode(String name) {
            return ((Enum<?>) field(rules.getClass(), name, rules)).name();
        }

        void set(String petMode, String leadMode) {
            setMode("transportPets", petMode);
            setMode("transportLeashed", leadMode);
        }

        private void setMode(String name, String mode) {
            try {
                Field setting = rules.getClass().getField(name);
                for (Object option : setting.getType().getEnumConstants()) {
                    if (((Enum<?>) option).name().equals(mode)) {
                        setting.set(rules, option);
                        return;
                    }
                }
                throw new IllegalStateException("Unknown Waystones transport mode " + mode);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not update Waystones " + name, e);
            }
        }
    }

    private static Class<?> provider(String name) {
        return classNamed(WAYSTONES + name);
    }

    private static Class<?> classNamed(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("The opt-in Waystones GameTest requires compatible Waystones, Balm and Shogi jars", e);
        }
    }

    private static Object field(Class<?> type, String name, Object receiver) {
        try {
            return type.getField(name).get(receiver);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read " + type.getName() + "." + name, e);
        }
    }

    private static Object invoke(Class<?> type, String name, Object receiver, Class<?>[] parameterTypes, Object... args) {
        try {
            Method method = type.getMethod(name, parameterTypes);
            return method.invoke(receiver, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not call " + type.getName() + "." + name, e);
        }
    }
}
