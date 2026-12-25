package lcsub;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Writes the table the runtime looks members of Minecraft up in when they have their SRG names: {@code F|M owner mojang-name srg-name}.
 * It has the members whose name is a string somewhere in the sources, which is all a source can ask for by name.
 */
public final class SrgTable {
    private static final Pattern NAME = Pattern.compile("\"([A-Za-z_$][\\w$]*)[\"(]");

    /** mojang-to-srg.tsrg out-file source-root... */
    public static void main(String[] args) throws IOException {
        Set<String> asked = ConcurrentHashMap.newKeySet();
        for (int i = 2; i < args.length; i++) {
            List<Path> files;
            try (Stream<Path> s = Files.walk(Path.of(args[i]))) {
                files = s.filter(p -> p.toString().endsWith(".java")).toList();
            }
            files.parallelStream().forEach(p -> {
                try {
                    for (Matcher m = NAME.matcher(Files.readString(p)); m.find();) asked.add(m.group(1));
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
        }
        Set<String> out = new TreeSet<>();
        String owner = null;
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            if (line.startsWith("tsrg2") || line.startsWith("\t\t")) continue;
            String[] p = line.strip().split(" ");
            if (!line.startsWith("\t")) {
                owner = p[0].replace('/', '.');
            } else if (asked.contains(p[0]) && !p[0].equals(p[p.length - 1])) {
                out.add((p.length == 2 ? "F\t" : "M\t") + owner + "\t" + p[0] + "\t" + p[p.length - 1]);
            }
        }
        Path file = Path.of(args[1]);
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.write(file, new ArrayList<>(out));
        System.out.println(out.size() + " members with an SRG name for " + asked.size() + " strings");
    }
}
