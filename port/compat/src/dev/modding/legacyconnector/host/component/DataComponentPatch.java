package dev.modding.legacyconnector.host.component;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;

/** The components of a stack that differ from its item's; an empty value is one taken away. */
public final class DataComponentPatch {
    public static final DataComponentPatch EMPTY = new DataComponentPatch(Map.of());
    /** {@code {"id": value, "!id": {}}}, as in 1.21.1. */
    public static final Codec<DataComponentPatch> CODEC = new PatchCodec();

    /** Where the values come from until all of them are asked for: most callers want to know about one. */
    private final Item item;
    private final CompoundTag tag;
    private Map<DataComponentType<?>, Optional<?>> values;

    private DataComponentPatch(Map<DataComponentType<?>, Optional<?>> values) {
        this.item = null;
        this.tag = null;
        this.values = values;
    }

    private DataComponentPatch(Item item, CompoundTag tag) {
        this.item = item;
        this.tag = tag;
    }

    /** What the tag says; it is read later, from the values it has now. A value changed in place shows through, as nothing here does that. */
    static DataComponentPatch of(Item item, CompoundTag tag) {
        return tag == null || tag.isEmpty() ? EMPTY : new DataComponentPatch(item, StackTag.shallow(tag));
    }

    private static <T> Optional<T> own(DataComponentType<T> type, Item item, CompoundTag tag) {
        T value = type.read(item, tag);
        return value == null || value.equals(ItemDefaults.get(item, type)) ? null : Optional.of(value);
    }

    private Map<DataComponentType<?>, Optional<?>> values() {
        if (values == null) {
            Map<DataComponentType<?>, Optional<?>> all = new LinkedHashMap<>();
            for (DataComponentType<?> type : DataComponents.REGISTRY) {
                Optional<?> value = own(type, item, tag);
                if (value != null) all.put(type, value);
            }
            values = all;
        }
        return values;
    }

    /** Null: the patch says nothing about it. */
    @SuppressWarnings("unchecked")
    public <T> Optional<? extends T> get(DataComponentType<? extends T> type) {
        return (Optional<? extends T>) (values != null ? values.get(type) : own(type, item, tag));
    }

    public Set<Map.Entry<DataComponentType<?>, Optional<?>>> entrySet() {
        return Collections.unmodifiableMap(values()).entrySet();
    }

    public int size() {
        return values().size();
    }

    public boolean isEmpty() {
        return values().isEmpty();
    }

    public DataComponentPatch forget(Predicate<DataComponentType<?>> which) {
        Map<DataComponentType<?>, Optional<?>> out = new LinkedHashMap<>(values());
        out.keySet().removeIf(which);
        return out.isEmpty() ? EMPTY : new DataComponentPatch(out);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DataComponentPatch p && values().equals(p.values());
    }

    @Override
    public int hashCode() {
        return values().hashCode();
    }

    @Override
    public String toString() {
        return values().toString();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final Map<DataComponentType<?>, Optional<?>> values = new LinkedHashMap<>();

        private Builder() {
        }

        public <T> Builder set(DataComponentType<T> type, T value) {
            values.put(type, Optional.of(value));
            return this;
        }

        public <T> Builder set(TypedDataComponent<T> component) {
            return set(component.type(), component.value());
        }

        public <T> Builder remove(DataComponentType<T> type) {
            values.put(type, Optional.empty());
            return this;
        }

        public DataComponentPatch build() {
            return values.isEmpty() ? EMPTY : new DataComponentPatch(new LinkedHashMap<>(values));
        }
    }

    private static final class PatchCodec implements Codec<DataComponentPatch> {
        @SuppressWarnings("unchecked")
        private static <T, D> DataResult<D> encode(DataComponentType<T> type, Object value, DynamicOps<D> ops) {
            return type.codecOrThrow().encodeStart(ops, (T) value);
        }

        @Override
        public <D> DataResult<D> encode(DataComponentPatch patch, DynamicOps<D> ops, D prefix) {
            DataResult<D> out = DataResult.success(prefix);
            for (Map.Entry<DataComponentType<?>, Optional<?>> e : patch.entrySet()) {
                DataComponentType<?> type = e.getKey();
                if (type.isTransient()) continue;
                D key = ops.createString((e.getValue().isEmpty() ? "!" : "") + type);
                DataResult<D> value = e.getValue().isEmpty() ? DataResult.success(ops.emptyMap()) : encode(type, e.getValue().get(), ops);
                out = out.flatMap(map -> value.flatMap(v -> ops.mergeToMap(map, key, v)));
            }
            return out.flatMap(map -> map.equals(ops.empty()) ? DataResult.success(ops.emptyMap()) : DataResult.success(map));
        }

        @Override
        public <D> DataResult<Pair<DataComponentPatch, D>> decode(DynamicOps<D> ops, D input) {
            return ops.getMapValues(input).flatMap(entries -> {
                DataResult<Builder> out = DataResult.success(builder());
                for (Pair<D, D> e : entries.toList()) out = out.flatMap(b -> ops.getStringValue(e.getFirst()).flatMap(key -> add(b, key, ops, e.getSecond())));
                return out.map(b -> Pair.of(b.build(), ops.empty()));
            });
        }

        private static <D> DataResult<Builder> add(Builder b, String key, DynamicOps<D> ops, D value) {
            boolean removed = key.startsWith("!");
            DataComponentType<?> type = DataComponents.byKey(removed ? key.substring(1) : key);
            if (type == null || type.isTransient()) return DataResult.error(() -> "No component with type: '" + key + "'");
            return removed ? DataResult.success(b.remove(type)) : parse(b, type, ops, value);
        }

        private static <T, D> DataResult<Builder> parse(Builder b, DataComponentType<T> type, DynamicOps<D> ops, D value) {
            return type.codecOrThrow().parse(ops, value).map(v -> b.set(type, v));
        }
    }
}
