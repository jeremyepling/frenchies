package net.j40climb.frenchies.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayStages;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.compat.create.ExerciseWheel;
import net.j40climb.frenchies.compat.create.ExerciseWheelEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

final class ExerciseWheelGameTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void power(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5, 2);
        var visitor = CompanionTravelTests.player(h, 7, 2);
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

    static void custody(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5, 2);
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
                                    && packed.frenchieNBT().getUUID("UUID").equals(dogId)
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

    static void digWheelPack(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 4.5);
        var station = station(h, 4);
        // Start centered over the eligible dirt, as in the shared digging test. The wheel is
        // outside the patch, and reaching DIG does not depend on a path around its collision.
        var patch = new BlockPos(6, 1, 5);
        for (int x = 4; x <= 8; x++) {
            for (int z = 3; z <= 7; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
        }
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), patch.getX(), patch.getY(), patch.getZ());
        dog.setAge(0);
        dog.tame(owner);
        dog.standUp();
        dog.setCustomName(Component.literal("Dig and wheel"));
        UUID id = dog.getUUID();
        CompanionRoster.tamed(owner, dog);
        var breakAt = h.absolutePos(new BlockPos(2, 1, 5));
        var whistle = new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get());
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Dog never landed at the dirt patch"))
                .thenExecute(() -> {
                    h.assertTrue(dog.blockPosition().equals(h.absolutePos(patch))
                                    && h.getLevel().getBlockState(dog.blockPosition().below()).is(Blocks.DIRT),
                            "Dog did not spawn on the centered dirt patch");
                    // Exercise the goal directly so the shovel's random invitation cannot skip the interruption.
                    h.assertTrue(dog.requestDigging(breakAt), "The dog rejected the digging patch");
                })
                .thenWaitUntil(() -> h.assertTrue(dog.digStage() == PlayStages.Digging.DIG,
                        "Digging never reached DIG: stage=" + dog.digStage()
                                + ", position=" + h.relativePos(dog.blockPosition()) + ", eligible=" + dog.canPlay()))
                .thenExecute(() -> {
                    h.assertTrue(dog.getMouthItem().isEmpty(), "Digging had already produced a stick");
                    click(owner, station.pos, whistle);
                    station.assigned(dog);
                    h.assertTrue(dog.digStage() == PlayStages.Digging.NONE,
                            "Wheel assignment retained the running dig job");
                })
                .thenWaitUntil(() -> station.speed(8))
                .thenExecute(() -> {
                    owner.snapTo(h.absoluteVec(new Vec3(7.5, 1, 2.5)), 0, 0);
                    CompanionWhistleTests.whistle(owner, false);
                })
                .thenWaitUntil(() -> {
                    station.unassigned(id);
                    station.speed(0);
                    var recalled = live(h, owner, id);
                    h.assertTrue(recalled.exerciseWheel() == null && recalled.respondingToWhistle()
                                    && recalled.canOwnerInteract(owner),
                            "Whistle did not disengage the wheel and call the dog into carry range");
                })
                .thenExecute(() -> {
                    var recalled = live(h, owner, id);
                    owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
                    owner.setItemInHand(HAND, ItemStack.EMPTY);
                    owner.setShiftKeyDown(true);
                    GameTestPlayers.interact(owner, recalled, HAND);
                    owner.setShiftKeyDown(false);
                    h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.CARRY) == 1, "Front Pack pickup was rejected");
                    var pack = FrontpackAttachments.pack(owner);
                    h.assertTrue(pack.hasCarriedFrenchie() && pack.frenchieNBT().getUUID("UUID").equals(id)
                                    && h.getLevel().getEntity(id) == null,
                            "Front Pack did not take sole custody of the same Frenchie");
                })
                .thenExecuteAfter(10, () -> {
                    station.unassigned(id);
                    station.speed(0);
                    h.assertTrue(h.getLevel().getEntity(id) == null, "A pending wheel job respawned the carried dog");
                    owner.setShiftKeyDown(true);
                    h.assertTrue(OwnerMenu.openPacked(owner), "Front Pack did not open its release menu");
                    owner.setShiftKeyDown(false);
                    h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN) == 1,
                            "Front Pack refused to put the dog down on open ground");
                })
                .thenExecuteFor(55, () -> {
                    var restored = live(h, owner, id);
                    station.unassigned(id);
                    station.speed(0);
                    h.assertTrue(restored.exerciseWheel() == null && restored.digStage() == PlayStages.Digging.NONE
                                    && restored.getMouthItem().isEmpty() && !restored.isOrderedToSit()
                                    && !restored.respondingToWhistle() && !FrontpackAttachments.pack(owner).hasCarriedFrenchie()
                                    && h.getLevel().getEntitiesOfClass(FrenchieEntity.class, restored.getBoundingBox().inflate(48),
                                            candidate -> candidate.isOwnedBy(owner)).size() == 1,
                            "Front Pack release revived digging, wheel work, recall, or duplicate custody");
                })
                .thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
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
        var wheel = ExerciseWheel.BLOCK.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        var shaft = AllBlocks.SHAFT.get()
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
        owner.gameMode.useItemOn(owner, owner.serverLevel(), item, HAND, hit);
    }

    private static void move(ServerPlayer owner, BlockPos pos) {
        owner.setPos(Vec3.atBottomCenterOf(pos));
    }
}
