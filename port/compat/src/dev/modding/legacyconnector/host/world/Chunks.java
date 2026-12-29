package dev.modding.legacyconnector.host.world;

import com.mojang.datafixers.util.Either;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Questions about chunks that 1.21.1 answers in one call. */
public final class Chunks {
    private Chunks() {
    }

    /** Null: the holder's level does not allow the status, or the chunk is not there yet. */
    public static ChunkAccess ifPresent(ChunkHolder holder, ChunkStatus status) {
        return now(holder.getFutureIfPresent(status));
    }

    public static ChunkAccess ifPresentUnchecked(ChunkHolder holder, ChunkStatus status) {
        return now(holder.getFutureIfPresentUnchecked(status));
    }

    private static ChunkAccess now(CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>> future) {
        Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure> result = future.getNow(null);
        return result == null ? null : result.left().orElse(null);
    }

    public static BoundingBox inflated(BoundingBox box, int x, int y, int z) {
        return new BoundingBox(box.minX() - x, box.minY() - y, box.minZ() - z, box.maxX() + x, box.maxY() + y, box.maxZ() + z);
    }

    public static int distance(ChunkPos pos, int x, int z) {
        return Math.max(Math.abs(pos.x - x), Math.abs(pos.z - z));
    }

    /** The chunk of a generation region once it has reached the status; null: outside the region, or not that far. */
    public static ChunkAccess inRegion(net.minecraft.server.level.WorldGenRegion region, int x, int z, ChunkStatus status) {
        int size = net.minecraft.util.Mth.floor(Math.sqrt(region.cache.size()));
        int dx = x - region.getCenter().x + size / 2, dz = z - region.getCenter().z + size / 2;
        if (dx < 0 || dz < 0 || dx >= size || dz >= size) return null;
        ChunkAccess chunk = region.cache.get(dx + dz * size);
        return chunk != null && chunk.getStatus().isOrAfter(status) ? chunk : null;
    }

    /** The region around another chunk of the region, as far as its chunks reach. */
    public static net.minecraft.server.level.WorldGenRegion regionAround(net.minecraft.server.level.WorldGenRegion region, ChunkAccess chunk) {
        int size = net.minecraft.util.Mth.floor(Math.sqrt(region.cache.size()));
        ChunkPos center = region.getCenter(), at = chunk.getPos();
        int radius = size / 2 - distance(center, at.x, at.z);
        var held = new java.util.ArrayList<ChunkAccess>();
        for (int z = at.z - radius; z <= at.z + radius; z++) {
            for (int x = at.x - radius; x <= at.x + radius; x++) held.add(region.cache.get(x - center.x + size / 2 + (z - center.z + size / 2) * size));
        }
        return new net.minecraft.server.level.WorldGenRegion(region.getLevel(), held, ChunkStatus.FEATURES, region.writeRadiusCutoff);
    }

    /** Done when the light engine has caught up; 1.20.1 has no future for one chunk. */
    public static CompletableFuture<?> lightDone(net.minecraft.server.level.ThreadedLevelLightEngine light) {
        light.tryScheduleUpdate();
        return new CompletableFuture<Object>() {
            @Override
            public boolean isDone() {
                return !light.hasLightWork();
            }
        };
    }
}
