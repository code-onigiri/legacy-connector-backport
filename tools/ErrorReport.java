import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

/** Groups the errors of a javac log: java ErrorReport.java javac.log source-root [top] */
public class ErrorReport {
    static final Pattern HEAD = Pattern.compile("^(.*\\.java):(\\d+): error: (.*)$");

    public static void main(String[] a) throws Exception {
        List<String> log = Files.readAllLines(Path.of(a[0]), java.nio.charset.Charset.forName(System.getProperty("log.charset", "UTF-8")));
        String root = Path.of(a[1]).toAbsolutePath().toString().replace('\\', '/');
        int top = a.length > 2 ? Integer.parseInt(a[2]) : 40;
        Map<String, Integer> kinds = new HashMap<>(), layers = new TreeMap<>(), symbols = new HashMap<>(), files = new HashMap<>();
        Map<String, Set<String>> layerFiles = new TreeMap<>(), symbolFiles = new HashMap<>();
        int total = 0;
        for (int i = 0; i < log.size(); i++) {
            Matcher m = HEAD.matcher(log.get(i));
            if (!m.find()) continue;
            total++;
            String file = m.group(1).replace('\\', '/').replace(root + "/", ""), msg = m.group(3);
            String symbol = null, location = null;
            for (int j = i + 1; j < Math.min(log.size(), i + 9) && !HEAD.matcher(log.get(j)).find(); j++) {
                String l = log.get(j).trim();
                if (l.startsWith("symbol:")) symbol = l.substring(7).trim();
                if (l.startsWith("location:")) location = l.substring(9).trim().replaceAll("^variable \\S+ of type ", "").replaceAll("<.*>", "");
            }
            String kind = msg.replaceAll("\\b[\\w.$]*[A-Z][\\w.$<>?,\\[\\]]*(\\([^)]*\\))?", "X").replaceAll("\\b\\w+\\([^)]*\\)", "m()").replaceAll("package \\S+", "package P");
            if (kind.length() > 90) kind = kind.substring(0, 90);
            kinds.merge(kind, 1, Integer::sum);
            String layer = layer(file);
            layers.merge(layer, 1, Integer::sum);
            layerFiles.computeIfAbsent(layer, k -> new HashSet<>()).add(file);
            files.merge(file, 1, Integer::sum);
            String s = symbol == null ? msg : symbol + (location == null ? "" : "  @ " + location);
            symbols.merge(s, 1, Integer::sum);
            symbolFiles.computeIfAbsent(s, k -> new HashSet<>()).add(file);
        }
        System.out.println("errors " + total + " in " + files.size() + " files");
        layers.forEach((k, v) -> System.out.printf("%7d errors %5d files  %s%n", v, layerFiles.get(k).size(), k));
        System.out.println("-- kinds");
        print(kinds, 25, null);
        System.out.println("-- symbols");
        print(symbols, top, symbolFiles);
        System.out.println("-- files");
        print(files, 15, null);
    }

    static String layer(String f) {
        if (f.startsWith("legacyconnector/")) return "shim:" + f.split("/")[1];
        String[] p = f.split("/");
        return p.length > 4 ? "runtime:" + p[3] : f;
    }

    static void print(Map<String, Integer> m, int n, Map<String, Set<String>> f) {
        m.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(n)
                .forEach(e -> System.out.printf("%7d%s  %s%n", e.getValue(), f == null ? "" : String.format(" /%4d files", f.get(e.getKey()).size()), e.getKey()));
    }
}
