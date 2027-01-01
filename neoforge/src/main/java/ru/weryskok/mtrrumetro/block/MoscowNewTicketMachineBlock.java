package ru.weryskok.mtrrumetro.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.mtr.block.BlockTicketMachine;
import org.mtr.block.IBlock;

public final class MoscowNewTicketMachineBlock extends BlockTicketMachine {
    public MoscowNewTicketMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(HALF, IBlock.DoubleBlockHalf.LOWER));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos upper = context.getClickedPos().above();
        Level level = context.getLevel();
        if (level.isOutsideBuildHeight(upper) || context.getPlayer() != null && !level.mayInteract(context.getPlayer(), upper)) {
            return null;
        }
        return super.getStateForPlacement(context);
    }

    private boolean matchesOtherHalf(BlockState state, BlockState other) {
        return other.is(this) && state.getValue(HALF) != other.getValue(HALF)
                && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == other.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction partner = state.getValue(HALF) == IBlock.DoubleBlockHalf.UPPER ? Direction.DOWN : Direction.UP;
        if (direction == partner && !matchesOtherHalf(state, neighborState)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // MTR's DoubleVerticalBlock otherwise clears the block below an orphaned upper half.
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == IBlock.DoubleBlockHalf.UPPER
                && !matchesOtherHalf(state, level.getBlockState(pos.below()))) {
            return state;
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING,
                rotation.rotate(IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double height = IBlock.getStatePropertySafe(state, HALF) == IBlock.DoubleBlockHalf.UPPER ? 11.8 : 16;
        return IBlock.getVoxelShapeByDirection(0, 0, 0, 16, height, 12.5,
                IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING));
    }
}
