package dev.modding.legacyconnector.host;

/** In place of Mixin's {@code Args}: its {@code ModifyArgs} makes a class of its own while the game runs, which Forge 1.20.1's module of the game refuses. */
public final class Args {
    private final Object[] values;

    public Args(Object... values) {
        this.values = values;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(int index) {
        return (T) values[index];
    }

    public <T> void set(int index, T value) {
        values[index] = value;
    }
}
