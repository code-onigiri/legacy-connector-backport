package dev.modding.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Before Forge reads the mods folder: legacy jars directly in it are moved into the folder of their version, as Forge reports a file it cannot read
 * before {@link LegacyModLocator} is asked.
 */
public final class EarlySort {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    private EarlySort() {
    }

    public static void run() {
        Path modsDir = FMLPaths.MODSDIR.get();
        if (modsDir == null || !Files.isDirectory(modsDir) || !LegacyModLocator.autoSortMods(modsDir)) return;
        List<Path> archives;
        try (Stream<Path> files = Files.list(modsDir)) {
            archives = files.filter(f -> LegacyModLocator.isModArchive(f)).sorted().toList();
        } catch (IOException e) {
            LOG.debug("Legacy Connector: could not list the mods folder before Forge reads it", e);
            return;
        }
        for (Path p : archives) {
            try {
                LegacyJar jar = LegacyJarInspector.inspect(p);
                if (jar != null && jar.version != null) LegacyModLocator.moveIntoVersionFolder(p, modsDir, jar.sourceVersion != null ? jar.sourceVersion : jar.version);
            } catch (IOException | RuntimeException | LinkageError e) {
                LOG.debug("Legacy Connector: could not look at {} before Forge reads it", p.getFileName(), e);
            }
        }
    }
}
