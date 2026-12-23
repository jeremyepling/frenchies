package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityBatonItem;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityObstacleBlock;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

final class CompanionTravelTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static ServerPlayer player(GameTestHelper h, double x, double z) {
        var player = GameTestPlayers.connect(h);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.snapTo(h.absoluteVec(new Vec3(x, 1, z)), 0, 0);
        return player;
    }

    static void disconnect(ServerPlayer... players) {
        for (ServerPlayer player : players) {
            player.level().getServer().getPlayerList().remove(player);
        }
    }

    static FrenchieEntity dog(GameTestHelper h, ServerPlayer owner) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        return dog;
    }

    private static FrenchieEntity current(GameTestHelper h, UUID id) {
        var entity = h.getLevel().getEntity(id);
        h.assertTrue(entity instanceof FrenchieEntity, "Courier is still travelling");
        return (FrenchieEntity) entity;
    }

    static FrenchieEntity reload(GameTestHelper h, FrenchieEntity original) {
        return reload(h, original, CompanionNbt.save(original));
    }

    static FrenchieEntity reload(GameTestHelper h, FrenchieEntity original, CompoundTag saved) {
        var level = h.getLevel();
        var restored = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.LOAD);
        h.assertTrue(restored != null, "Could not reconstruct Frenchie");
        original.discard();
        CompanionNbt.load(restored, saved);
        h.assertTrue(level.addFreshEntity(restored) && restored.getUUID().equals(original.getUUID()),
                "Entity reload did not restore the same Frenchie");
        return restored;
    }

    static void fetch(GameTestHelper h) {
        var owner = player(h, 5.5, 3.5);
        var visitor = player(h, 6.5, 3.5);
        var dog = dog(h, owner);
        var id = dog.getUUID();
        var toy = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
        toy.set(DataComponents.CUSTOM_NAME, Component.literal("Pocket squeaker"));
        owner.setItemInHand(HAND, toy.copy());
        owner.setXRot(48);
        var yard = owner.getBoundingBox().inflate(8);
        var loose = new ItemEntity[1];
        ToyThrowTests.charge(h.startSequence(), h, owner, HAND, toy, 5)
                .thenExecute(() -> h.assertTrue(!dog.toyPlay().hasJob(), "Dog started fetching before impact"))
                .thenWaitUntil(() -> loose[0] = ToyThrowTests.landedToy(h, yard, toy))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getOffhandItem(), toy), "Dog never picked up the toy"))
                .thenExecute(() -> {
                    h.assertTrue(loose[0].isRemoved(), "Dog and ground both retained the thrown toy");
                    // The first pickup can be near either side of the rotated yard.
                    var nearCorner = h.absoluteVec(new Vec3(2.5, 1, 7.5));
                    var oppositeCorner = h.absoluteVec(new Vec3(8.5, 1, 2.5));
                    var handoff = dog.distanceToSqr(nearCorner) > dog.distanceToSqr(oppositeCorner)
                            ? nearCorner : oppositeCorner;
                    owner.snapTo(handoff, 0, 0);
                    owner.setOnGround(true);
                    h.assertTrue(dog.distanceToSqr(owner) > 9 && owner.getInventory().isEmpty(),
                            "Fixture must leave the named toy with the dog several blocks from the owner");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.distanceToSqr(owner) <= 1.8 * 1.8
                                && ItemStack.matches(dog.getOffhandItem(), toy) && owner.getInventory().isEmpty(),
                        "Dog did not return within handoff distance while carrying the named toy; "
                                + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> {
                    dog.sitDown();
                    var restored = reload(h, dog);
                    h.assertTrue(restored.isOrderedToSit() && ItemStack.matches(restored.getOffhandItem(), toy),
                            "Carried toy or sit order lost during reload");
                    visitor.snapTo(restored.position().add(1, 0, 0), 0, 0);
                    visitor.interactOn(restored, HAND, Vec3.ZERO);
                    h.assertTrue(visitor.getMainHandItem().isEmpty() && ItemStack.matches(restored.getOffhandItem(), toy),
                            "Visitor took the owner's toy");
                    owner.interactOn(restored, HAND, Vec3.ZERO);
                    h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy)
                                    && owner.getInventory().countItem(toy.getItem()) == 1
                                    && current(h, id).getOffhandItem().isEmpty(),
                            "The owner should recover exactly one named toy from the seated dog");
                    restored.standUp();
                })
                .thenWaitUntil(() -> h.assertTrue(current(h, id).playPose() == PlayPose.FETCH_RUN,
                        "The recovered toy did not start another round after the dog stood up"))
                .thenExecute(() -> {
                    disconnect(visitor, owner);
                }).thenSucceed();
    }

    static void fetchPartialBlock(GameTestHelper h) {
        var owner = player(h, 2.5, 2.5);
        owner.setXRot(65);
        var dog = dog(h, owner);
        var toy = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), "Recess squeaker");
        owner.setItemInHand(HAND, toy.copy());
        var loose = new ItemEntity[1];
        var yard = owner.getBoundingBox().inflate(10);
        var opening = new BlockPos(6, 1, 5);
        Vec3 mouth = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(5, 1, 5)));
        Vec3 approach = h.absoluteVec(new Vec3(4.65, 1, 5.27));
        var ceiling = Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
        // The ball fits under the 13/16-block lip. An adult Frenchie must reach in from the floor outside.
        for (var pos : BlockPos.betweenClosed(6, 1, 4, 8, 2, 6)) h.setBlock(pos, Blocks.STONE);
        h.setBlock(new BlockPos(7, 1, 5), ceiling);
        ToyThrowTests.charge(h.startSequence(), h, owner, HAND, toy, 4)
                .thenWaitUntil(() -> loose[0] = ToyThrowTests.landedToy(h, yard, toy))
                .thenExecute(() -> {
                    loose[0].setPos(h.absoluteVec(new Vec3(7.2, 1.01, 5.5)));
                    loose[0].setDeltaMovement(Vec3.ZERO);
                    dog.snapTo(mouth, 0, 0);
                    dog.setDeltaMovement(Vec3.ZERO);
                    dog.getNavigation().stop();
                    h.assertTrue(dog.toyPlay().hasJob() && dog.distanceToSqr(loose[0]) > 1.5 * 1.5
                                    && dog.distanceToSqr(loose[0]) <= 4,
                            "Dog should be fetching within reach of the sealed recess");
                    h.assertTrue(!recessVisible(h, dog, loose[0], mouth), "Sealed entrance should block the dog's view");
                })
                .thenExecuteFor(18, () -> h.assertTrue(loose[0].isAlive() && dog.getOffhandItem().isEmpty(),
                        "Dog took the ball through the sealed stone entrance"))
                .thenExecute(() -> {
                    h.setBlock(opening, ceiling);
                    h.assertTrue(recessVisible(h, dog, loose[0], mouth), "The ball must be visible from the open entrance");
                    // From here the dog overlaps the near edge of the reachable floor square at the mouth.
                    dog.snapTo(approach, 0, 0);
                    dog.setDeltaMovement(Vec3.ZERO);
                    dog.getNavigation().stop();
                    h.assertTrue(dog.distanceToSqr(loose[0]) > 4, "The dog should have to walk forward to reach the toy");
                })
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getOffhandItem(), toy),
                        "Dog could not pick up the visible ball under the low trapdoor; dog=" + h.relativeVec(dog.position())
                                + ", toy=" + h.relativeVec(loose[0].position()) + ", mouth=" + h.relativeVec(mouth)
                                + ", distance=" + dog.distanceTo(loose[0]) + ", navDone=" + dog.getNavigation().isDone()))
                .thenExecute(() -> h.assertTrue(loose[0].isRemoved() && owner.getInventory().isEmpty(),
                        "Picking up the ball left a copy on the ground or with the owner"))
                .thenWaitUntil(() -> h.assertTrue(dog.distanceToSqr(owner) <= 1.8 * 1.8,
                        "Dog did not bring the ball back to its owner"))
                .thenExecute(() -> {
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy)
                                    && owner.getInventory().countItem(toy.getItem()) == 1 && dog.getOffhandItem().isEmpty()
                                    && h.getLevel().getEntitiesOfClass(ItemEntity.class, yard,
                                    item -> item.getItem().is(toy.getItem())).isEmpty(),
                            "Handoff did not return exactly one unchanged named toy");
                    disconnect(owner);
                }).thenSucceed();
    }

    private static boolean recessVisible(GameTestHelper h, FrenchieEntity dog, ItemEntity toy, Vec3 feet) {
        var sight = new ClipContext(feet.add(0, dog.getEyeHeight(), 0), toy.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dog);
        return h.getLevel().clip(sight).getType() == HitResult.Type.MISS;
    }

    static void fetchWater(GameTestHelper h, boolean submerged) {
        // A one-block submerged shelf joins the two-block-deep bank to the deeper pool.
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 1, 9, 4, 9)) {
            boolean bank = pos.getX() <= 2 || pos.getX() == 9 || pos.getZ() == 1 || pos.getZ() == 9;
            boolean shelf = pos.getX() == 3 && pos.getY() <= 3;
            h.setBlock(pos, bank || shelf ? Blocks.STONE : Blocks.WATER);
        }
        var owner = player(h, 2.35, 5.5);
        var shore = h.absoluteVec(new Vec3(2.35, 5, 5.5));
        owner.snapTo(shore, -90, 18);
        owner.setOnGround(true);
        owner.setNoGravity(true);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 1, 5, 4);
        dog.tame(owner);
        dog.standUp();
        var toy = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
        toy.set(DataComponents.CUSTOM_NAME, Component.literal(submerged ? "Sunken squeaker" : "Floating squeaker"));
        var loose = new ItemEntity[1];
        var pool = owner.getBoundingBox().inflate(10);
        var lastDogPosition = new Vec3[]{dog.position()};
        var depth = h.absoluteVec(new Vec3(7.5, 1.1, 5.5));
        h.onEachTick(() -> {
            if (!owner.isUsingItem()) owner.doTick();
            h.assertTrue(!owner.isInWater() && owner.position().distanceToSqr(shore) < 0.01,
                    "The owner must stay on the dry dock throughout the fetch");
            h.assertTrue(dog.isAlive() && dog.position().distanceToSqr(lastDogPosition[0]) < 4,
                    "The dog needed a teleport to complete the water fetch");
            lastDogPosition[0] = dog.position();
            if (submerged && loose[0] != null && loose[0].isAlive()) holdToyAtDepth(loose[0], depth);
        });
        var onDock = h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround() && !dog.isInWater(),
                        "The dog did not start on the dry dock"))
                .thenExecute(() -> owner.setItemInHand(HAND, toy.copy()));
        ToyThrowTests.charge(onDock, h, owner, HAND, toy, 7)
                .thenWaitUntil(() -> loose[0] = ToyThrowTests.landedToy(h, pool, toy))
                .thenExecute(() -> {
                    var impact = h.relativeVec(loose[0].position());
                    h.assertTrue(impact.x >= 3 && impact.x < 9 && impact.y <= 5.1 && owner.getInventory().isEmpty(),
                            "Throw should land one named toy in the pool; impact=" + impact);
                    // Items float in Minecraft. Hold the actual thrown entity under water to exercise diving.
                    if (submerged) holdToyAtDepth(loose[0], depth);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.isInWater() && (submerged
                                ? dog.isEyeInFluid(FluidTags.WATER) && dog.adventureOutfit() == AdventureOutfit.SCUBA
                                        && !dog.hasFlotationVest()
                                : !dog.isEyeInFluid(FluidTags.WATER) && dog.adventureOutfit() == AdventureOutfit.CAPTAIN
                                        && dog.hasFlotationVest()),
                        "Dog did not reach the expected swim state; " + CompanionPlayTests.playState(h, dog)
                                + ", water=" + dog.isInWater() + ", eyesWet=" + dog.isEyeInFluid(FluidTags.WATER)
                                + ", outfit=" + dog.adventureOutfit() + ", vest=" + dog.hasFlotationVest()
                                + ", carrying=" + ItemStack.matches(dog.getOffhandItem(), toy)
                                + ", item=" + h.relativeVec(loose[0].position()) + ", removed=" + loose[0].isRemoved()))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(dog.getOffhandItem(), toy),
                        "Dog entered the pool but did not pick up the named toy; " + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> h.assertTrue(dog.isInWater() && loose[0].isRemoved() && owner.getInventory().isEmpty(),
                        "Water pickup must transfer the toy from the water to the dog exactly once"))
                .thenWaitUntil(() -> h.assertTrue(dog.onGround() && !dog.isInWater()
                                && dog.distanceToSqr(owner) <= 1.8 * 1.8 && ItemStack.matches(dog.getOffhandItem(), toy),
                        "Dog did not carry the toy out of the pool and back to the stationary owner; "
                                + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> {
                    h.assertTrue(owner.getMainHandItem().isEmpty(), "Owner must have an empty hand for the return interaction");
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(ItemStack.matches(owner.getMainHandItem(), toy)
                                    && owner.getInventory().countItem(toy.getItem()) == 1 && dog.getOffhandItem().isEmpty()
                                    && h.getLevel().getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(10),
                                    item -> item.getItem().is(toy.getItem())).isEmpty(),
                            "Handoff should leave exactly one unchanged named toy with the owner");
                    disconnect(owner);
                }).thenSucceed();
    }

    private static void holdToyAtDepth(ItemEntity toy, Vec3 depth) {
        toy.setPos(depth);
        toy.setDeltaMovement(Vec3.ZERO);
    }

    static void captain(GameTestHelper h) {
        var owner = player(h, 4.5, 4.5);
        var guest = player(h, 6.5, 4.5);
        var dog = dog(h, owner);
        var boat = h.spawn(EntityType.OAK_BOAT, 5, 1, 6);
        h.assertTrue(!dog.hasFlotationVest(), "Frenchie showed its flotation vest on land");
        var hurdle = new BlockPos(3, 1, 3);
        h.setBlock(hurdle, FrenchieRegistry.AGILITY_HURDLE.get().defaultBlockState()
                .setValue(AgilityObstacleBlock.FACING, Direction.WEST));
        var entry = h.absoluteVec(new Vec3(5.5, 1, 3.5));
        dog.snapTo(entry, 90, 0);
        var baton = new ItemStack(FrenchieRegistry.AGILITY_BATON.get());
        h.assertTrue(AgilityBatonItem.addObstacle(baton, h.getLevel(), h.absolutePos(hurdle), true),
                "Could not record the hurdle near the boat");
        owner.setItemInHand(HAND, baton);
        GameTestPlayers.interact(owner, dog, HAND);
        h.assertTrue(dog.agility().isActive(), "Agility did not start before boarding the boat");
        owner.interactOn(boat, HAND, Vec3.ZERO);
        h.startSequence()
                .thenExecuteFor(5, () -> {
                    h.assertTrue(owner.getVehicle() == boat, "The owner did not stay in the boat");
                    h.assertTrue(!dog.isPassenger(), "The Frenchie boarded during the agility course");
                    h.assertTrue(dog.agility().isActive(), "The agility course stopped before the boarding check completed");
                    h.assertTrue(dog.distanceToSqr(boat) <= 36 && dog.hasLineOfSight(boat)
                                    && !dog.getBoundingBox().intersects(boat.getBoundingBox()),
                            "The boat must be in boarding range and sight without touching the course dog");
                })
                .thenExecute(() -> {
                    h.assertTrue(dog.position().distanceToSqr(entry) > 0.04,
                            "The Frenchie did not advance on the course before canceling");
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(!dog.agility().isActive(), "Using the baton again did not cancel the course");
                })
                .thenWaitUntil(() -> h.assertTrue(owner.getVehicle() == boat && dog.getVehicle() == boat,
                        "Following Frenchie did not automatically board the owner's boat"))
                .thenExecute(() -> {
                    h.assertTrue(!dog.hasFlotationVest(), "Captain showed a vest in a dry boat");
                    guest.interactOn(boat, HAND, Vec3.ZERO);
                    h.assertTrue(guest.getVehicle() == boat && boat.getControllingPassenger() == owner,
                            "Frenchie took the second player seat or displaced the driver");
                    // Three water blocks across, with a solid dock near either passenger.
                    for (var pos : BlockPos.betweenClosed(new BlockPos(3, 1, 4), new BlockPos(7, 1, 8))) {
                        boolean dock = pos.getX() == 3 || pos.getX() == 7 || pos.getZ() == 4 || pos.getZ() == 8;
                        h.setBlock(pos, dock ? Blocks.STONE : Blocks.WATER);
                    }
                })
                .thenWaitUntil(() -> h.assertTrue(dog.getVehicle() == boat && dog.hasFlotationVest()
                                && dog.adventureOutfit() == AdventureOutfit.CAPTAIN,
                        "Floating captain never showed its vest and cap"))
                .thenExecute(() -> {
                    Vec3 bow = new Vec3(0, 0, 1).yRot(-boat.getYRot() * Mth.DEG_TO_RAD);
                    h.assertTrue(dog.position().subtract(boat.position()).dot(bow) > 0.5,
                            "Dressed captain did not stay at the bow");
                })
                .thenExecute(owner::stopRiding)
                .thenWaitUntil(() -> h.assertTrue(!dog.isPassenger() && !dog.isInWater()
                                && h.getLevel().getBlockState(dog.blockPosition().below()).is(Blocks.STONE),
                        "Captain failed to disembark onto the safe dock when its owner left"))
                .thenExecute(() -> {
                    h.assertTrue(guest.getVehicle() == boat && !dog.hasFlotationVest(),
                            "Owner exit ejected the second player or left the dog wearing the vest");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.adventureOutfit() != AdventureOutfit.CAPTAIN,
                        "Frenchie kept its captain hat after disembarking"))
                .thenExecute(() -> {
                    h.assertTrue(!reload(h, dog).hasFlotationVest(), "Reload restored a vest on dry ground");
                    disconnect(guest, owner);
                }).thenSucceed();
    }

}
