package lcsub;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The changes no rule can express, kept as one patch per file against the converted sources.
 *
 * <pre>
 * apply converted patched patches report   patched = converted + patches; rejected hunks stay next to the file as .rej and are listed
 * save  converted patched patches          writes the differences of the two trees back as patches
 * </pre>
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
        Set<String> sources = new TreeSet<>(files(converted, ".java"));
        for (String old : files(patched, "")) if (!sources.contains(old)) Files.deleteIfExists(patched.resolve(old));
        sources.parallelStream().forEach(f -> {
            try {
                byte[] text = Files.readAllBytes(converted.resolve(f));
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
            if (sources.contains(target)) all.append(Files.readString(patches.resolve(n)));
            else missing.add(target);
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
        Path out = Files.createTempFile("lcsub", ".patch");
        new ProcessBuilder("git", "-c", "core.quotepath=off", "diff", "--no-index", "--no-color", "--diff-algorithm=histogram", "--src-prefix=a/", "--dst-prefix=b/",
                converted.toString().replace('\\', '/'), patched.toString().replace('\\', '/')).redirectOutput(out.toFile())
                .redirectError(ProcessBuilder.Redirect.DISCARD).start().waitFor();
        String from = converted.toString().replace('\\', '/') + "/", to = patched.toString().replace('\\', '/') + "/";
        for (String old : files(patches, ".patch")) Files.delete(patches.resolve(old));
        List<String> block = new ArrayList<>();
        int n = 0;
        // an empty context line is a single space and has to stay, so only the end of the last line goes
        List<String> lines = new ArrayList<>(Files.readString(out).lines().toList());
        lines.add("diff --git ");
        for (String line : lines) {
            if (line.startsWith("diff --git ") && !block.isEmpty()) {
                String target = block.stream().filter(l -> l.startsWith("+++ b/")).map(l -> l.substring(6 + to.length())).findFirst().orElse(null);
                boolean both = block.stream().anyMatch(l -> l.startsWith("--- a/"));
                if (target != null && both && target.endsWith(".java")) {
                    Path p = patches.resolve(target + ".patch");
                    Files.createDirectories(p.getParent());
                    Files.writeString(p, block.stream().filter(l -> !l.startsWith("index ")).map(l -> l.startsWith("@@") || l.startsWith("+") && !l.startsWith("+++ b/")
                            || l.startsWith("-") && !l.startsWith("--- a/") || l.startsWith(" ") ? l : l.replace("a/" + from, "a/").replace("b/" + to, "b/"))
                            .collect(Collectors.joining("\n")) + "\n");
                    n++;
                }
                block.clear();
            }
            block.add(line);
        }
        Files.delete(out);
        System.out.println("saved " + n + " patches");
    }
}
