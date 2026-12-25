package dev.modding.legacyconnector.host.event;

import net.minecraftforge.event.entity.living.LivingPackSizeEvent;
import net.minecraftforge.eventbus.api.Event;

/** How many mobs of a kind spawn together: Forge 1.20.1 only takes the event's number when its result allows it. */
public final class PackSizes {
    private PackSizes() {
    }

    public static int get(LivingPackSizeEvent event) {
        return event.getResult() == Event.Result.ALLOW ? event.getMaxPackSize() : ((net.minecraft.world.entity.Mob) event.getEntity()).getMaxSpawnClusterSize();
    }

    public static void set(LivingPackSizeEvent event, int size) {
        event.setMaxPackSize(size);
        event.setResult(Event.Result.ALLOW);
    }
}
