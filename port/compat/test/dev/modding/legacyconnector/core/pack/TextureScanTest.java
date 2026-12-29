package dev.modding.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class TextureScanTest {
    /** On Java 17 a thread that waits for a scan's parallel stream scans other jars meanwhile; here the scan itself stores them. */
    @Test
    void otherJarsMayBeStoredDuringAScan() {
        Map<Path, Integer> found = new ConcurrentHashMap<>();
        ModernizedTextures.scanAll(found, List.of(0), i -> jar(i), (i, jar) -> {
            for (int other = 1; other < 1000; other++) found.put(jar(other), other); // some fall into the same bin
            return i;
        });
        assertEquals(1000, found.size());
    }

    private static Path jar(int i) {
        return Path.of("cache", "mod" + i + ".jar");
    }
}
