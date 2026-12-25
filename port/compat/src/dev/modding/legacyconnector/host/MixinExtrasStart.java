package dev.modding.legacyconnector.host;

/** Forge 1.20.1 has no MixinExtras of its own: the loader adds the library ({@code BundledLibraries}), and nobody else starts it. */
public final class MixinExtrasStart {
    private MixinExtrasStart() {
    }

    public static void run() {
        try {
            com.llamalad7.mixinextras.MixinExtrasBootstrap.init();
        } catch (LinkageError | RuntimeException e) {
            System.err.println("[LegacyConnector] MixinExtras did not start, the mixins that use it will not work: " + e);
        }
    }
}
