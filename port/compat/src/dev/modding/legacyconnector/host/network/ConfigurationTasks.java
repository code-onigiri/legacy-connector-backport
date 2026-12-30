package dev.modding.legacyconnector.host.network;

import java.util.function.Consumer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * NeoForge's configuration phase, which 1.20.1 does not have. The tasks run when the player is put into the world, before the recipes and tags are
 * sent and before any mod hears of the player; their payloads are play packets, so they arrive before those of mods.
 */
public final class ConfigurationTasks {
    private ConfigurationTasks() {
    }

    public record Type(ResourceLocation id) {
    }

    public interface Task {
        void run(Consumer<CustomPacketPayload> sender);

        Type type();
    }

    /** The other side of the connection, as far as a task asks about it. */
    public record Listener(Connection getConnection, ServerPlayer player) {
        /** The name of NeoForge's getter. */
        public Connection getConnection() {
            return getConnection;
        }

        public boolean hasChannel(CustomPacketPayload.Type<?> type) {
            return Payloads.hasChannel(player.connection, type);
        }

        /** Nothing waits for a task here. */
        public void finishCurrentTask(Type type) {
        }
    }

    public static final class RegisterEvent extends Event implements IModBusEvent {
        private final Listener listener;

        /** For Forge's event bus. */
        public RegisterEvent() {
            this(null);
        }

        RegisterEvent(Listener listener) {
            this.listener = listener;
        }

        public Listener getListener() {
            return listener;
        }

        public void register(Task task) {
            task.run(payload -> Payloads.send(listener.getConnection(), PacketFlow.CLIENTBOUND, payload));
        }
    }

    public static void listen() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (OnDatapackSyncEvent e) -> {
            ServerPlayer player = e.getPlayer();
            if (player == null || player.connection == null) return; // a reload goes to players that have been asked already
            ModLoader.get().postEvent(new RegisterEvent(new Listener(player.connection.connection, player)));
        });
    }
}
