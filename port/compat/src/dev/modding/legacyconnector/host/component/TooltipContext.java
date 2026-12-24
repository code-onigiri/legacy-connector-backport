package dev.modding.legacyconnector.host.component;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.Level;

/** {@code Item.TooltipContext}: 1.20.1 hands the level to a tooltip, which may be null. */
public record TooltipContext(Level level) {
    public static final TooltipContext EMPTY = new TooltipContext(null);

    public static TooltipContext of(Level level) {
        return level == null ? EMPTY : new TooltipContext(level);
    }

    public HolderLookup.Provider registries() {
        return level == null ? null : level.registryAccess();
    }

    public float tickRate() {
        return 20;
    }
}
