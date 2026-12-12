package net.j40climb.frenchies.common.block;

import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CompanionFurnitureBlock extends Block {
    public static final VoxelShape BED = Block.box(0, 0, 0, 16, 3, 16);
    public static final VoxelShape BOWL = Block.box(4, 0, 4, 12, 3, 12);
    public static final VoxelShape FEEDING_STATION = Shapes.or(
            Block.box(0, 0, 4, 7, 3, 12), Block.box(9, 0, 4, 16, 3, 12),
            Block.box(7, 0, 6, 9, 1, 10));
    public static final VoxelShape BASKET = Block.box(2, 0, 2, 14, 8, 14);
    public static final VoxelShape POST = Block.box(5, 0, 5, 11, 16, 11);
    private final VoxelShape shape;

    public CompanionFurnitureBlock(Properties properties, VoxelShape shape) {
        super(properties);
        this.shape = shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.is(FrenchieRegistry.TETHER_POST.get())) {
            return level.isClientSide() ? InteractionResult.SUCCESS : LeadItem.bindPlayerMobs(player, level, pos);
        }
        return InteractionResult.PASS;
    }
}
