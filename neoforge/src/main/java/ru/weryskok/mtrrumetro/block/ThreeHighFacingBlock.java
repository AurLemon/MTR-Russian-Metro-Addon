package ru.weryskok.mtrrumetro.block;

import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.mtr.block.IBlock;

public class ThreeHighFacingBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<IBlock.EnumThird> THIRD = IBlock.THIRD;

    // The wider foot and protective rail are present only on the bottom model.
    private static final Function<Direction, VoxelShape> LOWER_SHAPE = Util.memoize(facing -> Shapes.or(
            IBlock.getVoxelShapeByDirection(2, 0, 6.7, 14, 16, 9.3, facing),
            IBlock.getVoxelShapeByDirection(0, 0, 3.4, 16, 1, 12.65, facing),
            IBlock.getVoxelShapeByDirection(1.3, 4.3, 5.65, 14.7, 5.2, 10.4, facing)));

    public ThreeHighFacingBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(THIRD, IBlock.EnumThird.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, THIRD);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (context.getPlayer() != null && (!level.mayInteract(context.getPlayer(), pos.above())
                || !level.mayInteract(context.getPlayer(), pos.above(2)))) return null;
        return !level.isOutsideBuildHeight(pos.above(2))
                && IBlock.isReplaceable(context, Direction.UP, 3)
                ? defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(THIRD, IBlock.EnumThird.LOWER)
                : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos.above(), state.setValue(THIRD, IBlock.EnumThird.MIDDLE));
            level.setBlockAndUpdate(pos.above(2), state.setValue(THIRD, IBlock.EnumThird.UPPER));
            level.blockUpdated(pos, net.minecraft.world.level.block.Blocks.AIR);
            state.updateNeighbourShapes(level, pos, 3);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        IBlock.EnumThird third = state.getValue(THIRD);
        IBlock.EnumThird expected = switch (direction) {
            case UP -> switch (third) {
                case LOWER -> IBlock.EnumThird.MIDDLE;
                case MIDDLE -> IBlock.EnumThird.UPPER;
                default -> null;
            };
            case DOWN -> switch (third) {
                case UPPER -> IBlock.EnumThird.MIDDLE;
                case MIDDLE -> IBlock.EnumThird.LOWER;
                default -> null;
            };
            default -> null;
        };
        boolean invalid = expected != null && (!neighborState.is(this) || neighborState.getValue(FACING) != state.getValue(FACING)
                || neighborState.getValue(THIRD) != expected);
        return invalid ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide && player.isCreative()) {
            int offset = switch (state.getValue(THIRD)) {
                case UPPER -> 2;
                case MIDDLE -> 1;
                default -> 0;
            };
            BlockPos base = pos.below(offset);
            BlockState lower = level.getBlockState(base);
            if (offset > 0 && lower.is(this) && lower.getValue(THIRD) == IBlock.EnumThird.LOWER
                    && lower.getValue(FACING) == state.getValue(FACING)) {
                IBlock.playerWillDestroyCreative(level, player, base);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double height = state.getValue(THIRD) == IBlock.EnumThird.UPPER ? 9.5 : 16;
        return IBlock.getVoxelShapeByDirection(2, 0, 6.7, 14, height, 9.3, state.getValue(FACING));
    }
}
