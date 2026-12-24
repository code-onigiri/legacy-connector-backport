package lcsub;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Copies the unmodified upstream sources and rewrites them for Forge 1.20.1.
 *
 * <p>{@code exclude.txt}: one regex per line, matched against the converted relative path.
 * {@code replace*.txt}: {@code regex => replacement} per line, applied in file-name and line order; a line {@code @path regex}
 * limits the lines below it to matching files, {@code @path} alone lifts the limit.
 */
public final class SourceConverter {
    private record Rule(Pattern path, String literal, Pattern regex, String replacement) {
    }

    public static void main(String[] args) throws IOException {
        convert(Path.of(args[0]), Path.of(args[1]), Path.of(args[2]), args.length > 3 ? Path.of(args[3]) : null);
    }

    /** Replaces the content of {@code out}; a file in {@code overrides} stands in for the converted one of the same path. */
    public static void convert(Path source, Path rulesDir, Path out, Path overrides) throws IOException {
        List<Pattern> excludes = new ArrayList<>();
        for (String line : lines(rulesDir.resolve("exclude.txt"))) excludes.add(Pattern.compile(line));
        List<Rule> rules = rules(rulesDir);

        Set<Path> written = new HashSet<>();
        int[] excluded = {0};
        List<Path> files;
        try (Stream<Path> s = Files.walk(source)) {
            files = s.filter(p -> p.toString().endsWith(".java")).toList();
        }
        Files.createDirectories(out);
        List<Path> targets = files.parallelStream().map(file -> {
            try {
                String rel = apply(rules, "", source.relativize(file).toString().replace('\\', '/'), true);
                for (Pattern p : excludes) {
                    if (p.matcher(rel).find()) {
                        synchronized (excluded) {
                            excluded[0]++;
                        }
                        return null;
                    }
                }
                Path target = out.resolve(rel);
                Path override = overrides == null ? null : overrides.resolve(rel);
                write(target, override != null && Files.exists(override) ? Files.readString(override)
                        : apply(rules, rel, Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n"), false));
                return target;
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }).filter(java.util.Objects::nonNull).toList();
        written.addAll(targets);
        try (Stream<Path> s = Files.walk(out)) {
            for (Path p : s.filter(Files::isRegularFile).toList()) if (!written.contains(p)) Files.delete(p);
        }
        System.out.println("converted " + written.size() + " files, excluded " + excluded[0]);
    }

    /** Unchanged files keep their timestamps, so an incremental compile sees only what a rule changed. */
    private static void write(Path target, String text) throws IOException {
        if (Files.exists(target) && Files.readString(target).equals(text)) return;
        Files.createDirectories(target.getParent());
        Files.writeString(target, text);
    }

    private static String apply(List<Rule> rules, String rel, String text, boolean isPath) {
        for (Rule r : rules) {
            if (r.path != null && (isPath || !r.path.matcher(rel).find())) continue;
            if (isPath) {
                if (r.literal != null) text = text.replace(r.literal.replace('.', '/'), r.replacement.replace('.', '/'));
            } else if (r.literal != null) {
                text = text.replace(r.literal, r.replacement);
            } else {
                text = r.regex.matcher(text).replaceAll(r.replacement);
            }
        }
        return text;
    }

    private static List<Rule> rules(Path dir) throws IOException {
        List<Rule> rules = new ArrayList<>();
        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) {
            files = s.filter(p -> p.getFileName().toString().startsWith("replace")).sorted().toList();
        }
        for (Path f : files) {
            Pattern path = null;
            for (String line : lines(f)) {
                if (line.startsWith("@path")) {
                    String p = line.substring(5).trim();
                    path = p.isEmpty() ? null : Pattern.compile(p);
                    continue;
                }
                int i = line.indexOf(" => ");
                if (i < 0) throw new IOException(f + ": no ' => ' in: " + line);
                String from = line.substring(0, i), to = line.substring(i + 4);
                if (to.equals("(nothing)")) to = "";
                // "= a.b.C => x.y.C" is literal and also rewrites the slash form of the name
                if (from.startsWith("= ")) {
                    from = from.substring(2);
                    rules.add(new Rule(path, from, null, to));
                    if (from.indexOf('.') >= 0) rules.add(new Rule(path, from.replace('.', '/'), null, to.replace('.', '/')));
                } else {
                    rules.add(new Rule(path, null, Pattern.compile(from, Pattern.MULTILINE), to));
                }
            }
        }
        return rules;
    }

    private static List<String> lines(Path file) throws IOException {
        List<String> out = new ArrayList<>();
        for (String line : Files.readAllLines(file)) if (!line.isBlank() && !line.startsWith("#")) out.add(line);
        return out;
    }
}
