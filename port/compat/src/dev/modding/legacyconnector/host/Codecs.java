package dev.modding.legacyconnector.host;

import com.mojang.serialization.DataResult;
import java.util.function.Function;

/** What later DataFixerUpper versions have on their results. */
public final class Codecs {
    private Codecs() {
    }

    /** A partial result is a failure too. */
    public static <R, E extends Throwable> R getOrThrow(DataResult<R> result, Function<String, E> error) throws E {
        if (result.error().isPresent()) throw error.apply(result.error().get().message());
        return result.result().orElseThrow();
    }
}
