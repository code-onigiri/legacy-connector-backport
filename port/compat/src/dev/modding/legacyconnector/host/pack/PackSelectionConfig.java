package dev.modding.legacyconnector.host.pack;

import net.minecraft.server.packs.repository.Pack;

public record PackSelectionConfig(boolean required, Pack.Position defaultPosition, boolean fixedPosition) {
    public static PackSelectionConfig of(Pack pack) {
        return new PackSelectionConfig(pack.isRequired(), pack.getDefaultPosition(), pack.isFixedPosition());
    }
}
