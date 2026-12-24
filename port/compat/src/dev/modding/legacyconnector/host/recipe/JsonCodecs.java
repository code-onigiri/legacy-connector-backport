package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.function.Function;
import java.util.stream.Stream;

/** Codecs for what 1.20.1 only reads and writes as JSON. */
public final class JsonCodecs {
    private JsonCodecs() {
    }

    public static <T> Codec<T> of(Function<JsonElement, T> read, Function<T, JsonElement> write) {
        return new Codec<>() {
            @Override
            public <O> DataResult<Pair<T, O>> decode(DynamicOps<O> ops, O input) {
                return attempt(() -> Pair.of(read.apply(ops.convertTo(JsonOps.INSTANCE, input)), ops.empty()));
            }

            @Override
            public <O> DataResult<O> encode(T value, DynamicOps<O> ops, O prefix) {
                return attempt(() -> JsonOps.INSTANCE.convertTo(ops, write.apply(value)));
            }
        };
    }

    /** Reads its fields from an object that may have others too. */
    public static <T> MapCodec<T> map(Function<JsonObject, T> read, Function<T, JsonObject> write) {
        return new MapCodec<>() {
            @Override
            public <O> DataResult<T> decode(DynamicOps<O> ops, MapLike<O> input) {
                return attempt(() -> {
                    JsonObject json = new JsonObject();
                    input.entries().forEach(e -> json.add(ops.getStringValue(e.getFirst()).result().orElseThrow(), ops.convertTo(JsonOps.INSTANCE, e.getSecond())));
                    return read.apply(json);
                });
            }

            @Override
            public <O> RecordBuilder<O> encode(T value, DynamicOps<O> ops, RecordBuilder<O> out) {
                DataResult<JsonObject> json = attempt(() -> write.apply(value));
                if (json.error().isPresent()) return out.withErrorsFrom(json);
                json.result().orElseThrow().entrySet().forEach(e -> out.add(e.getKey(), JsonOps.INSTANCE.convertTo(ops, e.getValue())));
                return out;
            }

            @Override
            public <O> Stream<O> keys(DynamicOps<O> ops) {
                return Stream.empty();
            }
        };
    }

    private interface Attempt<T> {
        T run();
    }

    private static <T> DataResult<T> attempt(Attempt<T> a) {
        try {
            return DataResult.success(a.run());
        } catch (RuntimeException e) {
            String message = e.getMessage() == null ? e.toString() : e.getMessage();
            return DataResult.error(() -> message);
        }
    }
}
