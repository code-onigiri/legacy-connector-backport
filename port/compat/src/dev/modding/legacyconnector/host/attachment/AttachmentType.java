package dev.modding.legacyconnector.host.attachment;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.Codec;
import dev.modding.legacyconnector.host.Registries;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkDataEvent;

/** NeoForge's data attachments, for chunks: kept beside them, and in their NBT under the name of the type. */
public final class AttachmentType<T> {
    private static final String NBT = "legacyconnector:attachments";
    private static final Map<ChunkAccess, Map<AttachmentType<?>, Object>> DATA = new MapMaker().weakKeys().makeMap();
    private static final List<AttachmentType<?>> SAVED = new ArrayList<>();

    private final Supplier<T> factory;
    private final IAttachmentSerializer<Tag, T> serializer;
    private final IAttachmentCopyHandler<T> copy;
    private ResourceLocation id;

    private AttachmentType(Supplier<T> factory, IAttachmentSerializer<Tag, T> serializer, IAttachmentCopyHandler<T> copy) {
        this.factory = factory;
        this.serializer = serializer;
        this.copy = copy;
    }

    public static <T> Builder<T> builder(Supplier<T> factory) {
        return new Builder<>(factory);
    }

    /** In the place of the registry. */
    public static synchronized void register(ResourceLocation id, AttachmentType<?> type) {
        type.id = id;
        if (type.serializer == null) return;
        if (SAVED.isEmpty()) {
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, ChunkDataEvent.Load.class, AttachmentType::load);
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, ChunkDataEvent.Save.class, AttachmentType::save);
        }
        SAVED.add(type);
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(ChunkAccess chunk, Supplier<? extends AttachmentType<T>> type) {
        return (T) DATA.computeIfAbsent(chunk, c -> new ConcurrentHashMap<>()).computeIfAbsent(type.get(), t -> t.factory.get());
    }

    public static boolean has(ChunkAccess chunk, Supplier<? extends AttachmentType<?>> type) {
        var data = DATA.get(chunk);
        return data != null && data.containsKey(type.get());
    }

    public static boolean hasAny(ChunkAccess chunk) {
        var data = DATA.get(chunk);
        return data != null && !data.isEmpty();
    }

    @SuppressWarnings("unchecked")
    public static <T> T remove(ChunkAccess chunk, Supplier<? extends AttachmentType<T>> type) {
        var data = DATA.get(chunk);
        return data == null ? null : (T) data.remove(type.get());
    }

    @SuppressWarnings("unchecked")
    public static <T> T set(ChunkAccess chunk, Supplier<? extends AttachmentType<T>> type, T value) {
        return (T) DATA.computeIfAbsent(chunk, c -> new ConcurrentHashMap<>()).put(type.get(), value);
    }

    /** A generated chunk becomes the one of the level. */
    public static void promote(ChunkAccess from, ChunkAccess to) {
        var data = DATA.get(from);
        if (data != null) data.forEach((type, value) -> type.promote(value, to));
    }

    @SuppressWarnings("unchecked")
    private void promote(Object value, ChunkAccess to) {
        T copied = copy != null ? copy.copy((T) value, null, Registries.current())
                : serializer != null ? serializer.read(null, serializer.write((T) value, Registries.current()), Registries.current()) : null;
        if (copied != null) DATA.computeIfAbsent(to, c -> new ConcurrentHashMap<>()).put(this, copied);
    }

    private static void load(ChunkDataEvent.Load event) {
        if (event.getData() == null || !event.getData().contains(NBT, Tag.TAG_COMPOUND)) return;
        CompoundTag saved = event.getData().getCompound(NBT);
        for (AttachmentType<?> type : SAVED) {
            Tag tag = saved.get(type.id.toString());
            if (tag != null) DATA.computeIfAbsent(event.getChunk(), c -> new ConcurrentHashMap<>()).put(type, type.serializer.read(null, tag, Registries.current()));
        }
    }

    private static void save(ChunkDataEvent.Save event) {
        var data = DATA.get(event.getChunk());
        if (data == null) return;
        CompoundTag saved = new CompoundTag();
        for (AttachmentType<?> type : SAVED) type.write(data.get(type), saved);
        if (!saved.isEmpty()) event.getData().put(NBT, saved);
    }

    @SuppressWarnings("unchecked")
    private void write(Object value, CompoundTag to) {
        Tag tag = value == null ? null : serializer.write((T) value, Registries.current());
        if (tag != null) to.put(id.toString(), tag);
    }

    @FunctionalInterface
    public interface IAttachmentCopyHandler<T> {
        T copy(T attachment, IAttachmentHolder holder, HolderLookup.Provider registries);
    }

    public static final class Builder<T> {
        private final Supplier<T> factory;
        private IAttachmentSerializer<Tag, T> serializer;
        private IAttachmentCopyHandler<T> copy;

        private Builder(Supplier<T> factory) {
            this.factory = factory;
        }

        @SuppressWarnings("unchecked")
        public Builder<T> serialize(IAttachmentSerializer<?, T> serializer) {
            this.serializer = (IAttachmentSerializer<Tag, T>) serializer;
            return this;
        }

        public Builder<T> serialize(Codec<T> codec) {
            return serialize(new IAttachmentSerializer<Tag, T>() {
                @Override
                public T read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
                    return codec.parse(NbtOps.INSTANCE, tag).result().orElseGet(factory);
                }

                @Override
                public Tag write(T value, HolderLookup.Provider registries) {
                    return codec.encodeStart(NbtOps.INSTANCE, value).result().orElse(null);
                }
            });
        }

        public Builder<T> copyHandler(IAttachmentCopyHandler<T> copy) {
            this.copy = copy;
            return this;
        }

        public AttachmentType<T> build() {
            return new AttachmentType<>(factory, serializer, copy);
        }
    }
}
