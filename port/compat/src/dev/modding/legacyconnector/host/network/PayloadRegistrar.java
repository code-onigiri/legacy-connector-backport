package dev.modding.legacyconnector.host.network;

import java.util.Optional;
import net.minecraftforge.network.NetworkDirection;

/** Each payload type gets a Forge channel of its own, so {@code hasChannel} can tell them apart as on NeoForge. */
public final class PayloadRegistrar {
    private final String version;
    private final boolean optional;

    public PayloadRegistrar(String version) {
        this(version, false);
    }

    private PayloadRegistrar(String version, boolean optional) {
        this.version = version;
        this.optional = optional;
    }

    public PayloadRegistrar optional() {
        return new PayloadRegistrar(version, true);
    }

    public PayloadRegistrar versioned(String version) {
        return new PayloadRegistrar(version, optional);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        return register(type, codec, handler, Optional.empty());
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        return register(type, codec, handler, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        return register(type, codec, handler, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** The payloads of {@link ConfigurationTasks} are sent in play. */
    public <T extends CustomPacketPayload> PayloadRegistrar configurationToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        return playToClient(type, codec, handler);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar configurationToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        return playToServer(type, codec, handler);
    }

    private <T extends CustomPacketPayload> PayloadRegistrar register(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler, Optional<NetworkDirection> direction) {
        Payloads.register(new PayloadChannel<>(type, codec, handler, version, optional, direction));
        return this;
    }
}
