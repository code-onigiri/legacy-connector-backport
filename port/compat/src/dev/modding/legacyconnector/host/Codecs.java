package dev.modding.legacyconnector.host;

import com.mojang.serialization.DataResult;
import java.util.function.Function;

/** What later DataFixerUpper versions have on their results. */
public final class Codecs {
    private Codecs() {
    }

    private static final java.util.Map<com.mojang.serialization.MapCodec<?>, com.mojang.serialization.Codec<?>> CODECS =
            java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    /** The registered form of a map codec: always the same object, since the registry finds an entry by identity. */
    @SuppressWarnings("unchecked")
    public static <T> com.mojang.serialization.Codec<T> codec(com.mojang.serialization.MapCodec<T> codec) {
        return (com.mojang.serialization.Codec<T>) CODECS.computeIfAbsent(codec, com.mojang.serialization.MapCodec::codec);
    }

    public static <T> com.mojang.serialization.Codec<T> codec(com.mojang.serialization.Codec<T> codec) {
        return codec;
    }

    /** Stands for a call that 1.20.1 has no need of. */
    public static void nothing() {
    }

    /** A partial result is a failure too. */
    public static <R, E extends Throwable> R getOrThrow(DataResult<R> result, Function<String, E> error) throws E {
        if (result.error().isPresent()) throw error.apply(result.error().get().message());
        return result.result().orElseThrow();
    }
}
