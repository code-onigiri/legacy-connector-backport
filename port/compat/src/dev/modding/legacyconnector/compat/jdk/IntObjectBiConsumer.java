package dev.modding.legacyconnector.compat.jdk;

import java.util.Objects;
import java.util.function.BiConsumer;

@FunctionalInterface
public interface IntObjectBiConsumer<V> extends BiConsumer<Integer, V> {
    void accept(int key, V value);

    @Override
    default void accept(Integer key, V value) {
        accept(key.intValue(), value);
    }

    default IntObjectBiConsumer<V> andThen(IntObjectBiConsumer<V> after) {
        Objects.requireNonNull(after);
        return (key, value) -> {
            accept(key, value);
            after.accept(key, value);
        };
    }
}
