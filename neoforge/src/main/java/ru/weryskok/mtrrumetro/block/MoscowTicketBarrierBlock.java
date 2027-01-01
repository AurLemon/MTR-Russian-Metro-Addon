package ru.weryskok.mtrrumetro.block;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.mtr.block.BlockTicketBarrier;
import org.mtr.block.IBlock;
import org.mtr.data.TicketSystem;
import org.mtr.data.TicketSystem.EnumTicketBarrierOpen;
import org.mtr.registry.SoundEvents;

abstract class MoscowTicketBarrierBlock extends BlockTicketBarrier {
    private static final int RESET_TICKS = 40;
    private final boolean entrance;
    // Only the server thread accesses this table. Do not retain the player or world in a value.
    private final Map<ServerLevel, Map<BlockPos, Passage>> passages = new WeakHashMap<>();

    private record Passage(UUID player, long deadline) {}

    protected MoscowTicketBarrierBlock(Properties properties, boolean entrance) {
        super(properties, entrance);
        this.entrance = entrance;
    }

    protected SoundEvent failureSound() {
        return null;
    }

    protected BlockState withGateState(BlockState state, EnumTicketBarrierOpen open, boolean ticketResult) {
        return state.setValue(OPEN, open);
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
                server.setBlockAndUpdate(pos, withGateState(state, EnumTicketBarrierOpen.CLOSED, false));
            }
            return;
        }
        if (z >= 0 || open != EnumTicketBarrierOpen.CLOSED || active.containsKey(pos)) {
            return;
        }

        // MTR beta.2 schedules an absolute tick at 40. Use a relative timeout even if no reply arrives.
        BlockPos gate = pos.immutable();
        Passage passage = new Passage(player.getUUID(), server.getGameTime() + RESET_TICKS);
        active.put(gate, passage);
        BlockState pending = withGateState(state, EnumTicketBarrierOpen.PENDING, false);
        if (!server.setBlockAndUpdate(gate, pending)) {
            active.remove(gate, passage);
            return;
        }
        server.scheduleTick(gate, this, RESET_TICKS);
        TicketSystem.passThrough(server, gate, player, entrance, !entrance,
                SoundEvents.TICKET_BARRIER.get(), SoundEvents.TICKET_BARRIER_CONCESSIONARY.get(),
                SoundEvents.TICKET_BARRIER.get(), SoundEvents.TICKET_BARRIER_CONCESSIONARY.get(),
                failureSound(), false, result -> server.getServer().execute(() -> {
                    if (active.get(gate) != passage || server.getGameTime() >= passage.deadline()
                            || player.isRemoved() || player.level() != server
                            || !server.hasChunkAt(gate) || server.getBlockState(gate) != pending) {
                        return;
                    }
                    server.setBlockAndUpdate(gate, withGateState(state, result, true));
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
        level.setBlockAndUpdate(pos, withGateState(state, EnumTicketBarrierOpen.CLOSED, false));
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
}
