package dev.modding.legacyconnector.loader.fabric;

import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/** Fabric mods are left to Sinytra Connector, which reads those of 1.20.1 as they are: nothing is translated for it here. */
public final class FabricLane {
    public final List<String> notLoaded = List.of(), loaded = List.of(), notices = List.of(), olderSources = List.of();

    public static void configure(Properties config) {
    }

    public static String hint(Path jar) {
        return "";
    }

    public void collect(Path modsDir, boolean sort) {
    }

    public void run(Path cacheDir, Object index, List<Path> nativeMods, String build) {
    }
}
