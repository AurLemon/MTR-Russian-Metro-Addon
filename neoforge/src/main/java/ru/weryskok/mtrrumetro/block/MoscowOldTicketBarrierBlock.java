package ru.weryskok.mtrrumetro.block;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.mtr.block.BlockTicketBarrier;
import org.mtr.block.IBlock;
import org.mtr.data.TicketSystem;
import org.mtr.data.TicketSystem.EnumTicketBarrierOpen;
import org.mtr.registry.SoundEvents;
import ru.weryskok.mtrrumetro.registry.RMRSoundEvents;

public final class MoscowOldTicketBarrierBlock extends BlockTicketBarrier {
    public enum GateState implements StringRepresentable {
        NEUTRAL, CLOSED, OPEN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<GateState> NORMAL_OPEN = EnumProperty.create("normal_open", GateState.class);
    private static final int RESET_TICKS = 40;
    private final boolean entrance;
    // Only the server thread accesses this table. Do not retain the player or world in a value.
    private final Map<ServerLevel, Map<BlockPos, Passage>> passages = new WeakHashMap<>();

    private record Passage(UUID player, long deadline) {}

    public MoscowOldTicketBarrierBlock(Properties properties, boolean entrance) {
        super(properties, entrance);
        this.entrance = entrance;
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
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof Player player)) {
            return;
        }
        Direction facing = IBlock.getStatePropertySafe(state, BlockStateProperties.HORIZONTAL_FACING);
        double z = player.position().subtract(pos.getX() + 0.5, 0, pos.getZ() + 0.5)
                .yRot((float) Math.toRadians(facing.toYRot())).z;
        EnumTicketBarrierOpen open = IBlock.getStatePropertySafe(state, OPEN);
        Map<BlockPos, Passage> active = passages.computeIfAbsent(server, ignored -> new HashMap<>());
        if (z > 0 && (open == EnumTicketBarrierOpen.OPEN || open == EnumTicketBarrierOpen.OPEN_CONCESSIONARY)) {
            Passage passage = active.get(pos);
            if (passage == null || passage.player().equals(player.getUUID())) {
                active.remove(pos);
                server.setBlockAndUpdate(pos, state.setValue(OPEN, EnumTicketBarrierOpen.CLOSED)
                        .setValue(NORMAL_OPEN, GateState.NEUTRAL));
            }
            return;
        }
        if (z >= 0 || open != EnumTicketBarrierOpen.CLOSED || active.containsKey(pos)) {
            return;
        }

        // MTR's ticket result and the physical gate indication are independent on this model.
        // One relative tick resets both, even if the simulator never replies.
        BlockPos gate = pos.immutable();
        Passage passage = new Passage(player.getUUID(), server.getGameTime() + RESET_TICKS);
        active.put(gate, passage);
        BlockState pending = state.setValue(OPEN, EnumTicketBarrierOpen.PENDING)
                .setValue(NORMAL_OPEN, GateState.NEUTRAL);
        if (!server.setBlockAndUpdate(gate, pending)) {
            active.remove(gate, passage);
            return;
        }
        server.scheduleTick(gate, this, RESET_TICKS);
        TicketSystem.passThrough(server, gate, player, entrance, !entrance,
                SoundEvents.TICKET_BARRIER.get(), SoundEvents.TICKET_BARRIER_CONCESSIONARY.get(),
                SoundEvents.TICKET_BARRIER.get(), SoundEvents.TICKET_BARRIER_CONCESSIONARY.get(),
                RMRSoundEvents.MOSCOW_OLD_TICKET_BARRIER_FAIL.get(), false, result -> server.getServer().execute(() -> {
                    if (active.get(gate) != passage || server.getGameTime() >= passage.deadline()
                            || player.isRemoved() || player.level() != server
                            || !server.hasChunkAt(gate) || server.getBlockState(gate) != pending) {
                        return;
                    }
                    GateState indication = switch (result) {
                        case OPEN, OPEN_CONCESSIONARY -> GateState.OPEN;
                        case CLOSED -> GateState.CLOSED;
                        default -> GateState.NEUTRAL;
                    };
                    server.setBlockAndUpdate(gate, state.setValue(OPEN, result).setValue(NORMAL_OPEN, indication));
                }));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Scheduled ticks coalesce by position. A previous passenger's tick may arrive early.
        Map<BlockPos, Passage> active = passages.get(level);
        if (active != null) {
            Passage passage = active.get(pos);
            if (passage != null && passage.deadline() > level.getGameTime()) {
                level.scheduleTick(pos, this, (int) (passage.deadline() - level.getGameTime()));
                return;
            }
            active.remove(pos);
        }
        level.setBlockAndUpdate(pos, state.setValue(OPEN, EnumTicketBarrierOpen.CLOSED)
                .setValue(NORMAL_OPEN, GateState.NEUTRAL));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!replacement.is(this) && level instanceof ServerLevel server) {
            Map<BlockPos, Passage> active = passages.get(server);
            if (active != null) {
                active.remove(pos);
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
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
