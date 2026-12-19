package net.j40climb.frenchies.compat.create;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ExerciseWheelBlock extends HorizontalKineticBlock implements IBE<ExerciseWheelEntity> {
    private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 3, 16);
    public ExerciseWheelBlock(Properties properties) { super(properties); }

    @Override public Class<ExerciseWheelEntity> getBlockEntityClass() { return ExerciseWheelEntity.class; }
    @Override public BlockEntityType<ExerciseWheelEntity> getBlockEntityType() { return ExerciseWheel.TYPE.get(); }
    @Override public Direction.Axis getRotationAxis(BlockState state) { return state.getValue(HORIZONTAL_FACING).getAxis(); }
    @Override public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!context.getLevel().getBlockState(context.getClickedPos().above()).canBeReplaced()) return null;
        return super.getStateForPlacement(context);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Block.box(0, 0, 0, 16, 24, 16);
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return BASE;
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand, BlockHitResult hit) {
        boolean whistle = stack.is(FrenchieRegistry.FRENCHIE_WHISTLE.get());
        if (!whistle && !stack.is(Items.LEAD)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (player instanceof ServerPlayer owner) {
            var wheel = getBlockEntity(level, pos);
            if (wheel != null) wheel.interact(owner, whistle);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                        Player player, BlockHitResult hit) {
        var wheel = getBlockEntity(level, pos);
        if (wheel == null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer owner) wheel.interact(owner, false);
        return InteractionResult.SUCCESS;
    }
}
