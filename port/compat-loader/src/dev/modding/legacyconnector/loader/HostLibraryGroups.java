package dev.modding.legacyconnector.loader;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The libraries {@link BundledLibraries} has to provide only on 1.20.1. */
final class HostLibraryGroups {
    private static final Set<Path> INSTALLED = new HashSet<>();

    private HostLibraryGroups() {
    }

    static List<BundledLibraries.Group> with(BundledLibraries.Group... upstream) {
        List<BundledLibraries.Group> out = new ArrayList<>(List.of(
                new BundledLibraries.Group("jvmdg", "JVM Downgrader API", List.of("jvmdowngrader-java-api-"), List.of("xyz/wagyourtail/jvmdg/"), false, true),
                // Forge 1.20.1 does not bundle MixinExtras; provided unless another mod already ships it
                new BundledLibraries.Group("mixinextras", "MixinExtras", List.of("mixinextras-"), List.of("com/llamalad7/mixinextras/"), true, true),
                // Part of Java up to 10: GT New Horizons' core mod, Enhanced Loot Bags and Too Much Loot read their XML configs with it. The patterns
                // leave out javax.xml.bind.DatatypeConverter and HexBinaryAdapter, which LegacyRemapper replaces.
                new BundledLibraries.Group("jaxb", "JAXB (javax.xml.bind, part of Java 8)", List.of("jakarta.xml.bind-api-", "jaxb-impl-"),
                        List.of("javax/xml/bind/JAXB", "javax/xml/bind/annotation/Xml", "com/sun/xml/bind/"), false, true)));
        out.addAll(List.of(upstream));
        return List.copyOf(out);
    }

    /** Remembers all legacy jars, the skipped ones too: a jar that is not loaded provides nothing (UniMixins carries MixinExtras). */
    static Path begin(Path cacheDir, Collection<LegacyJar> installed) {
        INSTALLED.clear();
        for (LegacyJar j : installed) {
            INSTALLED.add(j.path.toAbsolutePath().normalize());
            INSTALLED.add(j.existing().toAbsolutePath().normalize());
        }
        return cacheDir;
    }

    static boolean isLegacy(Path jar) {
        return INSTALLED.contains(jar.toAbsolutePath().normalize());
    }

    /**
     * The module descriptors of JAXB, so that it is an automatic module: they name the module of their javax.activation, and a pack whose activation
     * comes from a jar with another module name would not start.
     */
    static boolean leavesOut(Path library, String entry) {
        String file = library.getFileName().toString();
        return entry.endsWith("module-info.class") && (file.startsWith("jakarta.xml.bind-api-") || file.startsWith("jaxb-impl-"));
    }
}
