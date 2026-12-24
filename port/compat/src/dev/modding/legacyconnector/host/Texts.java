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
}
