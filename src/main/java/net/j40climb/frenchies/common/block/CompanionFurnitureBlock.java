package net.j40climb.frenchies.common.block;

import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CompanionFurnitureBlock extends Block {
    public static final VoxelShape BED = Block.box(0, 0, 0, 16, 3, 16);
    public static final VoxelShape BOWL = Block.box(4, 0, 4, 12, 3, 12);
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
        if (state.is(FrenchieRegistry.TETHER_POST.get()) && CompanionSettings.tetherPost()) {
            return level.isClientSide() ? InteractionResult.SUCCESS : LeadItem.bindPlayerMobs(player, level, pos);
        }
        return InteractionResult.PASS;
    }

    @Override
    //? if >=26.1 {
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
    //?} else {
    /*protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
    *///?}
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.is(FrenchieRegistry.TETHER_POST.get()) && stack.is(Items.LEAD) && !CompanionSettings.tetherPost()) {
            //? if >=26.1 {
            return InteractionResult.SUCCESS;
            //?} else {
            /*return net.minecraft.world.ItemInteractionResult.SUCCESS;
            *///?}
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
