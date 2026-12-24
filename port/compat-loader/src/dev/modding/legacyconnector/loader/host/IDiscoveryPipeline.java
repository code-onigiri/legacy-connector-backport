package dev.modding.legacyconnector.loader.host;

import cpw.mods.jarhandling.SecureJar;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraftforge.forgespi.locating.IModFile;

/** Where a locator of 1.21.1 puts what it found. */
public interface IDiscoveryPipeline {
    Optional<IModFile> addPath(Path path, ModFileDiscoveryAttributes attributes, IncompatibleFileReporting reporting);

    Optional<IModFile> addJarContent(SecureJar jar, ModFileDiscoveryAttributes attributes, IncompatibleFileReporting reporting);

    void addIssue(ModLoadingIssue issue);
}
