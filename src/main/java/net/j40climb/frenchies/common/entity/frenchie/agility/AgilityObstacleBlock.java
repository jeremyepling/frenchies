package net.j40climb.frenchies.common.entity.frenchie.agility;

//? if <26.3 {
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;
import java.util.Map;

public final class AgilityObstacleBlock extends HorizontalDirectionalBlock {
    //? if <26.3 {
    public static final MapCodec<AgilityObstacleBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(AgilityObstacleBlock::kind),
                    propertiesCodec()).apply(instance, AgilityObstacleBlock::new));
    //?}

    private final Kind kind;

    public AgilityObstacleBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Kind kind() {
        return kind;
    }

    //? if <26.3 {
    @Override
    protected MapCodec<AgilityObstacleBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind.shapes.get(state.getValue(FACING));
    }

    public enum Kind implements StringRepresentable {
        HURDLE(Block.box(0, 0, 7, 16, 5, 9),
                Block.box(0, 0, 5, 2, 5, 11), Block.box(14, 0, 5, 16, 5, 11)),
        HOOP(Block.box(0, 0, 7, 16, 1, 9), Block.box(0, 18, 7, 16, 20, 9),
                Block.box(0, 1, 7, 0.5, 18, 9), Block.box(15.5, 1, 7, 16, 18, 9),
                Block.box(3, 20, 7, 13, 21, 9)),
        WEAVE(Block.box(7.5, 0, 0, 8.5, 12, 0.5), Block.box(7.5, 0, 15.5, 8.5, 12, 16)),
        RAMP(Block.box(0, 0, 12, 16, 2, 16), Block.box(0, 0, 8, 16, 4, 12),
                Block.box(0, 0, 4, 16, 6, 8), Block.box(0, 0, 0, 16, 8, 4)),
        TUNNEL(Block.box(0, 15, 0, 16, 16, 16),
                Block.box(0, 0, 0, 0.5, 15, 16), Block.box(15.5, 0, 0, 16, 15, 16));

        private final Map<Direction, VoxelShape> shapes;

        Kind(VoxelShape shape, VoxelShape... additionalShapes) {
            //? if >=26.1 {
            shapes = Shapes.rotateHorizontal(Shapes.or(shape, additionalShapes));
            //?} else {
            /*shapes = new java.util.EnumMap<>(Direction.class);
            VoxelShape current = Shapes.or(shape, additionalShapes);
            for (Direction face : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                shapes.put(face, current);
                VoxelShape next = Shapes.empty();
                for (var box : current.toAabbs()) {
                    next = Shapes.or(next, Shapes.box(1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX));
                }
                current = next.optimize();
            }
            *///?}
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
