package ru.weryskok.mtrrumetro.block;

import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.mtr.block.IBlock;
import org.mtr.data.TicketSystem.EnumTicketBarrierOpen;
import ru.weryskok.mtrrumetro.registry.RMRSoundEvents;

public final class MoscowOldTicketBarrierBlock extends MoscowTicketBarrierBlock {
    public enum GateState implements StringRepresentable {
        NEUTRAL, CLOSED, OPEN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<GateState> NORMAL_OPEN = EnumProperty.create("normal_open", GateState.class);

    private static final Function<Direction, VoxelShape> BODY = Util.memoize(facing ->
            IBlock.getVoxelShapeByDirection(10.9, 0, -2, 16, 24.1, 19.5, facing));
    // The old model exposes its two crossed arms only on a rejected ticket.
    private static final Function<Direction, VoxelShape> REJECTED_OUTLINE = Util.memoize(facing -> Shapes.or(
            BODY.apply(facing),
            IBlock.getVoxelShapeByDirection(0, 6.6, 3.9, 1.75, 8.95, 4.6, facing),
            IBlock.getVoxelShapeByDirection(0, 13.5, 3.9, 1.75, 15.85, 4.6, facing),
            IBlock.getVoxelShapeByDirection(1.5, 8.1, 3.9, 3.75, 14.35, 4.6, facing),
            IBlock.getVoxelShapeByDirection(3, 9.75, 3.6, 4.9, 17.1, 4.9, facing),
            IBlock.getVoxelShapeByDirection(6.1, 9.75, 3.6, 8, 17.1, 4.9, facing),
            IBlock.getVoxelShapeByDirection(7.25, 8.1, 3.9, 9.5, 14.35, 4.6, facing),
            IBlock.getVoxelShapeByDirection(9.25, 6.6, 3.9, 11, 8.95, 4.6, facing),
            IBlock.getVoxelShapeByDirection(9.25, 13.5, 3.9, 11, 15.85, 4.6, facing)));

    public MoscowOldTicketBarrierBlock(Properties properties, boolean entrance) {
        super(properties, entrance);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(OPEN, EnumTicketBarrierOpen.CLOSED)
                .setValue(NORMAL_OPEN, GateState.NEUTRAL));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NORMAL_OPEN);
    }

    @Override
    protected SoundEvent failureSound() {
        return RMRSoundEvents.MOSCOW_OLD_TICKET_BARRIER_FAIL.get();
    }

    @Override
    protected BlockState withGateState(BlockState state, EnumTicketBarrierOpen open, boolean ticketResult) {
        GateState indication = switch (open) {
            case OPEN, OPEN_CONCESSIONARY -> GateState.OPEN;
            case CLOSED -> ticketResult ? GateState.CLOSED : GateState.NEUTRAL;
            default -> GateState.NEUTRAL;
        };
        return state.setValue(OPEN, open).setValue(NORMAL_OPEN, indication);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return (state.getValue(NORMAL_OPEN) == GateState.CLOSED ? REJECTED_OUTLINE : BODY).apply(facing);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        VoxelShape body = BODY.apply(facing);
        return IBlock.getStatePropertySafe(state, NORMAL_OPEN) == GateState.OPEN
                ? body : Shapes.or(body, IBlock.getVoxelShapeByDirection(0, 0, 3.5, 16, 24, 8, facing));
    }
}
