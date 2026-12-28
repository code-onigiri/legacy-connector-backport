package dev.modding.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * CodeChickenLib bundled in CodeChickenCore: bridging {@code codechicken/lib/} then links ForgeMultipart's trait compiler
 * to a synthesized {@code ASMHelper.createClassNode} returning null, and it reports its own trait classes as not found.
 */
class BundledCodeChickenLibTest {
    private static final String[] BUNDLED = {"codechicken/lib/asm/ASMHelper.class", "codechicken/lib/vec/Transformation.class",
            "codechicken/lib/render/CCRenderState.class", "codechicken/lib/data/MCDataInput.class"};

    @Test
    void bundledLibraryIsNotReplacedByTheStandIn(@TempDir Path dir) throws IOException {
        Path mods = Files.createDirectories(dir.resolve("mods"));
        jar(Files.createDirectories(mods.resolve("1.7.10")).resolve("CodeChickenCore-1.4.24.jar"), BUNDLED);
        assertFalse(bridgesCodeChickenLib(mods));
    }

    @Test
    void partialShadedCopyKeepsTheStandIn(@TempDir Path dir) throws IOException {
        Path mods = Files.createDirectories(dir.resolve("mods"));
        jar(mods.resolve("shaded-1.7.10.jar"), "codechicken/lib/asm/ASMHelper.class", "codechicken/lib/vec/Transformation.class");
        assertTrue(bridgesCodeChickenLib(mods));
    }

    private static boolean bridgesCodeChickenLib(Path mods) {
        return LibraryBridges.active(mods).stream().anyMatch(b -> "codechicken/lib/".equals(b.apiRoot()));
    }

    private static void jar(Path path, String... entries) throws IOException {
        try (OutputStream out = Files.newOutputStream(path); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (String entry : entries) {
                zip.putNextEntry(new ZipEntry(entry));
                zip.closeEntry();
            }
        }
    }
}
