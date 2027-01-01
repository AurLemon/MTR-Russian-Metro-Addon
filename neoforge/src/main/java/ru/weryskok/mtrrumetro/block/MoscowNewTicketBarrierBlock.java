package ru.weryskok.mtrrumetro.block;

import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.mtr.block.IBlock;
import org.mtr.data.TicketSystem.EnumTicketBarrierOpen;

public final class MoscowNewTicketBarrierBlock extends MoscowTicketBarrierBlock {

    // The side cover shares the reader mast. Keep the taller anti-jump collision separate.
    static final Function<Direction, VoxelShape> BODY_OUTLINE = Util.memoize(facing -> Shapes.or(
            IBlock.getVoxelShapeByDirection(12.4, 0, -3.6, 16, 18, 21.2, facing),
            IBlock.getVoxelShapeByDirection(13.55, 18, 1.45, 14.9, 22.9, 2, facing),
            IBlock.getVoxelShapeByDirection(13.55, 22.3, 1.9, 14.9, 25.3, 3, facing)));
    private static final Function<Direction, VoxelShape> CLOSED_OUTLINE = Util.memoize(facing -> Shapes.or(
            BODY_OUTLINE.apply(facing),
            IBlock.getVoxelShapeByDirection(0, 3.6, 8.55, 5.1, 22.3, 9.2, facing),
            IBlock.getVoxelShapeByDirection(6.25, 3.6, 8.55, 11.75, 22.3, 9.2, facing)));
    // The two 22.5-degree folded glass panels leave the middle of the passage clear.
    private static final Function<Direction, VoxelShape> OPEN_OUTLINE = Util.memoize(facing -> Shapes.or(
            BODY_OUTLINE.apply(facing),
            IBlock.getVoxelShapeByDirection(0.9, 3.6, 1.85, 1.95, 22.3, 3.6, facing),
            IBlock.getVoxelShapeByDirection(0.25, 3.6, 3.6, 1.25, 22.3, 5.25, facing),
            IBlock.getVoxelShapeByDirection(0, 3.6, 5.25, 0.6, 22.3, 6.95, facing),
            IBlock.getVoxelShapeByDirection(10.65, 3.6, 1.55, 11.55, 22.3, 3.25, facing),
            IBlock.getVoxelShapeByDirection(11.3, 3.6, 3.25, 12.25, 22.3, 4.95, facing),
            IBlock.getVoxelShapeByDirection(12, 3.6, 4.95, 12.95, 22.3, 6.65, facing)));

    public MoscowNewTicketBarrierBlock(Properties properties, boolean entrance) {
        super(properties, entrance);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(OPEN, EnumTicketBarrierOpen.CLOSED));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return (isOpen(state.getValue(OPEN)) ? OPEN_OUTLINE : CLOSED_OUTLINE).apply(facing);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING);
        VoxelShape body = IBlock.getVoxelShapeByDirection(12.4, 0, -3.6, 16, 24, 21.2, facing);
        EnumTicketBarrierOpen open = IBlock.getStatePropertySafe(state, OPEN);
        return isOpen(open) ? body : Shapes.or(body, IBlock.getVoxelShapeByDirection(0, 0, 7, 16, 24, 9, facing));
    }

    private static boolean isOpen(EnumTicketBarrierOpen open) {
        return open == EnumTicketBarrierOpen.OPEN || open == EnumTicketBarrierOpen.OPEN_CONCESSIONARY;
    }
}
