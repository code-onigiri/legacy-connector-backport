package lcsub;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * The changes no rule can express, kept as one patch per file against the converted sources.
 *
 * <pre>
 * apply converted patched patches report   patched = converted + patches; rejected hunks stay next to the file as .rej and are listed
 * save  converted patched patches          writes the differences of the two trees back as patches
 * </pre>
 * A patch starts with the imports it adds and takes away ({@code # + import a.b.C;}), which are no lines to find ({@link Imports}). The rest is a
 * diff of the sources without their imports. Imports that nothing uses after the patch go by themselves.
 */
final class Patches {
    public static void main(String[] a) throws Exception {
        if (a[0].equals("apply")) System.exit(apply(Path.of(a[1]), Path.of(a[2]), Path.of(a[3]), Path.of(a[4])) == 0 ? 0 : 3);
        save(Path.of(a[1]), Path.of(a[2]), Path.of(a[3]));
    }

    private static List<String> files(Path root, String suffix) throws IOException {
        if (!Files.isDirectory(root)) return List.of();
        try (Stream<Path> s = Files.walk(root)) {
            return s.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(suffix)).map(p -> root.relativize(p).toString().replace('\\', '/')).sorted().toList();
        }
    }

    static int apply(Path converted, Path patched, Path patches, Path report) throws Exception {
        List<String> names = files(patches, ".patch"), missing = new ArrayList<>(), failed = new ArrayList<>();
        Set<String> sources = new TreeSet<>(files(converted, ".java")), changed = new java.util.HashSet<>();
        for (String n : names) changed.add(n.substring(0, n.length() - 6));
        Map<String, Set<String>> imports = new ConcurrentHashMap<>();
        for (String old : files(patched, "")) if (!sources.contains(old)) Files.deleteIfExists(patched.resolve(old));
        sources.parallelStream().forEach(f -> {
            try {
                byte[] text = Files.readAllBytes(converted.resolve(f));
                if (changed.contains(f)) {
                    Imports split = Imports.of(new String(text, StandardCharsets.UTF_8));
                    imports.put(f, split.names());
                    text = split.body().getBytes(StandardCharsets.UTF_8);
                }
                Path to = patched.resolve(f);
                if (Files.exists(to) && java.util.Arrays.equals(Files.readAllBytes(to), text)) return;
                Files.createDirectories(to.getParent());
                Files.write(to, text);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        StringBuilder all = new StringBuilder();
        for (String n : names) {
            String target = n.substring(0, n.length() - 6);
            if (!sources.contains(target)) {
                missing.add(target);
                continue;
            }
            String patch = Files.readString(patches.resolve(n));
            for (String line : patch.lines().takeWhile(l -> l.startsWith("# ")).toList()) {
                String name = line.substring("# + import ".length(), line.length() - 1);
                if (line.charAt(2) == '+') imports.get(target).add(name);
                else imports.get(target).remove(name);
            }
            all.append(patch.substring(Math.max(0, patch.indexOf("diff --git "))));
        }
        Path joined = Files.createTempFile("lcsub", ".patch");
        Files.writeString(joined, all);
        Path log = Files.createTempFile("lcsub", ".log");
        if (!all.isEmpty()) {
            int exit = new ProcessBuilder("git", "apply", "--reject", "--whitespace=nowarn", "-C1", "--directory=" + patched.toString().replace('\\', '/'), joined.toString())
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start().waitFor();
            // 1 is a rejected hunk; anything above means that git gave up and applied nothing
            if (exit > 1) throw new IOException("git apply failed: " + Files.readString(log).lines().filter(l -> l.startsWith("error") || l.startsWith("fatal")).toList());
        }
        for (var e : imports.entrySet()) {
            Path file = patched.resolve(e.getKey());
            Files.writeString(file, Imports.join(e.getValue(), Files.readString(file)));
        }
        int hunks = 0;
        for (String rej : files(patched, ".rej")) {
            long n = Files.readAllLines(patched.resolve(rej)).stream().filter(l -> l.startsWith("@@")).count();
            hunks += n;
            failed.add(n + "\t" + rej.substring(0, rej.length() - 4));
        }
        Files.createDirectories(report);
        Files.write(report.resolve("patches-missing-target.txt"), missing);
        Files.write(report.resolve("patches-rejected.txt"), failed);
        System.out.println("patches: " + names.size() + " files, " + missing.size() + " without a target, " + hunks + " rejected hunks in " + failed.size() + " files");
        Files.delete(joined);
        Files.delete(log);
        return missing.size() + failed.size();
    }

    static void save(Path converted, Path patched, Path patches) throws Exception {
        Path temp = Files.createTempDirectory("lcsub");
        Map<String, List<String>> imports = new TreeMap<>();
        for (String f : files(converted, ".java")) {
            if (!Files.exists(patched.resolve(f)) || Files.mismatch(converted.resolve(f), patched.resolve(f)) < 0) continue;
            Imports from = Imports.of(Files.readString(converted.resolve(f)).replace("\r\n", "\n")), to = Imports.of(Files.readString(patched.resolve(f)).replace("\r\n", "\n"));
            List<String> lines = new ArrayList<>();
            for (String n : to.names()) if (!from.names().contains(n) && Imports.used(n, to.body())) lines.add("# + import " + n + ";");
            for (String n : from.names()) if (!to.names().contains(n) && Imports.used(n, to.body())) lines.add("# - import " + n + ";");
            if (lines.isEmpty() && from.body().equals(to.body())) continue;
            imports.put(f, lines);
            for (var side : Map.of("a", from, "b", to).entrySet()) {
                Path out = temp.resolve(side.getKey()).resolve(f);
                Files.createDirectories(out.getParent());
                Files.writeString(out, side.getValue().body());
            }
        }
        for (String old : files(patches, ".patch")) Files.delete(patches.resolve(old));
        Path diff = temp.resolve("diff");
        if (!imports.isEmpty()) new ProcessBuilder("git", "-c", "core.quotepath=off", "-c", "core.autocrlf=false", "diff", "--no-index", "--no-color", "--no-prefix",
                "--diff-algorithm=histogram", "a", "b").directory(temp.toFile()).redirectOutput(diff.toFile()).redirectError(ProcessBuilder.Redirect.DISCARD).start().waitFor();
        // an empty context line is a single space and has to stay, so only the end of the last line goes
        Map<String, List<String>> bodies = new TreeMap<>();
        List<String> block = null;
        for (String line : imports.isEmpty() ? List.<String>of() : Files.readString(diff).lines().toList()) {
            if (line.startsWith("diff --git a/")) bodies.put(line.substring(line.lastIndexOf(" b/") + 3), block = new ArrayList<>());
            if (!line.startsWith("index ")) block.add(line);
        }
        for (var e : imports.entrySet()) {
            List<String> lines = new ArrayList<>(e.getValue());
            lines.addAll(bodies.getOrDefault(e.getKey(), List.of()));
            Path p = patches.resolve(e.getKey() + ".patch");
            Files.createDirectories(p.getParent());
            Files.writeString(p, String.join("\n", lines) + "\n");
        }
        try (Stream<Path> s = Files.walk(temp)) {
            for (Path p : s.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
        }
        System.out.println("saved " + imports.size() + " patches");
    }
}
