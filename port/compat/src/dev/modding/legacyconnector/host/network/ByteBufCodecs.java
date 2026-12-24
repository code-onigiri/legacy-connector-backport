package dev.modding.legacyconnector.host.network;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import dev.modding.legacyconnector.host.Codecs;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.IdMap;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;

/** The codecs of 1.21.1 for plain values. A lone tag is packed into a compound, the only one 1.20.1 writes. */
public interface ByteBufCodecs {
    int MAX_INITIAL_COLLECTION_SIZE = 65536;
    StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
    StreamCodec<ByteBuf, Byte> BYTE = StreamCodec.of((out, v) -> out.writeByte(v), ByteBuf::readByte);
    StreamCodec<ByteBuf, Short> SHORT = StreamCodec.of((out, v) -> out.writeShort(v), ByteBuf::readShort);
    StreamCodec<ByteBuf, Integer> UNSIGNED_SHORT = StreamCodec.of(ByteBuf::writeShort, ByteBuf::readUnsignedShort);
    StreamCodec<ByteBuf, Integer> INT = StreamCodec.of(ByteBuf::writeInt, ByteBuf::readInt);
    StreamCodec<ByteBuf, Integer> VAR_INT = friendly(FriendlyByteBuf::writeVarInt, FriendlyByteBuf::readVarInt);
    StreamCodec<ByteBuf, Long> VAR_LONG = friendly(FriendlyByteBuf::writeVarLong, FriendlyByteBuf::readVarLong);
    StreamCodec<ByteBuf, Float> FLOAT = StreamCodec.of(ByteBuf::writeFloat, ByteBuf::readFloat);
    StreamCodec<ByteBuf, Double> DOUBLE = StreamCodec.of(ByteBuf::writeDouble, ByteBuf::readDouble);
    StreamCodec<ByteBuf, byte[]> BYTE_ARRAY = friendly(FriendlyByteBuf::writeByteArray, FriendlyByteBuf::readByteArray);
    StreamCodec<ByteBuf, String> STRING_UTF8 = stringUtf8(FriendlyByteBuf.MAX_STRING_LENGTH);
    StreamCodec<ByteBuf, CompoundTag> COMPOUND_TAG = compound(FriendlyByteBuf::readNbt);
    StreamCodec<ByteBuf, CompoundTag> TRUSTED_COMPOUND_TAG = compound(FriendlyByteBuf::readAnySizeNbt);
    StreamCodec<ByteBuf, Tag> TAG = COMPOUND_TAG.map(c -> c.get("v"), ByteBufCodecs::packed);
    StreamCodec<ByteBuf, Tag> TRUSTED_TAG = TRUSTED_COMPOUND_TAG.map(c -> c.get("v"), ByteBufCodecs::packed);
    StreamCodec<ByteBuf, Optional<CompoundTag>> OPTIONAL_COMPOUND_TAG = friendly((out, v) -> out.writeNbt(v.orElse(null)), in -> Optional.ofNullable(in.readNbt()));

    private static CompoundTag packed(Tag tag) {
        CompoundTag c = new CompoundTag();
        c.put("v", tag);
        return c;
    }

    private static StreamCodec<ByteBuf, CompoundTag> compound(Function<FriendlyByteBuf, CompoundTag> read) {
        return friendly(FriendlyByteBuf::writeNbt, in -> {
            CompoundTag tag = read.apply(in);
            if (tag == null) throw new DecoderException("Expected non-null compound tag");
            return tag;
        });
    }

    static FriendlyByteBuf friendly(ByteBuf data) {
        return data instanceof FriendlyByteBuf same ? same : new FriendlyByteBuf(data);
    }

    private static <V> StreamCodec<ByteBuf, V> friendly(BiConsumer<FriendlyByteBuf, V> write, Function<FriendlyByteBuf, V> read) {
        return StreamCodec.of((out, v) -> write.accept(friendly(out), v), in -> read.apply(friendly(in)));
    }

    static StreamCodec<ByteBuf, byte[]> byteArray(int max) {
        return friendly((out, v) -> {
            if (v.length > max) throw new EncoderException("ByteArray with size " + v.length + " is bigger than allowed " + max);
            out.writeByteArray(v);
        }, in -> in.readByteArray(max));
    }

    static StreamCodec<ByteBuf, String> stringUtf8(int max) {
        return friendly((out, v) -> out.writeUtf(v, max), in -> in.readUtf(max));
    }

    static <T> StreamCodec<ByteBuf, T> fromCodec(Codec<T> codec) {
        return TAG.map(tag -> Codecs.getOrThrow(codec.parse(NbtOps.INSTANCE, tag), DecoderException::new),
                v -> Codecs.getOrThrow(codec.encodeStart(NbtOps.INSTANCE, v), EncoderException::new));
    }

    static <T> StreamCodec<ByteBuf, T> fromCodecTrusted(Codec<T> codec) {
        return TRUSTED_TAG.map(tag -> Codecs.getOrThrow(codec.parse(NbtOps.INSTANCE, tag), DecoderException::new),
                v -> Codecs.getOrThrow(codec.encodeStart(NbtOps.INSTANCE, v), EncoderException::new));
    }

