package dev.modding.legacyconnector.host.world;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.world.ForgeChunkManager;

/** NeoForge's owner of forced chunks. Forge knows them by mod id only. */
public record TicketController(ResourceLocation id, ForgeChunkManager.LoadingValidationCallback callback) {
    public boolean forceChunk(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
        return ForgeChunkManager.forceChunk(level, id.getNamespace(), owner, chunkX, chunkZ, add, ticking);
    }

    public boolean forceChunk(ServerLevel level, Entity owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
        return ForgeChunkManager.forceChunk(level, id.getNamespace(), owner, chunkX, chunkZ, add, ticking);
    }

    public boolean forceChunk(ServerLevel level, UUID owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
        return ForgeChunkManager.forceChunk(level, id.getNamespace(), owner, chunkX, chunkZ, add, ticking);
    }
}
