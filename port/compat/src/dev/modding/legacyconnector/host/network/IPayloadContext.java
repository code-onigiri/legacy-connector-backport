package dev.modding.legacyconnector.host.network;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;

/** What a payload arrived with. As on NeoForge, a handler runs on the main thread already. */
public interface IPayloadContext {
    Connection connection();

    Player player();

    PacketFlow flow();

    CompletableFuture<Void> enqueueWork(Runnable task);

    default <T> CompletableFuture<T> enqueueWork(Supplier<T> task) {
        CompletableFuture<T> result = new CompletableFuture<>();
        enqueueWork(() -> {
            try {
                result.complete(task.get());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result;
    }

    default PacketListener listener() {
        return connection().getPacketListener();
    }

    default void reply(CustomPacketPayload payload) {
        Payloads.send(connection(), flow().getOpposite(), payload);
    }

    default void disconnect(Component reason) {
        connection().disconnect(reason);
    }

    /** Nothing waits for a task here ({@link ConfigurationTasks}). */
    default void finishCurrentTask(ConfigurationTasks.Type type) {
    }
}
