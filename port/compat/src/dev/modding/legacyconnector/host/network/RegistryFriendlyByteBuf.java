package dev.modding.legacyconnector.host.network;

import dev.modding.legacyconnector.host.Registries;
import io.netty.buffer.ByteBuf;
import java.util.function.Function;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;

/** The buffer of the play phase, with the registries of the connection's world. */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {
    private final RegistryAccess registries;

    public RegistryFriendlyByteBuf(ByteBuf data, RegistryAccess registries) {
        super(data);
        this.registries = registries;
    }

    public RegistryAccess registryAccess() {
        return registries;
    }

    /** The same data for code that was given a buffer of 1.20.1: both read on in it. */
    public static RegistryFriendlyByteBuf of(ByteBuf data) {
        return data instanceof RegistryFriendlyByteBuf same ? same : new RegistryFriendlyByteBuf(data, Registries.current());
    }

    public static Function<ByteBuf, RegistryFriendlyByteBuf> decorator(RegistryAccess registries) {
        return data -> new RegistryFriendlyByteBuf(data, registries);
    }
}
