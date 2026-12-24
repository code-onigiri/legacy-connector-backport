package dev.modding.legacyconnector.host.network;

@FunctionalInterface
public interface StreamEncoder<O, T> {
    void encode(O out, T value);
}
