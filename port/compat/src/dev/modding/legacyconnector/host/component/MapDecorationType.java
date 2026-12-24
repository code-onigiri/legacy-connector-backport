package dev.modding.legacyconnector.host.component;

import net.minecraft.resources.ResourceLocation;

public record MapDecorationType(ResourceLocation assetId, boolean showOnItemFrame, int mapColor, boolean explorationMapElement, boolean trackCount) {
    public static final int NO_MAP_COLOR = -1;

    public boolean hasMapColor() {
        return mapColor != NO_MAP_COLOR;
    }
}
