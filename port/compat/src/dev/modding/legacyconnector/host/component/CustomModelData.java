package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;

public record CustomModelData(int value) {
    public static final CustomModelData DEFAULT = new CustomModelData(0);
    public static final Codec<CustomModelData> CODEC = Codec.INT.xmap(CustomModelData::new, CustomModelData::value);
}
