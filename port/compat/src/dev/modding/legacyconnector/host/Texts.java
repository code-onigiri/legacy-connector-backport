package dev.modding.legacyconnector.host;

import legacyconnector.v1_7_10.net.minecraft.util.StatCollector;

public final class Texts {
    private Texts() {
    }

    /** The translation a 1.7.10 mod gives the key, or the fallback. */
    public static String legacyName(String key, String fallback) {
        String s = StatCollector.translateToLocal(key);
        return s == null || s.equals(key) ? fallback : s;
    }

    /** 1.21.1's type of a component's contents. 1.20.1 writes the known ones only, so it says nothing to the game. */
    public record Type<T>(com.mojang.serialization.MapCodec<T> codec, String id) {
    }
}
