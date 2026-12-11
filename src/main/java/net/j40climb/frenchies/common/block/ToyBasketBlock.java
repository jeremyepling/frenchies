package net.j40climb.frenchies.common.block;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;

public final class ToyBasketBlock extends Block implements EntityBlock {
    public static final BooleanProperty HAS_BALL = BooleanProperty.create("ball");
    public static final BooleanProperty HAS_BUBBLES = BooleanProperty.create("bubbles");

    private static final VoxelShape BALL_SHAPE = Block.box(3.5, 8, 5.75, 7.75, 8.75, 10.25);
    private static final VoxelShape BUBBLES_SHAPE = Block.box(9.5, 8, 7.4, 14, 11.5, 8.6);
    private static final VoxelShape[] SHAPES = {CompanionFurnitureBlock.BASKET,
            Shapes.or(CompanionFurnitureBlock.BASKET, BALL_SHAPE),
            Shapes.or(CompanionFurnitureBlock.BASKET, BUBBLES_SHAPE),
            Shapes.or(CompanionFurnitureBlock.BASKET, BALL_SHAPE, BUBBLES_SHAPE)};

    public ToyBasketBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HAS_BALL, false).setValue(HAS_BUBBLES, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_BALL, HAS_BUBBLES);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToyBasketBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[(state.getValue(HAS_BALL) ? 1 : 0) + (state.getValue(HAS_BUBBLES) ? 2 : 0)];
    }

    private static int slotAt(BlockHitResult hit) {
        return hit.getLocation().x - hit.getBlockPos().getX() < 0.5 ? ToyBasketBlockEntity.BALL : ToyBasketBlockEntity.BUBBLES;
    }

    @Override
    //? if >=26.1 {
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (held.isEmpty()) return super.useItemOn(held, state, level, pos, player, hand, hit);
        if (!held.is(FrenchieRegistry.SQUEAKY_TOY.get()) && !held.is(FrenchieRegistry.BUBBLE_TOY.get())) return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ToyBasketBlockEntity basket)
            putToy(basket, slotAt(hit), player, held);
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (held.isEmpty()) return super.useItemOn(held, state, level, pos, player, hand, hit);
        if (!held.is(FrenchieRegistry.SQUEAKY_TOY.get()) && !held.is(FrenchieRegistry.BUBBLE_TOY.get()))
            return net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ToyBasketBlockEntity basket)
            putToy(basket, slotAt(hit), player, held);
        return net.minecraft.world.ItemInteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof ToyBasketBlockEntity basket)
            basket.dropToys();
        super.onRemove(state, level, pos, next, moving);
    }
    *///?}

    private static void putToy(ToyBasketBlockEntity basket, int slot, Player player, ItemStack held) {
        if (basket.insert(slot, held, player.getAbilities().instabuild)) return;
        boolean ball = held.is(FrenchieRegistry.SQUEAKY_TOY.get());
        String hint = (slot == ToyBasketBlockEntity.BALL) == ball ? "occupied" : ball ? "west" : "east";
        CompanionMessages.overlay(player, Component.translatable("block.frenchies.toy_basket." + hint));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int slot = slotAt(hit);
        if (!player.getMainHandItem().isEmpty() || !state.getValue(slot == ToyBasketBlockEntity.BALL ? HAS_BALL : HAS_BUBBLES))
            return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ToyBasketBlockEntity basket)
            player.setItemInHand(InteractionHand.MAIN_HAND, basket.take(slot));
        return InteractionResult.SUCCESS;
    }
}
