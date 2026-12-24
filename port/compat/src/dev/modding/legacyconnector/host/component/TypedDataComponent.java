package dev.modding.legacyconnector.host.component;

public record TypedDataComponent<T>(DataComponentType<T> type, T value) {
    @SuppressWarnings("unchecked")
    public static <T> TypedDataComponent<T> createUnchecked(DataComponentType<T> type, Object value) {
        return new TypedDataComponent<>(type, (T) value);
    }

    @Override
    public String toString() {
        return type + "=>" + value;
    }
}
