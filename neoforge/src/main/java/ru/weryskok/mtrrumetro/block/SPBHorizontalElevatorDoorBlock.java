package ru.weryskok.mtrrumetro.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.mtr.block.BlockPSDAPGDoorBase;
import org.mtr.block.IBlock;
import ru.weryskok.mtrrumetro.registry.RMRBlockEntities;
import ru.weryskok.mtrrumetro.registry.RMRItems;

public class SPBHorizontalElevatorDoorBlock extends BlockPSDAPGDoorBase {
    private final boolean odd;

    public SPBHorizontalElevatorDoorBlock(BlockBehaviour.Properties properties, boolean odd) {
        // The MTR collision shape depends on the live door entity. EmptyBlockGetter
        // would otherwise cache an empty shape for context-free queries.
        super(properties.dynamicShape());
        this.odd = odd;
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(HALF, IBlock.DoubleBlockHalf.LOWER)
                .setValue(SIDE, IBlock.EnumSide.LEFT)
                .setValue(END, false)
                .setValue(UNLOCKED, false));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        // The MTR base also checks for a second column. A single-column door only has a vertical partner.
        if (!odd) {
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        }
        boolean upper = IBlock.getStatePropertySafe(state, HALF) == IBlock.DoubleBlockHalf.UPPER;
        return direction == (upper ? Direction.DOWN : Direction.UP) && !neighborState.is(this)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : state;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Single-column odd doors have no horizontal partner; guard against BlockPSDAPGDoorBase destroying a neighbor when SIDE == RIGHT.
        if (odd && IBlock.getStatePropertySafe(state, SIDE) == IBlock.EnumSide.RIGHT) {
            super.playerWillDestroy(level, pos, state.setValue(SIDE, IBlock.EnumSide.LEFT), player);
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
        BlockState rotated = state.rotate(mirror.getRotation(IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING)));
        if (odd || mirror == Mirror.NONE) {
            return rotated;
        }
        IBlock.EnumSide side = IBlock.getStatePropertySafe(rotated, SIDE);
        return rotated.setValue(SIDE, side == IBlock.EnumSide.LEFT ? IBlock.EnumSide.RIGHT : IBlock.EnumSide.LEFT);
    }

    @Override
    public Item asItem() {
        return (odd ? RMRItems.SPB_HORIZONTAL_ELEVATOR_DOOR_ODD : RMRItems.SPB_HORIZONTAL_ELEVATOR_DOOR).get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlockEntity(pos, state, odd);
    }

    public static final class BlockEntity extends BlockPSDAPGDoorBase.BlockEntityBase {
        public BlockEntity(BlockPos pos, BlockState state, boolean odd) {
            super((odd ? RMRBlockEntities.SPB_HORIZONTAL_ELEVATOR_DOOR_ODD : RMRBlockEntities.SPB_HORIZONTAL_ELEVATOR_DOOR).get(), pos, state);
        }
    }
}
