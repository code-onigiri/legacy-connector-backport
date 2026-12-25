package dev.modding.legacyconnector.loader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The libraries {@link BundledLibraries} has to provide only on 1.20.1, and what the mods' own copies of its libraries do there. */
final class HostLibraryGroups {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final Set<Path> INSTALLED = new HashSet<>();
    private static final List<Path> EXTENDED = new ArrayList<>();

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
        EXTENDED.clear();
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

    /** The jars to look through for packages in several of them, with the parts of libraries that {@link #addTo} wrote. */
    static List<Path> withExtended(List<Path> translated) {
        List<Path> out = new ArrayList<>(translated);
        out.addAll(EXTENDED);
        return out;
    }

    /** A library whose package a mod adds classes to: that package goes into a jar of its own, to be merged with the mod's ({@link SplitPackageResolver}). */
    static void addTo(byte[] library, String file, Path libDir, String description, Map<String, String> carried, Map<String, Path> carriers, Set<Path> keep)
            throws IOException {
        Set<String> added = new TreeSet<>();
        for (var c : carried.entrySet()) if (onlyAdds(library, carriers.get(c.getValue()), c.getKey())) added.add(c.getKey());
        if (added.isEmpty()) return;
        Path rest = libDir.resolve(file.substring(0, file.length() - 4) + "-extended-" + Integer.toHexString(added.hashCode()) + ".jar");
        if (!Files.exists(rest)) writePackages(library, rest, added);
        keep.add(rest);
        EXTENDED.add(rest);
        LOG.info("Legacy Connector: {} only add classes of their own to {} packages {}; the library's classes are merged with them",
                new TreeSet<>(carried.values()), description, added);
    }

    /**
     * True when {@code carrier} has classes in the library's package {@code pkg}, but none of the library's: it carries no copy, it adds its own
     * (OpenComputers puts one class into {@code com/typesafe/config/impl} for package-private access). Leaving the package to it left the game
     * without the library's hundred classes.
     */
    static boolean onlyAdds(byte[] library, Path carrier, String pkg) throws IOException {
        if (carrier == null) return false;
        Set<String> theirs = new HashSet<>();
        try (ZipFile zip = new ZipFile(carrier.toFile())) {
            zip.stream().map(ZipEntry::getName).filter(n -> inPackage(n, pkg)).forEach(theirs::add);
        }
        boolean has = false;
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(library))) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                if (!inPackage(e.getName(), pkg)) continue;
                if (theirs.contains(e.getName())) return false;
                has = true;
            }
        }
        return has && !theirs.isEmpty();
    }

    private static boolean inPackage(String entry, String pkg) {
        return entry.endsWith(".class") && entry.lastIndexOf('/') == pkg.length() && entry.startsWith(pkg);
    }

    /** Writes the classes of {@code packages} only. */
    static void writePackages(byte[] jar, Path target, Set<String> packages) throws IOException {
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Manifest m = new Manifest();
        m.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        m.getMainAttributes().putValue("FMLModType", "GAMELIBRARY");
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar)); JarOutputStream out = new JarOutputStream(Files.newOutputStream(tmp), m)) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                String n = e.getName();
                if (packages.stream().noneMatch(p -> inPackage(n, p))) continue;
                ZipEntry z = new ZipEntry(n);
                z.setTime(0);
                out.putNextEntry(z);
                out.write(in.readAllBytes());
                out.closeEntry();
            }
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
