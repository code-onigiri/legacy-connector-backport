package dev.modding.legacyconnector.compat.jdk;

import it.unimi.dsi.fastutil.objects.AbstractObject2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongMap;

/** fastutil API newer than the 8.5.12 Minecraft 1.20.1 ships, as GT New Horizons uses it. */
public final class FastutilCompat {
    private FastutilCompat() {}

    public static <K> Object2LongMap.Entry<K> entry(K key, long value) {
        return new AbstractObject2LongMap.BasicEntry<>(key, value);
    }
}
