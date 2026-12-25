package dev.modding.legacyconnector.host.event;

import dev.modding.legacyconnector.host.world.TicketController;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

public final class RegisterTicketControllersEvent extends Event implements IModBusEvent {
    public void register(TicketController controller) {
        if (controller.callback() != null) ForgeChunkManager.setForcedChunkLoadingCallback(controller.id().getNamespace(), controller.callback());
    }
}
