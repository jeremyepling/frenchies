package net.j40climb.frenchies.test;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.menu.WaystoneSelectionMenu;
//? if >=26.1 {
import net.blay09.mods.waystones.api.WaystoneTypes;
import net.blay09.mods.waystones.config.WaystonesConfig.TransportMobs;
import net.blay09.mods.waystones.network.message.ServerboundSelectWaystonePacket;
//?} else {
/*import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.WaystoneStyles;
import net.blay09.mods.waystones.config.WaystonesConfigData.TransportMobs;
import net.blay09.mods.waystones.network.message.SelectWaystoneMessage;
*///?}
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
import net.minecraft.server.network.CommonListenerCookie;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class WaystonesTravelTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos SOURCE = new BlockPos(4, 1, 3);
    private static Trial active;
    private static boolean observing;

    private enum Warp {
        DEFAULT(TransportMobs.DISABLED, false, false, false),
        SAME_DIMENSION(TransportMobs.SAME_DIMENSION, false, true, false),
        ENABLED(TransportMobs.ENABLED, false, true, false),
        CROSS_DIMENSION_SAME_DIMENSION_ONLY(TransportMobs.SAME_DIMENSION, true, false, false),
        CROSS_DIMENSION_ENABLED(TransportMobs.ENABLED, true, true, false),
        LEASHED(TransportMobs.DISABLED, false, false, true),
        DENIED_LEASH(TransportMobs.ENABLED, false, false, false),
        CANCELLED(TransportMobs.ENABLED, false, false, false),
        WORKING_AND_PASSENGER(TransportMobs.ENABLED, false, true, false);

        private final TransportMobs petMode;
        private final boolean crossDimension;
        private final boolean petsTravel;
        private final boolean leadTravels;

        Warp(TransportMobs petMode, boolean crossDimension, boolean petsTravel, boolean leadTravels) {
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
        //? if >=26.1 {
        var rules = WaystonesConfig.getActive().rules;
        //?} else {
        /*var rules = WaystonesConfig.getActive().teleports;
        *///?}
        h.assertTrue(rules.transportPets == TransportMobs.DISABLED && rules.transportLeashed == TransportMobs.ENABLED,
                "Run against a fresh Waystones config with the released pet and lead defaults");
        observeWarpCompletion();

        var sourcePos = h.absolutePos(SOURCE);
        var source = placeWaystone(sourceLevel, sourcePos);
        var distant = Landing.prepare(sourceLevel, sourcePos.offset(128, 12, 0));
        var crossDimension = Landing.prepare(nether, new BlockPos(sourcePos.getX(), 150, sourcePos.getZ()));
        var trial = new Trial(h, source, distant, crossDimension);
        active = trial;
        h.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) {
                LOGGER.error("companion_waystones source={} distant={} nether={} warp={} owner={} completed={}",
                        sourcePos, distant.describe(), crossDimension.describe(), trial.warp,
                        trial.owner == null ? null : trial.owner.position(), trial.result != null);
                cleanup();
            }

            private void cleanup() {
                active = null;
                rules.transportPets = TransportMobs.DISABLED;
                rules.transportLeashed = TransportMobs.ENABLED;
                trial.clear();
                distant.release();
                crossDimension.release();
            }
        });

        var pacer = new GameTestPacer();
        var sequence = h.startSequence().thenWaitUntil(() -> {
            if (distant.ticking() && crossDimension.ticking()) return;
            pacer.yieldToWorkers();
            h.assertTrue(false, "The prepared Waystone destinations are not entity-ticking yet: "
                    + distant.describe() + ", " + crossDimension.describe());
        });
        // Each phase uses new players and dogs. Only this opt-in test changes Waystones' server rules.
        for (var warp : Warp.values()) {
            sequence.thenExecute(() -> {
                        rules.transportPets = warp.petMode;
                        rules.transportLeashed = warp == Warp.DENIED_LEASH ? TransportMobs.DISABLED : TransportMobs.ENABLED;
                        trial.start(warp);
                    })
                    .thenWaitUntil(() -> h.assertTrue(trial.result != null, warp + ": Waystones never completed the warp"))
                    .thenExecute(() -> trial.verify(warp));
            if (warp == Warp.WORKING_AND_PASSENGER) {
                // Cross the roster's 40-tick follow check before disposing of the source vehicle.
                sequence.thenExecuteFor(60, trial::verifyPassenger);
            } else if (warp == Warp.DENIED_LEASH || warp == Warp.CANCELLED) {
                sequence.thenExecuteAfter(1, () -> trial.verify(warp));
            }
            sequence.thenExecute(() -> {
                trial.clear();
                LOGGER.info("Waystones GameTest passed {}", warp);
            });
        }
        sequence.thenSucceed();
    }

    private static final class Trial {
        private final GameTestHelper h;
        private final Waystone source;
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
        private FrenchieEntity seated;
        private FrenchieEntity tracking;
        private FrenchieEntity leashed;
        private FrenchieEntity passenger;
        private boolean cancel;
        private Warp warp;
        private WaystoneTeleportEvent.Complete result;

        private Trial(GameTestHelper h, Waystone source, Landing distant, Landing crossDimension) {
            this.h = h;
            this.source = source;
            this.distant = distant;
            this.crossDimension = crossDimension;
        }

        private void start(Warp warp) {
            this.warp = warp;
            cancel = warp == Warp.CANCELLED;
            owner = player("WarpBagOwner", 4.5);
            visitor = player("WarpBagVisitor", 6.5);
            //? if >=26.1 {
            var profile = owner.nameAndId();
            //?} else {
            /*var profile = owner.getGameProfile();
            *///?}
            h.assertTrue(!owner.isCreative() && !h.getLevel().getServer().getPlayerList().isOp(profile),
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
            seated = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 5);
            seated.tame(owner);
            seated.sitDown();
            addPet("seated Frenchie", seated, false);
            var other = h.spawn(FrenchieRegistry.FRENCHIE.get(), 6, 1, 5);
            other.tame(visitor);
            other.standUp();
            addPet("visitor's Frenchie", other, false);
            var far = h.spawn(FrenchieRegistry.FRENCHIE.get(), 7, 1, 5);
            far.tame(owner);
            far.snapTo(far.position().add(0, 14, 0), 0, 0);
            far.setNoGravity(true);
            far.setNoAi(true); // Keep the dog beyond Waystones' pet search until the warp starts.
            addPet("distant Frenchie", far, false);
            if (warp.leadTravels || warp == Warp.DENIED_LEASH) {
                leashed = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
                leashed.tame(owner);
                leashed.setLeashedTo(owner, true);
                addPet("leashed Frenchie", leashed, warp.leadTravels);
            }
            if (warp == Warp.WORKING_AND_PASSENGER) addWorkingAndPassengerPets();

            WaystonesAPI.activateWaystone(owner, source);
            WaystonesAPI.activateWaystone(owner, landing.waystone);
            h.useBlock(SOURCE, owner);
            h.assertTrue(owner.containerMenu instanceof WaystoneSelectionMenu,
                    "Non-op use of the activated Waystone did not open its destination menu");
            var uid = landing.waystone.getWaystoneUid();
            //? if >=26.1 {
            ServerboundSelectWaystonePacket.handle(owner, new ServerboundSelectWaystonePacket(uid));
            //?} else {
            /*SelectWaystoneMessage.handle(owner, new SelectWaystoneMessage(uid));
            *///?}
        }

        private ServerPlayer player(String name, double x) {
            var level = h.getLevel();
            var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
            var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {};
            GameTestPlayers.join(h, player, cookie);
            player.setGameMode(GameType.SURVIVAL);
            player.snapTo(h.absoluteVec(new Vec3(x, 1, 4.5)), 0, 0);
            return player;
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
            tracking = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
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
            passenger.standUp();
            cart = h.spawn(EntityType.MINECART, 7, 1, 3);
            h.assertTrue(passenger.startRiding(cart) && passenger.getVehicle() == cart,
                    "The Frenchie did not board the nearby minecart");
            addPet("Frenchie riding a minecart", passenger, false);
        }

        private void addPet(String label, TamableAnimal mob, boolean travels) {
            pets.add(new Pet(label, mob, mob.position(), mob.getOwnerReference().getUUID(), travels));
        }

        private long count(UUID id) {
            return result.getTeleportedEntities().stream().filter(entity -> entity.getUUID().equals(id)).count();
        }

        private void verify(Warp warp) {
            var origin = h.getLevel();
            var landing = warp.crossDimension ? crossDimension : distant;
            var expectedError = switch (warp) {
                case DENIED_LEASH -> "LeashedWarpDenied";
                case CANCELLED -> "CancelledByEvent";
                default -> "";
            };
            var error = result.getTeleportError().map(value -> value.getClass().getSimpleName()).orElse("");
            h.assertTrue(error.equals(expectedError),
                    warp + ": expected warp error '" + expectedError + "' but got '" + error + "'");
            boolean ownerTravels = expectedError.isEmpty();
            h.assertTrue(count(owner.getUUID()) == (ownerTravels ? 1 : 0),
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
                var transferred = count(id);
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
                                    && pet.owner.equals(pet.mob.getOwnerReference().getUUID())
                                    && pet.mob.position().distanceToSqr(pet.departure) <= 64
                                    && (!warp.crossDimension || landing.level.getEntity(id) == null),
                            warp + ": excluded " + pet.label + " left the source area");
                }
            }
            h.assertTrue(unexpectedTransfers.isEmpty(), warp + ": " + String.join(", ", unexpectedTransfers));
            h.assertTrue(seated.isOrderedToSit(), warp + ": the seated Frenchie lost its sit order");
            if (warp == Warp.WORKING_AND_PASSENGER) {
                h.assertTrue(tracking.isDeathTracking(), "The warp cancelled the Frenchie's active death trail");
            }
            if (warp == Warp.DENIED_LEASH) {
                h.assertTrue(leashed.getLeashHolder() == owner, "The denied warp broke the Frenchie's lead");
            }
            //? if neoforge {
            if (travelBag != null) {
                var carrying = (warp.petsTravel ? landing.level : origin).getEntity(bagDog);
                h.assertTrue(carrying instanceof FrenchieEntity && owner.getInventory().countItem(travelBag.stack().getItem()) == 0,
                        warp + ": the original dog lost or duplicated its equipped backpack");
                travelBag.assertExact(h, ((FrenchieEntity) carrying).backpack().wornStack());
            }
            //?}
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
            cart = null;
            seated = null;
            tracking = null;
            leashed = null;
            passenger = null;
            owner = null;
            visitor = null;
            result = null;
        }
    }

    private record Pet(String label, TamableAnimal mob, Vec3 departure, UUID owner, boolean travels) {}

    private record Landing(ServerLevel level, BlockPos pos, Waystone waystone) {
        static Landing prepare(ServerLevel level, BlockPos pos) {
            var chunk = ChunkPos.containing(pos);
            // Pre-load terrain before the timed warp and keep the destination ticking for entity readback.
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) level.getChunk(chunk.x() + dx, chunk.z() + dz);
            }
            level.getChunkSource().addTicketWithRadius(TicketType.FORCED, chunk, 2);
            for (var floor : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, -1, 4))) {
                level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
                for (int dy = 1; dy <= 3; dy++) level.setBlockAndUpdate(floor.above(dy), Blocks.AIR.defaultBlockState());
            }
            return new Landing(level, pos, placeWaystone(level, pos));
        }

        boolean ticking() {
            var chunk = ChunkPos.containing(pos);
            return level.areEntitiesActuallyLoadedAndTicking(chunk);
        }

        String describe() {
            return level.dimension() + " " + pos + " loaded=" + level.hasChunkAt(pos) + " ticking=" + ticking();
        }

        void release() {
            var chunk = ChunkPos.containing(pos);
            level.getChunkSource().removeTicketWithRadius(TicketType.FORCED, chunk, 2);
        }
    }

    private static Waystone placeWaystone(ServerLevel level, BlockPos pos) {
        //? if >=26.1 {
        var style = WaystoneTypes.ANDESITE;
        //?} else {
        /*var style = WaystoneStyles.DEFAULT;
        *///?}
        return WaystonesAPI.placeWaystone(level, pos, style)
                .orElseThrow(() -> new IllegalStateException("Waystones could not place a stone at " + pos));
    }

    private static void observeWarpCompletion() {
        if (observing) return;
        //? if >=26.1 {
        WaystoneTeleportEvent.Before.EVENT.register(event -> {
            if (shouldCancel(event.getContext().getEntity())) event.setCanceled(true);
        });
        WaystoneTeleportEvent.Complete.EVENT.register(WaystonesTravelTests::completed);
        //?} else {
        /*Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, event -> {
            if (shouldCancel(event.getContext().getEntity())) event.setCanceled(true);
        });
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Complete.class, WaystonesTravelTests::completed);
        *///?}
        observing = true;
    }

    private static boolean shouldCancel(Entity initiator) {
        return active != null && active.cancel && initiator == active.owner;
    }

    private static void completed(WaystoneTeleportEvent.Complete event) {
        if (active != null && event.getContext().getEntity() == active.owner) active.result = event;
    }
}
