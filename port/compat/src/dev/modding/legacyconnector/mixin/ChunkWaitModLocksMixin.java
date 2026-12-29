package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.core.LegacyModLocks;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.util.thread.BlockableEventLoop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/**
 * The server thread waits here for a chunk that workers generate. When a legacy mod's code asked for the chunk, the thread holds that mod's lock, and the workers
 * need the lock for the mod's own generation handlers: the wait lends it to them ({@link LegacyModLocks#lending}). Upstream wraps the executor's own
 * {@code managedBlock} (ChunkWaitLendsModLocksMixin), which 1.20.1 inherits from the event loop.
 */
@Mixin(ServerChunkCache.class)
public abstract class ChunkWaitModLocksMixin {
    @WrapOperation(method = {"getChunk", "getChunkFuture"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache$MainThreadExecutor;managedBlock(Ljava/util/function/BooleanSupplier;)V"))
    private void legacyconnector$lendModLocks(@Coerce BlockableEventLoop<?> executor, BooleanSupplier done, Operation<Void> original) {
        if (done.getAsBoolean()) original.call(executor, done);
        else LegacyModLocks.lending(done, until -> original.call(executor, until));
    }
}
