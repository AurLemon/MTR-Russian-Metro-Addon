package ru.weryskok.mtrrumetro.block;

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
        return IBlock.getVoxelShapeByDirection(10.9, 0, -2, 16, 24.1, 19.5,
                IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape body = getShape(state, level, pos, context);
        Direction facing = IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING);
        return IBlock.getStatePropertySafe(state, NORMAL_OPEN) == GateState.OPEN
                ? body : Shapes.or(body, IBlock.getVoxelShapeByDirection(0, 0, 3.5, 16, 24, 8, facing));
    }
}
