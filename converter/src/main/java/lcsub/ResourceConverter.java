package lcsub;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Copies the upstream resources in the form of Forge 1.20.1.
 *
 * <p>{@code paths.txt} of the rules folder: {@code regex => replacement} per line for the paths, a file whose path becomes {@code (nothing)} is left
 * out. {@code replace*.txt}: as {@link SourceConverter}'s, for the content of the text files. A file of the overlay folder comes instead of the one
 * with its path; in a language file its keys are added to the others.
 * The mixin configs name the classes that are there: one left out by the source rules goes, one of the port is added.
 */
public final class ResourceConverter {
    private static final Pattern MIXIN = Pattern.compile("(?m)^@Mixin\\((?s:(.*?))\\)\\s*(?=^)"), PACKAGE = Pattern.compile("\"package\"\\s*:\\s*\"([^\"]+)\""),
            NAME = Pattern.compile("\"([^\"]+)\""), CLASS = Pattern.compile("([A-Za-z_$][\\w.$]*)\\.class"), STRING = Pattern.compile("\"([a-z][\\w.$/]+)\"");

    /** resources-dir rules-dir overlay-dir out-dir [converted-source-root...] */
    public static void main(String[] args) throws IOException {
        Path source = Path.of(args[0]), rulesDir = Path.of(args[1]), overlay = Path.of(args[2]), out = Path.of(args[3]);
        List<SourceConverter.Rule> rules = SourceConverter.rules(rulesDir);
        List<String[]> paths = new ArrayList<>();
        for (String line : Files.readAllLines(rulesDir.resolve("paths.txt"))) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] p = line.split(" => ", 2);
            if (p.length != 2) throw new IOException("no ' => ' in: " + line);
            paths.add(p);
        }
        Map<String, byte[]> files = new TreeMap<>();
        int left = 0;
        for (Path file : files(source)) {
            String rel = path(paths, source.relativize(file).toString().replace('\\', '/'));
            if (rel == null) left++;
            else if (files.put(rel, convert(rules, rel, Files.readAllBytes(file))) != null) throw new IOException("two files for " + rel);
        }
        for (Path file : files(overlay)) {
            String rel = overlay.relativize(file).toString().replace('\\', '/');
            byte[] own = Files.readAllBytes(file);
            files.merge(rel, own, (theirs, x) -> rel.matches("assets/[^/]+/lang/.*\\.json") ? merge(theirs, own) : own);
        }
        if (args.length > 4) mixins(files, Arrays.stream(args).skip(4).map(Path::of).toList());
        for (var e : files.entrySet()) {
            Path to = out.resolve(e.getKey());
            if (Files.exists(to) && Arrays.equals(Files.readAllBytes(to), e.getValue())) continue;
            Files.createDirectories(to.getParent());
            Files.write(to, e.getValue());
        }
        for (Path p : files(out)) if (!files.containsKey(out.relativize(p).toString().replace('\\', '/'))) Files.delete(p);
        System.out.println(files.size() + " resources, " + left + " left out");
    }

    private static List<Path> files(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(Files::isRegularFile).sorted().toList();
        }
    }

    private static String path(List<String[]> rules, String path) {
        for (String[] r : rules) {
            Matcher m = Pattern.compile(r[0]).matcher(path);
            if (!m.find()) continue;
            if (r[1].equals("(nothing)")) return null;
            path = m.replaceAll(r[1]);
        }
        return path;
    }

    private static byte[] convert(List<SourceConverter.Rule> rules, String rel, byte[] data) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(data)).toString();
        } catch (CharacterCodingException e) {
            return data; // an image, a compressed table
        }
        if (text.indexOf('\0') >= 0) return data;
        return SourceConverter.apply(rules, rel, text.replace("\r\n", "\n"), false).getBytes(StandardCharsets.UTF_8);
    }

    /** Two flat JSON objects as one. */
    private static byte[] merge(byte[] theirs, byte[] own) {
        String a = new String(theirs, StandardCharsets.UTF_8).strip(), b = new String(own, StandardCharsets.UTF_8).strip();
        return (a.substring(0, a.length() - 1).stripTrailing() + ",\n" + b.substring(1).stripLeading() + "\n").getBytes(StandardCharsets.UTF_8);
    }

    private static void mixins(Map<String, byte[]> files, List<Path> sources) throws IOException {
        Map<String, Boolean> present = new HashMap<>(); // name -> whether it is about a class of the client
        for (Path root : sources) {
            for (Path p : files(root)) {
                String rel = root.relativize(p).toString().replace('\\', '/');
                if (!rel.contains("/mixin/") || !rel.endsWith(".java")) continue;
                String text = Files.readString(p);
                Matcher m = MIXIN.matcher(text);
                if (m.find()) present.put(rel.substring(0, rel.length() - 5).replace('/', '.'), client(m.group(1), text));
            }
        }
        Map<String, String> configs = new TreeMap<>();
        Set<String> listed = new HashSet<>();
        for (var e : files.entrySet()) {
            if (!e.getKey().endsWith(".mixins.json")) continue;
            String text = new String(e.getValue(), StandardCharsets.UTF_8);
            Matcher p = PACKAGE.matcher(text);
            if (!p.find()) throw new IOException(e.getKey() + ": no package");
            configs.put(e.getKey(), p.group(1));
            for (String side : List.of("mixins", "client", "server", "legacyconnector_guarded")) {
                List<String> names = names(text, side);
                if (names == null) continue;
                names.removeIf(n -> !present.containsKey(p.group(1) + "." + n));
                names.forEach(n -> listed.add(p.group(1) + "." + n));
                text = with(text, side, names);
            }
            e.setValue(text.getBytes(StandardCharsets.UTF_8));
        }
        Set<String> added = new TreeSet<>(present.keySet());
        added.removeAll(listed);
        for (String name : added) {
            String config = configs.entrySet().stream().filter(c -> name.startsWith(c.getValue() + "."))
                    .max(java.util.Comparator.comparingInt(c -> c.getValue().length())).orElseThrow(() -> new IllegalStateException("no config for " + name)).getKey();
            String text = new String(files.get(config), StandardCharsets.UTF_8), side = present.get(name) ? "client" : "mixins";
            List<String> names = names(text, side);
            names.add(name.substring(configs.get(config).length() + 1));
            files.put(config, with(text, side, names).getBytes(StandardCharsets.UTF_8));
        }
        System.out.println(present.size() + " mixins, " + added.size() + " of them not in a config of upstream: "
                + added.stream().map(n -> n.substring(n.lastIndexOf('.') + 1) + (present.get(n) ? " (client)" : "")).collect(Collectors.joining(", ")));
    }

    private static Matcher array(String text, String side) {
        return Pattern.compile("(\"" + side + "\"\\s*:\\s*\\[)([^\\]]*)\\]").matcher(text);
    }

    private static List<String> names(String text, String side) {
        Matcher m = array(text, side);
        if (!m.find()) return null;
        List<String> out = new ArrayList<>();
        for (Matcher n = NAME.matcher(m.group(2)); n.find();) out.add(n.group(1));
        return out;
    }

    private static String with(String text, String side, List<String> names) {
        return array(text, side).replaceFirst(r -> Matcher.quoteReplacement(r.group(1)
                + names.stream().map(n -> "\n    \"" + n + "\"").collect(Collectors.joining(",")) + "\n  ]"));
    }

    /** Whether a target of the mixin is a class only the client has. */
    private static boolean client(String targets, String source) {
        List<String> names = new ArrayList<>();
        for (Matcher m = CLASS.matcher(targets); m.find();) {
            String first = m.group(1).split("\\.")[0];
            Matcher i = Pattern.compile("(?m)^import ([\\w.]+\\." + Pattern.quote(first) + ");").matcher(source);
            names.add(i.find() ? i.group(1) : m.group(1));
        }
        for (Matcher m = STRING.matcher(targets); m.find();) names.add(m.group(1).replace('/', '.'));
        return names.stream().anyMatch(n -> n.startsWith("net.minecraft.client.") || n.startsWith("com.mojang.blaze3d.") || n.startsWith("net.minecraftforge.client."));
    }
}
