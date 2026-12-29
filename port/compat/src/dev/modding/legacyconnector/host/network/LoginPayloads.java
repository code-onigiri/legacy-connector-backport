package dev.modding.legacyconnector.host.network;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.HandshakeHandler;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class LoginPayloads {
    private interface Source {
        void append(Connection connection, Consumer<NetworkRegistry.LoginPayload> to);
    }

    private static final List<Source> SOURCES = new ArrayList<>();

    private LoginPayloads() {}

    public static <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, Supplier<? extends Iterable<T>> payloads,
            java.util.function.BiFunction<T, Connection, Component> receive) {
        ResourceLocation id = type.id();
        var accepted = NetworkRegistry.acceptMissingOr("1");
        SimpleChannel channel = NetworkRegistry.newSimpleChannel(id, () -> "1", accepted, accepted);
        channel.registerMessage(0, Message.class, (message, buf) -> buf.writeByteArray(message.data),
                buf -> new Message(buf.readByteArray(1024 * 1024)), (message, from) -> {
                    NetworkEvent.Context context = from.get();
                    context.setPacketHandled(true);
                    context.enqueueWork(() -> {
                        Connection connection = context.getNetworkManager();
                        if (!connection.isConnected()) return;
                        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(message.data));
                        try {
                            Component error = receive.apply(codec.decode(buf), connection);
                            if (error == null) channel.reply(new Ack(), context);
                            else connection.disconnect(error);
                        } catch (RuntimeException e) {
                            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Network").error("Cannot read login payload {}", id, e);
                            connection.disconnect(Component.literal("Legacy Connector: invalid login payload " + id));
                        } finally {
                            buf.release();
                        }
                    });
                }, java.util.Optional.of(NetworkDirection.LOGIN_TO_CLIENT));
        channel.messageBuilder(Ack.class, 1, NetworkDirection.LOGIN_TO_SERVER)
                .encoder((ack, buf) -> {})
                .decoder(buf -> new Ack())
                .loginIndex(Ack::getAsInt, (ack, index) -> ack.index = index)
                .consumerNetworkThread(HandshakeHandler.indexFirst((handshake, ack, from) -> from.get().setPacketHandled(true)))
                .add();
        SOURCES.add((connection, to) -> {
            if (!channel.isRemotePresent(connection)) return;
            for (T payload : payloads.get()) {
                FriendlyByteBuf data = new FriendlyByteBuf(Unpooled.buffer());
                try {
                    codec.encode(data, payload);
                    var bytes = new byte[data.readableBytes()];
                    data.readBytes(bytes);
                    FriendlyByteBuf encoded = new FriendlyByteBuf(Unpooled.buffer());
                    channel.encodeMessage(new Message(bytes), encoded);
                    to.accept(new NetworkRegistry.LoginPayload(encoded, id, id.toString(), true));
                } finally {
                    data.release();
                }
            }
        });
    }

    public static void append(Connection connection, Consumer<NetworkRegistry.LoginPayload> to) {
        for (Source source : SOURCES) source.append(connection, to);
    }

    private record Message(byte[] data) {}

    private static final class Ack implements IntSupplier {
        private int index;

        @Override
        public int getAsInt() {
            return index;
        }
    }
}
