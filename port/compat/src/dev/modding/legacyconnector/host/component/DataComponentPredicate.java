package dev.modding.legacyconnector.host.component;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;

/** Asks for exact values of some components. */
public final class DataComponentPredicate implements Predicate<DataComponentMap> {
    public static final DataComponentPredicate EMPTY = new DataComponentPredicate(DataComponentMap.EMPTY);

    private final DataComponentMap expected;

    private DataComponentPredicate(DataComponentMap expected) {
        this.expected = expected;
    }

    public static DataComponentPredicate allOf(DataComponentMap map) {
        return new DataComponentPredicate(map);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean test(DataComponentMap map) {
        for (TypedDataComponent<?> c : expected) if (!c.value().equals(map.get(c.type()))) return false;
        return true;
    }

    public boolean test(ItemStack stack) {
        return test(new DataComponentMap.OfStack(stack));
    }

    public boolean alwaysMatches() {
        return expected.isEmpty();
    }

    public DataComponentPatch asPatch() {
        DataComponentPatch.Builder out = DataComponentPatch.builder();
        for (TypedDataComponent<?> c : expected) out.set(c);
        return out.build();
    }

    private List<TypedDataComponent<?>> list() {
        return expected.stream().collect(Collectors.toList());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DataComponentPredicate p && list().equals(p.list());
    }

    @Override
    public int hashCode() {
        return list().hashCode();
    }

    @Override
    public String toString() {
        return list().toString();
    }

    public static final class Builder {
        private final DataComponentMap.Builder expected = DataComponentMap.builder();

        public <T> Builder expect(DataComponentType<T> type, T value) {
            expected.set(type, value);
            return this;
        }

        public DataComponentPredicate build() {
            DataComponentMap map = expected.build();
            return map.isEmpty() ? EMPTY : new DataComponentPredicate(map);
        }
    }
}
