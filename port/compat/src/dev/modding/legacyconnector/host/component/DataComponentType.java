package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import dev.modding.legacyconnector.host.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;

/** A kind of component and how a stack's tag holds it. One made by {@link #builder} is kept under its id. */
public class DataComponentType<T> {
    public static final Codec<DataComponentType<?>> CODEC = ExtraCodecs.lazyInitializedCodec(() -> DataComponents.REGISTRY.byNameCodec());

    private final Codec<T> codec;
    private String key;

    protected DataComponentType(Codec<T> codec) {
        this.codec = codec;
    }

    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    public Codec<T> codec() {
        return codec;
    }

    public Codec<T> codecOrThrow() {
        if (codec == null) throw new IllegalStateException(this + " is not a persistent component");
        return codec;
    }

    public boolean isTransient() {
        return codec == null;
    }

    /** The id, or null before the type is registered. */
    final String key() {
        if (key == null) {
            ResourceLocation id = DataComponents.REGISTRY.getKey(this);
            if (id != null) key = id.toString();
        }
        return key;
    }

    static DynamicOps<Tag> ops() {
        return RegistryOps.create(NbtOps.INSTANCE, Registries.current());
    }

    /** What the tag says, or null when it says nothing. */
    protected T read(Item item, CompoundTag tag) {
        Tag value = key() == null || codec == null ? null : tag.get(key);
        return value == null ? null : codec.parse(ops(), value).result().orElse(null);
    }

    /** Puts the value into the tag; null leaves nothing of the component there. Compounds and lists inside the tag are replaced, never changed. */
    protected void write(Item item, CompoundTag tag, T value) {
        if (key() == null) throw new IllegalStateException("The component type is not registered");
        if (value == null) tag.remove(key);
        else tag.put(key, codecOrThrow().encodeStart(ops(), value).getOrThrow(false, e -> { }));
    }

    /** Takes away a component the item has by default. */
    protected void writeRemoved(Item item, CompoundTag tag) {
        write(item, tag, null);
    }

    /** What the item says by itself, or null. */
    protected T defaultOf(Item item) {
        return null;
    }

    @Override
    public String toString() {
        return key() == null ? "unregistered component" : key;
    }

    public static final class Builder<T> {
        private Codec<T> codec;

        private Builder() {
        }

        public Builder<T> persistent(Codec<T> codec) {
            this.codec = codec;
            return this;
        }

        public Builder<T> cacheEncoding() {
            return this;
        }

        public DataComponentType<T> build() {
            return new DataComponentType<>(codec);
        }
    }
}
