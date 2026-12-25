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
}
