package dev.modding.legacyconnector.host.network;

@FunctionalInterface
public interface StreamMemberEncoder<O, T> {
    void encode(T value, O out);
}
