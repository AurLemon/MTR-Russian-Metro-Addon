package ru.weryskok.mtrrumetro.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.mtr.block.BlockPSDAPGDoorBase;
import org.mtr.block.IBlock;
import org.mtr.generated.lang.TranslationProvider;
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
        boolean vertical = direction == (state.getValue(HALF) == DoubleBlockHalf.UPPER ? Direction.DOWN : Direction.UP);
        boolean horizontal = !odd && direction == IBlock.getSideDirection(state);
        if ((vertical || horizontal) && (!neighborState.is(this)
                || neighborState.getValue(BlockStateProperties.HORIZONTAL_FACING) != state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                || (neighborState.getValue(HALF) == state.getValue(HALF)) != horizontal
                || (!odd && (neighborState.getValue(SIDE) == state.getValue(SIDE)) != vertical))) {
            return Blocks.AIR.defaultBlockState();
        }
        return odd ? state : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    // MTR searches both sides of the clicked block, which can include a different door.
    private List<BlockPos> doorParts(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos base = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        if (!odd && state.getValue(SIDE) == EnumSide.RIGHT) {
            base = base.relative(facing.getCounterClockWise());
        }
        List<BlockPos> parts = new ArrayList<>(odd ? 2 : 4);
        for (int x = 0; x < (odd ? 1 : 2); x++) {
            for (int y = 0; y < 2; y++) {
                BlockPos target = base.relative(facing.getClockWise(), x).above(y);
                if (!level.hasChunkAt(target)) return List.of();
                BlockState part = level.getBlockState(target);
                if (!part.is(this) || part.getValue(BlockStateProperties.HORIZONTAL_FACING) != facing
                        || part.getValue(HALF) != (y == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER)
                        || (!odd && part.getValue(SIDE) != (x == 0 ? EnumSide.LEFT : EnumSide.RIGHT))) {
                    return List.of();
                }
                parts.add(target);
            }
        }
        return parts;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild() || player.isSpectator()) return InteractionResult.PASS;
        return IBlock.checkHoldingBrush(level, player, () -> {
            List<BlockPos> parts = doorParts(level, pos, state);
            if (parts.isEmpty() || parts.stream().anyMatch(part -> !level.mayInteract(player, part))) return;
            boolean unlock = !state.getValue(UNLOCKED);
            for (BlockPos part : parts) {
                level.setBlockAndUpdate(part, level.getBlockState(part).setValue(UNLOCKED, unlock));
            }
            player.displayClientMessage((unlock ? TranslationProvider.GUI_MTR_PSD_APG_DOOR_UNLOCKED
                    : TranslationProvider.GUI_MTR_PSD_APG_DOOR_LOCKED).getText(), true);
        });
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Both MTR parent classes clear inferred positions, including below the right upper half.
        if (player.isCreative() && !level.isClientSide && doorParts(level, pos, state).isEmpty()) {
            return state;
        }
        if (odd && state.getValue(SIDE) == EnumSide.RIGHT) {
            super.playerWillDestroy(level, pos, state.setValue(SIDE, EnumSide.LEFT), player);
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
        private final boolean odd;
        // MTR combines the two adjacent columns for both power and opening. An odd door has
        // two rendered leaves but only one physical column, so its lower entity owns both.
        private double singleColumnOpening;
        private int holdFrames;

        public BlockEntity(BlockPos pos, BlockState state, boolean odd) {
            super((odd ? RMRBlockEntities.SPB_HORIZONTAL_ELEVATOR_DOOR_ODD : RMRBlockEntities.SPB_HORIZONTAL_ELEVATOR_DOOR).get(), pos, state);
            this.odd = odd;
        }

        private BlockEntity lowerColumn() {
            BlockState state = getBlockState();
            if (state.getValue(HALF) == DoubleBlockHalf.LOWER) return this;
            if (level == null || !(level.getBlockEntity(worldPosition.below()) instanceof BlockEntity lower)) return null;
            BlockState base = lower.getBlockState();
            return lower.odd && base.getValue(HALF) == DoubleBlockHalf.LOWER
                    && base.getValue(BlockStateProperties.HORIZONTAL_FACING) == state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                    ? lower : null;
        }

        @Override
        public void setDoorValue(double value) {
            if (!odd) {
                super.setDoorValue(value);
                return;
            }
            BlockEntity lower = lowerColumn();
            if (lower != null && lower.getBlockState().getValue(UNLOCKED)) {
                lower.singleColumnOpening = Math.clamp(value, 0, 1);
                lower.holdFrames = 2;
            }
        }

        @Override
        public double getDoorValue() {
            if (!odd) return super.getDoorValue();
            BlockEntity lower = lowerColumn();
            return lower == null ? 0 : lower.singleColumnOpening;
        }

        @Override
        public void tick(float tickDelta) {
            if (!odd) {
                super.tick(tickDelta);
                return;
            }
            if (level == null || getBlockState().getValue(HALF) == DoubleBlockHalf.UPPER) return;

            // Match MTR beta.2's travel rate and grace period after the last train or power update.
            double step = tickDelta * 20F / 3200D * 2;
            if (getBlockState().getValue(UNLOCKED) && (level.hasSignal(worldPosition.below(2), Direction.UP)
                    || level.hasSignal(worldPosition.below(3), Direction.UP))) {
                singleColumnOpening = Math.min(1, singleColumnOpening + step);
                holdFrames = 2;
            } else if (holdFrames > 0) {
                holdFrames--;
            } else {
                singleColumnOpening = Math.max(0, singleColumnOpening - step);
            }
        }
    }
}
