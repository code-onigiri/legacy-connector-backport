package dev.modding.legacyconnector.loader.host;

/** What a transformer of 1.21.1 says it changes; here its targets say so. */
public final class TargetType<T> {
    public static final TargetType<org.objectweb.asm.tree.ClassNode> CLASS = new TargetType<>();

    private TargetType() {
    }
}
