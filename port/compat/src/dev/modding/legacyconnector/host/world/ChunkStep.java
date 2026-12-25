package dev.modding.legacyconnector.host.world;

import net.minecraft.server.level.WorldGenRegion;

/** What a generation step may do; in 1.20.1 the region itself knows how far it may write. */
public record ChunkStep(int blockStateWriteRadius) {
    public static ChunkStep of(WorldGenRegion region) {
        return new ChunkStep(region.writeRadiusCutoff);
    }
}
