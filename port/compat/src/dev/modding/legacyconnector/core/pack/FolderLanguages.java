package dev.modding.legacyconnector.core.pack;

import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The translations in the folders of a {@link GameResourcesFolderPack} whose names are no namespace today. In 1.7.10 any folder name was a resource
 * domain, and the language files of all domains were read: GT New Horizons has most of its translations in folders like
 * {@code Amun-Ra[amunra]/lang/ja_JP.lang}. They are served as one file for each language, in a namespace of the layer.
 */
public final class FolderLanguages {
    public static final String NAMESPACE = "legacyconnector_folder_lang";

    /** Path of the served file -> the files it is made of; a later one overrides an earlier one. */
    private final Map<String, List<Path>> files = new LinkedHashMap<>();

    FolderLanguages(Path root) {
        for (String domain : domains(root)) {
            if (ResourceLocation.isValidNamespace(domain.toLowerCase(Locale.ROOT))) continue;
            for (Path file : languages(root.resolve(domain))) {
                String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                files.computeIfAbsent("lang/" + name.substring(0, name.length() - ".lang".length()) + ".json", k -> new ArrayList<>()).add(file);
            }
        }
    }

    boolean isEmpty() {
        return files.isEmpty();
    }

    Set<String> paths() {
        return files.keySet();
    }

    IoSupplier<InputStream> open(String path) {
        List<Path> sources = files.get(path);
        return sources == null ? null : () -> {
            Map<String, String> entries = new LinkedHashMap<>();
            for (Path file : sources) entries.putAll(read(file));
            JsonObject json = new JsonObject();
            entries.forEach(json::addProperty);
            return new ByteArrayInputStream(json.toString().getBytes(StandardCharsets.UTF_8));
        };
    }

    /** The {@code key=value} lines of a 1.7.10 language file. */
    static Map<String, String> read(Path file) throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8); // a broken character does not cost the whole file, as in 1.7.10
        for (String line : (text.startsWith("\uFEFF") ? text.substring(1) : text).split("\r?\n")) {
            int eq = line.indexOf('=');
            if (eq > 0 && line.charAt(0) != '#') entries.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return entries;
    }

    /**
     * The English translations of these folders. 1.7.10 had read all languages before it constructed the mods, and a mod may ask then whether a text is
     * a translation key (Custom Main Menu does when it reads its configuration); the game reads them later now.
     */
    public static void readEarly(Path game) {
        for (String folder : new String[] {"resources", "config/txloader/load", "config/txloader/forceload"}) {
            Path root = game.resolve(folder);
            for (String domain : domains(root)) {
                for (Path file : languages(root.resolve(domain))) {
                    if (!file.getFileName().toString().equalsIgnoreCase("en_US.lang")) continue;
                    try {
                        read(file).forEach((k, v) -> GeneratedTranslations.putBundled("en_US", k, v));
                    } catch (IOException ignored) {
                        // an unreadable file adds nothing
                    }
                }
            }
        }
    }

    /**
     * The namespaces in the order in which the packs, lowest first, bring them in. 1.7.10 read the languages of the domains in this order, so the
     * translations of a domain only a later pack has override those of the mods; the game's own order is that of a hash map.
     */
    public static Set<String> inPackOrder(ResourceManager resources, Set<String> namespaces) {
        return inOrder(resources.listPacks().map(p -> p.getNamespaces(PackType.CLIENT_RESOURCES)), namespaces);
    }

    static Set<String> inOrder(Stream<Set<String>> packs, Set<String> namespaces) {
        Set<String> ordered = new LinkedHashSet<>();
        packs.forEach(ordered::addAll);
        ordered.retainAll(namespaces);
        ordered.addAll(namespaces);
        return ordered;
    }

    /** The folder names, in the order of the hash set TX Loader gave them to the game in. */
    private static Set<String> domains(Path root) {
        Set<String> names = new HashSet<>();
        if (!Files.isDirectory(root)) return names;
        try (Stream<Path> dirs = Files.list(root)) {
            dirs.filter(Files::isDirectory).forEach(d -> names.add(d.getFileName().toString()));
        } catch (IOException ignored) {
            // an unreadable folder offers nothing
        }
        return names;
    }

    private static List<Path> languages(Path domain) {
        Path lang = domain.resolve("lang");
        if (!Files.isDirectory(lang)) return List.of();
        try (Stream<Path> found = Files.list(lang)) {
            return found.filter(f -> f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".lang") && Files.isRegularFile(f)).toList();
        } catch (IOException ignored) {
            return List.of();
        }
    }
}
