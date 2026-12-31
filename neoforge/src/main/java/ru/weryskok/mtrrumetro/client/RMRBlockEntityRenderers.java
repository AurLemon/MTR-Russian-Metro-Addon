package ru.weryskok.mtrrumetro.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import ru.weryskok.mtrrumetro.Constants;
import ru.weryskok.mtrrumetro.registry.RMRBlockEntities;

@EventBusSubscriber(modid = Constants.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RMRBlockEntityRenderers {
    private RMRBlockEntityRenderers() {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RMRBlockEntities.SPB_HORIZONTAL_ELEVATOR_DOOR.get(), context -> new SPBHorizontalElevatorDoorRenderer(false));
        event.registerBlockEntityRenderer(RMRBlockEntities.SPB_HORIZONTAL_ELEVATOR_DOOR_ODD.get(), context -> new SPBHorizontalElevatorDoorRenderer(true));
    }
}
