package dev.modding.legacyconnector.host.component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** An item's components with the changes of a stack, apart from any stack. */
public final class PatchedDataComponentMap implements DataComponentMap {
    private final DataComponentMap base;
    private final Map<DataComponentType<?>, Optional<?>> changes = new LinkedHashMap<>();

    public PatchedDataComponentMap(DataComponentMap base) {
        this.base = base;
    }

    public static PatchedDataComponentMap fromPatch(DataComponentMap base, DataComponentPatch patch) {
        PatchedDataComponentMap out = new PatchedDataComponentMap(base);
        out.applyPatch(patch);
        return out;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(DataComponentType<? extends T> type) {
        Optional<?> own = changes.get(type);
        return own != null ? (T) own.orElse(null) : base.get(type);
    }

    private void change(DataComponentType<?> type, Optional<?> value) {
        if (value.equals(Optional.ofNullable(base.get(type)))) changes.remove(type);
        else changes.put(type, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T set(DataComponentType<? super T> type, T value) {
        T old = (T) get(type);
        change(type, Optional.ofNullable(value));
        return old;
    }

    public <T> T remove(DataComponentType<? extends T> type) {
        T old = get(type);
        change(type, Optional.empty());
        return old;
    }

    public void applyPatch(DataComponentPatch patch) {
        for (Map.Entry<DataComponentType<?>, Optional<?>> e : patch.entrySet()) change(e.getKey(), e.getValue());
    }

    @Override
    public Set<DataComponentType<?>> keySet() {
        Set<DataComponentType<?>> out = new LinkedHashSet<>(base.keySet());
        changes.forEach((type, value) -> {
            if (value.isPresent()) out.add(type);
            else out.remove(type);
        });
        return out;
    }

    public boolean isPatchEmpty() {
        return changes.isEmpty();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public DataComponentPatch asPatch() {
        DataComponentPatch.Builder out = DataComponentPatch.builder();
        changes.forEach((type, value) -> {
            if (value.isPresent()) out.set((DataComponentType) type, value.get());
            else out.remove(type);
        });
        return out.build();
    }

    public PatchedDataComponentMap copy() {
        PatchedDataComponentMap out = new PatchedDataComponentMap(base);
        out.changes.putAll(changes);
        return out;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PatchedDataComponentMap m && base.equals(m.base) && changes.equals(m.changes);
    }

    @Override
    public int hashCode() {
        return 31 * base.hashCode() + changes.hashCode();
    }

    @Override
    public String toString() {
        return stream().toList().toString();
    }
}
