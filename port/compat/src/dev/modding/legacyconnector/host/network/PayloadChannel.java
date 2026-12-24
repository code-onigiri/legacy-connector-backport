package dev.modding.legacyconnector.host.network;

import dev.modding.legacyconnector.host.Registries;
import io.netty.buffer.Unpooled;
import io.netty.util.AttributeKey;
import java.io.ByteArrayOutputStream;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.LoggerFactory;

/**
 * One payload type on a Forge channel. 1.20.1 takes 32767 bytes to the server and 1048576 to the client in one packet and refuses longer ones;
 * NeoForge splits them, and so does this.
 */
final class PayloadChannel<T extends CustomPacketPayload> {
    private static final int PART_TO_SERVER = 30_000, PART_TO_CLIENT = 1_000_000, MOST_TO_SERVER = 1 << 21, MOST_TO_CLIENT = 1 << 27;

    private record Part(boolean last, byte[] data) {
    }

    final CustomPacketPayload.Type<T> type;
    private final StreamCodec<? super RegistryFriendlyByteBuf, T> codec;
    private final IPayloadHandler<T> handler;
    private final SimpleChannel channel;
    private final AttributeKey<ByteArrayOutputStream> begun;

    PayloadChannel(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler, String version,
            boolean optional, Optional<NetworkDirection> direction) {
        this.type = type;
        this.codec = codec;
        this.handler = handler;
        this.begun = AttributeKey.valueOf("legacyconnector:begun/" + type.id());
        var accepted = optional ? NetworkRegistry.acceptMissingOr(version) : (java.util.function.Predicate<String>) version::equals;
        channel = NetworkRegistry.newSimpleChannel(type.id(), () -> version, accepted, accepted);
        channel.registerMessage(0, Part.class, (part, out) -> out.writeBoolean(part.last).writeBytes(part.data), in -> {
            boolean last = in.readBoolean();
            byte[] data = new byte[in.readableBytes()];
            in.readBytes(data);
            return new Part(last, data);
        }, this::receive, direction);
    }

    boolean isPresent(Connection connection) {
        return connection != null && channel.isRemotePresent(connection);
    }

    private byte[] encode(T payload) {
        RegistryFriendlyByteBuf out = new RegistryFriendlyByteBuf(Unpooled.buffer(), Registries.current());
        try {
            codec.encode(out, payload);
            byte[] data = new byte[out.readableBytes()];
            out.readBytes(data);
            return data;
        } finally {
            out.release();
        }
    }

    /** Gives the packets of the payload, in the order they have to be sent. */
    void packets(T payload, NetworkDirection direction, Consumer<Packet<?>> to) {
        byte[] data = encode(payload);
        int size = direction == NetworkDirection.PLAY_TO_SERVER ? PART_TO_SERVER : PART_TO_CLIENT;
        if (data.length <= size) {
            to.accept(channel.toVanillaPacket(new Part(true, data), direction));
            return;
        }
        for (int at = 0; at < data.length; at += size) {
            int end = Math.min(data.length, at + size);
            to.accept(channel.toVanillaPacket(new Part(end == data.length, java.util.Arrays.copyOfRange(data, at, end)), direction));
        }
    }

    /** The payload as the one packet its caller needs. */
    Packet<?> packet(T payload, NetworkDirection direction) {
        return channel.toVanillaPacket(new Part(true, encode(payload)), direction);
    }

    private void receive(Part part, Supplier<NetworkEvent.Context> from) {
        NetworkEvent.Context context = from.get();
        context.setPacketHandled(true);
        var parts = context.getNetworkManager().channel().attr(begun);
        byte[] data = part.data;
        if (!part.last || parts.get() != null) {
            ByteArrayOutputStream all = parts.get();
            if (all == null) parts.set(all = new ByteArrayOutputStream());
            if (all.size() + data.length > (context.getDirection() == NetworkDirection.PLAY_TO_SERVER ? MOST_TO_SERVER : MOST_TO_CLIENT)) {
                parts.set(null);
                throw new io.netty.handler.codec.DecoderException("Payload " + type.id() + " is too long");
            }
            all.writeBytes(data);
            if (!part.last) return;
            parts.set(null);
            data = all.toByteArray();
        }
        T payload = codec.decode(new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), Registries.current()));
        IPayloadContext wrapped = new Context(context);
        context.enqueueWork(() -> {
            try {
                handler.handle(payload, wrapped);
            } catch (RuntimeException | LinkageError e) {
                LoggerFactory.getLogger("LegacyConnector/Network").error("Failed to process the payload {}", type.id(), e);
            }
        });
    }

    private record Context(NetworkEvent.Context context) implements IPayloadContext {
        @Override
        public Connection connection() {
            return context.getNetworkManager();
        }

        @Override
        public Player player() {
            return context.getDirection() == NetworkDirection.PLAY_TO_CLIENT ? Client.player() : context.getSender();
        }

        @Override
        public PacketFlow flow() {
            return context.getDirection() == NetworkDirection.PLAY_TO_CLIENT ? PacketFlow.CLIENTBOUND : PacketFlow.SERVERBOUND;
        }

        @Override
        public CompletableFuture<Void> enqueueWork(Runnable task) {
            return context.enqueueWork(task);
        }
    }

    /** Kept apart so that a dedicated server never loads the client classes. */
    private static final class Client {
        static Player player() {
            return net.minecraft.client.Minecraft.getInstance().player;
        }
    }
}
