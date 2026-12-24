import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Compares two outputs of ComponentProbe line by line and counts the differences by kind: java ProbeDiff.java 1.21.1.txt 1.20.1.txt [examples] */
public class ProbeDiff {
    public static void main(String[] a) throws Exception {
        Map<String, String> want = read(a[0]), have = read(a[1]);
        int examples = a.length > 2 ? Integer.parseInt(a[2]) : 3, same = 0, only = 0;
        Map<String, Integer> kinds = new TreeMap<>();
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> e : want.entrySet()) {
            String other = have.remove(e.getKey());
            // an item of a later version
            if (other == null && e.getKey().startsWith("default ")) {
                only++;
                continue;
            }
            if (e.getValue().equals(other)) {
                same++;
                continue;
            }
            String kind = e.getKey().startsWith("default ") ? "default" : e.getKey().startsWith("step ") ? "step" : e.getKey().replaceAll("^\\S+ (\\w+) \\d+( .*)?$", "$1$2");
            if (kinds.merge(kind, 1, Integer::sum) <= examples) out.append(e.getKey()).append("\n  1.21.1 ").append(e.getValue()).append("\n  1.20.1 ").append(other).append('\n');
        }
        System.out.print(out);
        System.out.println(same + " the same, " + kinds.values().stream().mapToInt(i -> i).sum() + " differ, " + only + " items of 1.21.1 only, " + have.size() + " answers of 1.20.1 only");
        if (!kinds.isEmpty()) System.out.println(kinds);
    }

    private static Map<String, String> read(String file) throws Exception {
        Map<String, String> out = new LinkedHashMap<>();
        for (String l : Files.readAllLines(Path.of(file))) {
            int at = l.indexOf(" = ");
            if (at > 0) out.merge(l.substring(0, at), l.substring(at + 3), (x, y) -> x + "\n" + y);
        }
        return out;
    }
}
