package ru.weryskok.mtrrumetro.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.mtr.block.IBlock;
import org.mtr.item.ItemPSDAPGBase;
import ru.weryskok.mtrrumetro.registry.RMRBlocks;

public class SPBHorizontalElevatorDoorItem extends Item implements IBlock {
    private final boolean odd;

    public SPBHorizontalElevatorDoorItem(boolean odd, Properties properties) {
        super(properties);
        this.odd = odd;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        final int horizontalBlocks = odd ? 1 : 2;
        final Block doorBlock = (odd ? RMRBlocks.SPB_HORIZONTAL_ELEVATOR_DOOR_ODD : RMRBlocks.SPB_HORIZONTAL_ELEVATOR_DOOR).get();
        final Level level = context.getLevel();
        final Direction playerFacing = context.getHorizontalDirection();
        final BlockPos pos = context.getClickedPos().relative(context.getClickedFace());

        // Validate the entire footprint before placing either column.
        for (int x = 0; x < horizontalBlocks; x++) {
            for (int y = 0; y < 2; y++) {
                BlockPos target = pos.relative(playerFacing.getClockWise(), x).above(y);
                if (level.isOutsideBuildHeight(target) || !level.getWorldBorder().isWithinBounds(target)
                        || !level.hasChunkAt(target)) return InteractionResult.FAIL;
                if (context.getPlayer() != null && (!level.mayInteract(context.getPlayer(), target)
                        || !context.getPlayer().mayUseItemAt(target, context.getClickedFace(), context.getItemInHand()))) {
                    return InteractionResult.FAIL;
                }
            }
        }
        if (ItemPSDAPGBase.blocksNotReplaceable(context, horizontalBlocks, 2, doorBlock)) {
            return InteractionResult.FAIL;
        }

        for (int x = 0; x < horizontalBlocks; x++) {
            final BlockPos newPos = pos.relative(playerFacing.getClockWise(), x);

            for (int y = 0; y < 2; y++) {
                BlockState state = doorBlock.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, playerFacing)
                        .setValue(HALF, y == 1 ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
                if (!odd) {
                    state = state.setValue(SIDE, x == 0 ? EnumSide.LEFT : EnumSide.RIGHT);
                }
                level.setBlockAndUpdate(newPos.above(y), state);
            }
        }

        if (context.getPlayer() == null || !context.getPlayer().isCreative()) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