    static <T> StreamCodec<RegistryFriendlyByteBuf, T> fromCodecWithRegistries(Codec<T> codec) {
        return StreamCodec.of((out, v) -> TAG.encode(out, Codecs.getOrThrow(codec.encodeStart(RegistryOps.create(NbtOps.INSTANCE, out.registryAccess()), v), EncoderException::new)),
                in -> Codecs.getOrThrow(codec.parse(RegistryOps.create(NbtOps.INSTANCE, in.registryAccess()), TAG.decode(in)), DecoderException::new));
    }

    static <T> StreamCodec<RegistryFriendlyByteBuf, T> fromCodecWithRegistriesTrusted(Codec<T> codec) {
        return fromCodecWithRegistries(codec);
    }

    static <B extends ByteBuf, V> StreamCodec<B, Optional<V>> optional(StreamCodec<B, V> codec) {
        return StreamCodec.of((out, v) -> {
            out.writeBoolean(v.isPresent());
            v.ifPresent(x -> codec.encode(out, x));
        }, in -> in.readBoolean() ? Optional.of(codec.decode(in)) : Optional.empty());
    }

    static int readCount(ByteBuf in, int max) {
        int n = VAR_INT.decode(in);
        if (n < 0 || n > max) throw new DecoderException(n + " elements exceeded max size of: " + max);
        return n;
    }

    static void writeCount(ByteBuf out, int n, int max) {
        if (n > max) throw new EncoderException(n + " elements exceeded max size of: " + max);
        VAR_INT.encode(out, n);
    }

    static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> make, StreamCodec<? super B, V> codec) {
        return collection(make, codec, Integer.MAX_VALUE);
    }

    static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> make, StreamCodec<? super B, V> codec, int max) {
        return StreamCodec.of((out, c) -> {
            writeCount(out, c.size(), max);
            for (V v : c) codec.encode(out, v);
        }, in -> {
            int n = readCount(in, max);
            C c = make.apply(Math.min(n, MAX_INITIAL_COLLECTION_SIZE));
            for (int i = 0; i < n; i++) c.add(codec.decode(in));
            return c;
        });
    }

    static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec.CodecOperation<B, V, C> collection(IntFunction<C> make) {
        return codec -> collection(make, codec);
    }

    static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list() {
        return list(Integer.MAX_VALUE);
    }

    static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list(int max) {
        return codec -> collection((IntFunction<List<V>>) ArrayList::new, codec, max);
    }

    static <B extends ByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(IntFunction<? extends M> make, StreamCodec<? super B, K> keys, StreamCodec<? super B, V> values) {
        return map(make, keys, values, Integer.MAX_VALUE);
    }

    static <B extends ByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(IntFunction<? extends M> make, StreamCodec<? super B, K> keys, StreamCodec<? super B, V> values, int max) {
        return StreamCodec.of((out, m) -> {
            writeCount(out, m.size(), max);
            m.forEach((k, v) -> {
                keys.encode(out, k);
                values.encode(out, v);
            });
        }, in -> {
            int n = readCount(in, max);
            M m = make.apply(Math.min(n, MAX_INITIAL_COLLECTION_SIZE));
            for (int i = 0; i < n; i++) {
                K k = keys.decode(in);
                m.put(k, values.decode(in));
            }
            return m;
        });
    }

    static <B extends ByteBuf, L, R> StreamCodec<B, Either<L, R>> either(StreamCodec<? super B, L> left, StreamCodec<? super B, R> right) {
        return StreamCodec.of((out, v) -> v.ifLeft(l -> {
            out.writeBoolean(true);
            left.encode(out, l);
        }).ifRight(r -> {
            out.writeBoolean(false);
            right.encode(out, r);
        }), in -> in.readBoolean() ? Either.left(left.decode(in)) : Either.right(right.decode(in)));
    }

    static <T> StreamCodec<ByteBuf, T> idMapper(IntFunction<T> byId, ToIntFunction<T> id) {
        return VAR_INT.map(byId::apply, id::applyAsInt);
    }

    static <T> StreamCodec<ByteBuf, T> idMapper(IdMap<T> map) {
        return idMapper(map::byIdOrThrow, v -> {
            int id = map.getId(v);
            if (id < 0) throw new EncoderException("Can't find id for '" + v + "' in map " + map);
            return id;
        });
    }

    static <T> StreamCodec<RegistryFriendlyByteBuf, T> registry(ResourceKey<? extends Registry<T>> key) {
        return StreamCodec.of((out, v) -> idMapper(out.registryAccess().registryOrThrow(key)).encode(out, v),
                in -> idMapper(in.registryAccess().registryOrThrow(key)).decode(in));
    }

    static <T> StreamCodec<RegistryFriendlyByteBuf, Holder<T>> holderRegistry(ResourceKey<? extends Registry<T>> key) {
        return StreamCodec.of((out, v) -> idMapper(out.registryAccess().registryOrThrow(key).asHolderIdMap()).encode(out, v),
                in -> idMapper(in.registryAccess().registryOrThrow(key).asHolderIdMap()).decode(in));
    }
}
