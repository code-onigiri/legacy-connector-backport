package dev.modding.legacyconnector.host.network;

import com.mojang.datafixers.util.Function3;
import com.mojang.datafixers.util.Function4;
import com.mojang.datafixers.util.Function5;
import com.mojang.datafixers.util.Function6;
import com.google.common.base.Suppliers;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Reads and writes a value in a network buffer, as in 1.21.1. */
public interface StreamCodec<B, V> extends StreamDecoder<B, V>, StreamEncoder<B, V> {
    @FunctionalInterface
    interface CodecOperation<B, S, T> {
        StreamCodec<B, T> apply(StreamCodec<B, S> codec);
    }

    static <B, V> StreamCodec<B, V> of(StreamEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return new StreamCodec<>() {
            @Override
            public V decode(B in) {
                return decoder.decode(in);
            }

            @Override
            public void encode(B out, V value) {
                encoder.encode(out, value);
            }
        };
    }

    static <B, V> StreamCodec<B, V> ofMember(StreamMemberEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return of((out, v) -> encoder.encode(v, out), decoder);
    }

    static <B, V> StreamCodec<B, V> unit(V only) {
        return of((out, v) -> {
            if (!v.equals(only)) throw new IllegalStateException("Can't encode '" + v + "', expected '" + only + "'");
        }, in -> only);
    }

    static <B, T> StreamCodec<B, T> recursive(UnaryOperator<StreamCodec<B, T>> make) {
        return new StreamCodec<>() {
            private final Supplier<StreamCodec<B, T>> inner = Suppliers.memoize(() -> make.apply(this));

            @Override
            public T decode(B in) {
                return inner.get().decode(in);
            }

            @Override
            public void encode(B out, T value) {
                inner.get().encode(out, value);
            }
        };
    }

    default <O> StreamCodec<B, O> apply(CodecOperation<B, V, O> operation) {
        return operation.apply(this);
    }

    default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
        return of((out, v) -> encode(out, from.apply(v)), in -> to.apply(decode(in)));
    }

    default <O extends io.netty.buffer.ByteBuf> StreamCodec<O, V> mapStream(Function<O, ? extends B> stream) {
        return of((out, v) -> encode(stream.apply(out), v), in -> decode(stream.apply(in)));
    }

    default <U> StreamCodec<B, U> dispatch(Function<? super U, ? extends V> type, Function<? super V, ? extends StreamCodec<? super B, ? extends U>> codecs) {
        return of((out, u) -> {
            V key = type.apply(u);
            @SuppressWarnings("unchecked")
            StreamCodec<? super B, U> codec = (StreamCodec<? super B, U>) codecs.apply(key);
            encode(out, key);
            codec.encode(out, u);
        }, in -> codecs.apply(decode(in)).decode(in));
    }

    @SuppressWarnings("unchecked")
    default <S extends B> StreamCodec<S, V> cast() {
        return (StreamCodec<S, V>) this;
    }

    static <B, C, T1> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, Function<T1, C> make) {
        return of((out, v) -> {
            c1.encode(out, g1.apply(v));
        }, in -> {
            T1 t1 = c1.decode(in);
            return make.apply(t1);
        });
    }

    static <B, C, T1, T2> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2, BiFunction<T1, T2, C> make) {
        return of((out, v) -> {
            c1.encode(out, g1.apply(v));
            c2.encode(out, g2.apply(v));
        }, in -> {
            T1 t1 = c1.decode(in);
            T2 t2 = c2.decode(in);
            return make.apply(t1, t2);
        });
    }

    static <B, C, T1, T2, T3> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3, Function3<T1, T2, T3, C> make) {
        return of((out, v) -> {
            c1.encode(out, g1.apply(v));
            c2.encode(out, g2.apply(v));
            c3.encode(out, g3.apply(v));
        }, in -> {
            T1 t1 = c1.decode(in);
            T2 t2 = c2.decode(in);
            T3 t3 = c3.decode(in);
            return make.apply(t1, t2, t3);
        });
    }

    static <B, C, T1, T2, T3, T4> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3,
            StreamCodec<? super B, T4> c4, Function<C, T4> g4, Function4<T1, T2, T3, T4, C> make) {
        return of((out, v) -> {
            c1.encode(out, g1.apply(v));
            c2.encode(out, g2.apply(v));
            c3.encode(out, g3.apply(v));
            c4.encode(out, g4.apply(v));
        }, in -> {
            T1 t1 = c1.decode(in);
            T2 t2 = c2.decode(in);
            T3 t3 = c3.decode(in);
            T4 t4 = c4.decode(in);
            return make.apply(t1, t2, t3, t4);
        });
    }

    static <B, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3,
            StreamCodec<? super B, T4> c4, Function<C, T4> g4,
            StreamCodec<? super B, T5> c5, Function<C, T5> g5, Function5<T1, T2, T3, T4, T5, C> make) {
        return of((out, v) -> {
            c1.encode(out, g1.apply(v));
            c2.encode(out, g2.apply(v));
            c3.encode(out, g3.apply(v));
            c4.encode(out, g4.apply(v));
            c5.encode(out, g5.apply(v));
        }, in -> {
            T1 t1 = c1.decode(in);
            T2 t2 = c2.decode(in);
            T3 t3 = c3.decode(in);
            T4 t4 = c4.decode(in);
            T5 t5 = c5.decode(in);
            return make.apply(t1, t2, t3, t4, t5);
        });
    }

    static <B, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
            StreamCodec<? super B, T2> c2, Function<C, T2> g2,
            StreamCodec<? super B, T3> c3, Function<C, T3> g3,
            StreamCodec<? super B, T4> c4, Function<C, T4> g4,
            StreamCodec<? super B, T5> c5, Function<C, T5> g5,
            StreamCodec<? super B, T6> c6, Function<C, T6> g6, Function6<T1, T2, T3, T4, T5, T6, C> make) {
        return of((out, v) -> {
            c1.encode(out, g1.apply(v));
            c2.encode(out, g2.apply(v));
            c3.encode(out, g3.apply(v));
            c4.encode(out, g4.apply(v));
            c5.encode(out, g5.apply(v));
            c6.encode(out, g6.apply(v));
        }, in -> {
            T1 t1 = c1.decode(in);
            T2 t2 = c2.decode(in);
            T3 t3 = c3.decode(in);
            T4 t4 = c4.decode(in);
            T5 t5 = c5.decode(in);
            T6 t6 = c6.decode(in);
            return make.apply(t1, t2, t3, t4, t5, t6);
        });
    }
}
