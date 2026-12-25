package dev.modding.legacyconnector.loader.host;

import net.minecraftforge.forgespi.locating.IModFile;
import net.minecraftforge.forgespi.locating.IModProvider;

/** 1.20.1 keeps only the provider of a mod file. */
public record ModFileDiscoveryAttributes(IModProvider locator) {
    public static final ModFileDiscoveryAttributes DEFAULT = new ModFileDiscoveryAttributes(null);

    public static ModFileDiscoveryAttributes of(IModFile file) {
        return new ModFileDiscoveryAttributes(file.getProvider());
    }
}
