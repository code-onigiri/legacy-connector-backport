package dev.modding.legacyconnector.host.network;

@FunctionalInterface
public interface StreamDecoder<I, T> {
    T decode(I in);
}
