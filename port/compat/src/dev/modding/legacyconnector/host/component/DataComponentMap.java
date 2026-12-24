package dev.modding.legacyconnector.host.component;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public interface DataComponentMap extends Iterable<TypedDataComponent<?>> {
    DataComponentMap EMPTY = new Of(Map.of());

    <T> T get(DataComponentType<? extends T> type);

    Set<DataComponentType<?>> keySet();

    default boolean has(DataComponentType<?> type) {
        return get(type) != null;
    }

    default <T> T getOrDefault(DataComponentType<? extends T> type, T fallback) {
        T value = get(type);
        return value != null ? value : fallback;
    }

    default <T> TypedDataComponent<T> getTyped(DataComponentType<T> type) {
        T value = get(type);
        return value != null ? new TypedDataComponent<>(type, value) : null;
    }

    @Override
    default Iterator<TypedDataComponent<?>> iterator() {
        return stream().iterator();
    }

    default Stream<TypedDataComponent<?>> stream() {
        return keySet().stream().map(t -> TypedDataComponent.createUnchecked(t, get(t)));
    }

    default int size() {
        return keySet().size();
    }

    default boolean isEmpty() {
        return size() == 0;
    }

    default DataComponentMap filter(Predicate<DataComponentType<?>> keep) {
        Builder b = builder();
        for (DataComponentType<?> type : keySet()) if (keep.test(type)) b.values.put(type, get(type));
        return b.build();
    }

    static Builder builder() {
        return new Builder();
    }

    final class Builder {
        private final Map<DataComponentType<?>, Object> values = new LinkedHashMap<>();

        /** Null takes the component away. */
        public <T> Builder set(DataComponentType<T> type, T value) {
            if (value == null) values.remove(type);
            else values.put(type, value);
            return this;
        }

        public Builder addAll(DataComponentMap map) {
            for (TypedDataComponent<?> c : map) values.put(c.type(), c.value());
            return this;
        }

        public DataComponentMap build() {
            return values.isEmpty() ? EMPTY : new Of(new LinkedHashMap<>(values));
        }
    }

    record Of(Map<DataComponentType<?>, Object> values) implements DataComponentMap {
        @Override
        @SuppressWarnings("unchecked")
        public <T> T get(DataComponentType<? extends T> type) {
            return (T) values.get(type);
        }

        @Override
        public Set<DataComponentType<?>> keySet() {
            return Collections.unmodifiableSet(values.keySet());
        }

        @Override
        public String toString() {
            return values.toString();
        }
    }

    /** The components a stack has now; follows the stack. */
    record OfStack(ItemStack stack) implements DataComponentMap {
        @Override
        public <T> T get(DataComponentType<? extends T> type) {
            return Components.get(stack, type);
        }

        @Override
        public Set<DataComponentType<?>> keySet() {
            Set<DataComponentType<?>> out = new LinkedHashSet<>();
            for (DataComponentType<?> type : DataComponents.REGISTRY) if (has(type)) out.add(type);
            return out;
        }

        @Override
        public String toString() {
            return stream().toList().toString();
        }
    }

    /** The components an item gives its stacks. */
    record OfItem(Item item) implements DataComponentMap {
        @Override
        public <T> T get(DataComponentType<? extends T> type) {
            return ItemDefaults.get(item, type);
        }

        @Override
        public Set<DataComponentType<?>> keySet() {
            Set<DataComponentType<?>> out = new LinkedHashSet<>();
            for (DataComponentType<?> type : DataComponents.REGISTRY) if (has(type)) out.add(type);
            return out;
        }

        @Override
        public String toString() {
            return stream().toList().toString();
        }
    }
}
