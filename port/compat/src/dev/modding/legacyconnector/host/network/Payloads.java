package dev.modding.legacyconnector.host.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraftforge.network.NetworkDirection;

/** The registered payload types, and what NeoForge adds to the packet listeners. */
public final class Payloads {
    private static final Map<ResourceLocation, PayloadChannel<?>> CHANNELS = new ConcurrentHashMap<>();

    private Payloads() {
    }

    static void register(PayloadChannel<?> channel) {
        CHANNELS.put(channel.type.id(), channel);
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> PayloadChannel<T> channel(T payload) {
        PayloadChannel<?> channel = CHANNELS.get(payload.type().id());
        if (channel == null) throw new UnsupportedOperationException("Payload " + payload.type().id() + " is not registered");
        return (PayloadChannel<T>) channel;
    }

    private static NetworkDirection direction(PacketFlow flow) {
        return flow == PacketFlow.CLIENTBOUND ? NetworkDirection.PLAY_TO_CLIENT : NetworkDirection.PLAY_TO_SERVER;
    }

    static void packets(CustomPacketPayload payload, PacketFlow flow, java.util.function.Consumer<Packet<?>> to) {
        channel(payload).packets(payload, direction(flow), to);
    }

    public static void send(Connection connection, PacketFlow flow, CustomPacketPayload payload) {
        packets(payload, flow, connection::send);
    }

    /** {@code listener.send(payload)}: to the client from the listener of a server, to the server from that of a client. */
    public static void send(PacketListener listener, CustomPacketPayload payload) {
        boolean server = listener instanceof ServerGamePacketListenerImpl;
        packets(payload, server ? PacketFlow.CLIENTBOUND : PacketFlow.SERVERBOUND,
                server ? ((ServerGamePacketListenerImpl) listener)::send : connection(listener)::send);
    }

    public static boolean hasChannel(PacketListener listener, CustomPacketPayload.Type<?> type) {
        return hasChannel(listener, type.id());
    }

    public static boolean hasChannel(PacketListener listener, CustomPacketPayload payload) {
        return hasChannel(listener, payload.type().id());
    }

    public static boolean hasChannel(PacketListener listener, ResourceLocation id) {
        PayloadChannel<?> channel = CHANNELS.get(id);
        return channel != null && channel.isPresent(connection(listener));
    }

    public static boolean hasChannel(ConfigurationTasks.Listener listener, CustomPacketPayload.Type<?> type) {
        return hasChannel(listener.getConnection(), type.id());
    }

    public static boolean hasChannel(Connection connection, ResourceLocation id) {
        PayloadChannel<?> channel = CHANNELS.get(id);
        return channel != null && channel.isPresent(connection);
    }

    private static Connection connection(PacketListener listener) {
        return listener instanceof ServerGamePacketListenerImpl server ? server.connection : Client.connection(listener);
    }

    public static Packet<?> toClient(CustomPacketPayload payload) {
        return channel(payload).packet(payload, NetworkDirection.PLAY_TO_CLIENT);
    }

    public static Packet<?> toServer(CustomPacketPayload payload) {
        return channel(payload).packet(payload, NetworkDirection.PLAY_TO_SERVER);
    }

    /** Kept apart so that a dedicated server never loads the client classes. */
    private static final class Client {
        static Connection connection(PacketListener listener) {
            return listener instanceof net.minecraft.client.multiplayer.ClientPacketListener client ? client.getConnection() : null;
        }
    }

    public static net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket forget(net.minecraft.world.level.ChunkPos chunk) {
        return new net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket(chunk.x, chunk.z);
    }
}
