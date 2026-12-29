package dev.modding.legacyconnector.host.world;

import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.WorldGenRegion;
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

    public static ChunkAccess held(WorldGenRegion region, int x, int z, ChunkStatus status) {
        List<ChunkAccess> cache = region.cache;
        int side = (int) Math.sqrt(cache.size());
        ChunkPos first = cache.get(0).getPos();
        int dx = x - first.x, dz = z - first.z;
        if (dx < 0 || dz < 0 || dx >= side || dz >= side) return null;
        ChunkAccess chunk = cache.get(dx + dz * side);
        return chunk.getStatus().isOrAfter(status) ? chunk : null;
    }

    public static List<ChunkAccess> around(WorldGenRegion region, ChunkAccess centre) {
        int radius = ((int) Math.sqrt(region.cache.size()) - 1) / 2;
        ChunkPos pos = centre.getPos();
        int reach = radius - distance(region.getCenter(), pos.x, pos.z);
        List<ChunkAccess> square = new ArrayList<>((reach * 2 + 1) * (reach * 2 + 1));
        for (int z = pos.z - reach; z <= pos.z + reach; z++) {
            for (int x = pos.x - reach; x <= pos.x + reach; x++) {
                square.add(held(region, x, z, ChunkStatus.EMPTY));
            }
        }
        return square;
    }
}
