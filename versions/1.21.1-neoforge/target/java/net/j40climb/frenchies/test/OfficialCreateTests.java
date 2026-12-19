package net.j40climb.frenchies.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.compat.create.ExerciseWheel;
import net.j40climb.frenchies.compat.create.ExerciseWheelEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class OfficialCreateTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void wheel(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 2.5);
        var dog = CompanionWhistleTests.dog(h, owner, 3, 3);
        CompanionRoster.tamed(owner, dog);
        var pos = new BlockPos(4, 1, 5);
        h.setBlock(pos, ExerciseWheel.BLOCK.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        h.setBlock(pos.south(), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        var wheel = (ExerciseWheelEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
        var shaft = (KineticBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos.south()));
        owner.setItemInHand(HAND, new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get()));
        h.startSequence().thenExecuteAfter(5, () -> {
            h.assertTrue(shaft.getSpeed() == 0, "Unoccupied wheel generated power");
            click(owner, h.absolutePos(pos), Direction.NORTH);
        }).thenWaitUntil(() -> h.assertTrue(wheel.hasRunner(dog.getUUID()) && dog.exerciseWheel() != null
                        && Math.abs(shaft.getSpeed()) == CompanionSettings.exerciseWheelRpm(),
                "Whistle assignment never powered the connected Create shaft"))
                .thenExecute(() -> dog.sitDown())
                .thenWaitUntil(() -> h.assertTrue(!wheel.hasRunner(dog.getUUID()) && dog.exerciseWheel() == null
                                && shaft.getSpeed() == 0 && dog.isOrderedToSit(),
                        "Explicit sit did not release the runner and stop the shaft"))
                .thenSucceed();
    }

    static void logistics(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3);
        var dog = CompanionWhistleTests.dog(h, owner, 3, 5);
        var source = h.absolutePos(new BlockPos(3, 0, 5));
        var dest = new BlockPos(8, 1, 5);
        h.setBlock(dest, Blocks.CHEST);
        var chest = (ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(dest));
        owner.setItemInHand(HAND, AllItems.WRENCH.asStack());
        owner.setShiftKeyDown(true);
        GameTestPlayers.interact(owner, dog, HAND);
        owner.setShiftKeyDown(false);
        click(owner, source, Direction.UP);
        click(owner, h.absolutePos(dest), Direction.WEST);
        GameTestPlayers.interact(owner, dog, HAND);
        h.assertTrue(dog.logistics().active() && dog.logistics().pickup().pos().equals(source)
                        && dog.logistics().destination().pos().equals(h.absolutePos(dest)),
                "Wrench did not assign the selected route");
        var cargo = CompanionWhistleTests.named(new ItemStack(Items.COPPER_INGOT, 7), "Workshop delivery");
        var at = Vec3.atBottomCenterOf(source.above());
        var drop = new ItemEntity(h.getLevel(), at.x, at.y, at.z, cargo.copy(), 0, 0, 0);
        drop.setNoPickUpDelay();
        h.getLevel().addFreshEntity(drop);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(!drop.isAlive()
                        && ItemStack.matches(cargo, dog.getMouthItem()), "Dog did not carry the named stack"))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(chest.getItem(0), cargo),
                        "Named cargo did not reach the selected chest"))
                .thenExecuteAfter(10, () -> {
                    h.assertTrue(dog.logistics().cargo().isEmpty() && dog.getMouthItem().isEmpty()
                                    && chest.countItem(Items.COPPER_INGOT) == cargo.getCount()
                                    && owner.getInventory().countItem(Items.COPPER_INGOT) == 0
                                    && h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(source).inflate(8),
                                            item -> item.getItem().is(Items.COPPER_INGOT)).isEmpty(),
                            "Delivery duplicated the original stack");
                    owner.setShiftKeyDown(true);
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(dog.logistics().paused(), "Owner could not pause the route with a wrench");
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(dog.logistics().active(), "Wrench did not resume the route");
                    dog.sitDown();
                    h.assertTrue(dog.logistics().paused() && dog.isOrderedToSit(), "Route overrode an explicit sit order");
                }).thenSucceed();
    }

    private static void click(ServerPlayer owner, BlockPos pos, Direction face) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
        owner.gameMode.useItemOn(owner, owner.serverLevel(), owner.getMainHandItem(), HAND, hit);
    }
}
