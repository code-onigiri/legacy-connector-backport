package dev.modding.legacyconnector.host;

import net.minecraft.world.entity.Entity;

public final class Entities {
    private Entities() {
    }

    /** Never shortens a fire that burns longer, like {@code Entity.igniteForTicks} of 1.21.1. */
    public static void ignite(Entity entity, int ticks) {
        if (entity.getRemainingFireTicks() < ticks) entity.setRemainingFireTicks(ticks);
    }
}
