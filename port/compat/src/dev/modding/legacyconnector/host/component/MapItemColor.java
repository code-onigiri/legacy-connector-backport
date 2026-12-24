package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;

public record MapItemColor(int rgb) {
    public static final MapItemColor DEFAULT = new MapItemColor(0x46402E);
    public static final Codec<MapItemColor> CODEC = Codec.INT.xmap(MapItemColor::new, MapItemColor::rgb);
}
