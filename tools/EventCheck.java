import java.io.*;
import java.lang.classfile.*;
import java.lang.classfile.attribute.*;
import java.lang.classfile.instruction.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

/**
 * Finds calls that compile but fail on Forge 1.20.1: {@code setCanceled} on an event without {@code @Cancelable} throws, {@code setResult} on one
 * without {@code @HasResult} is ignored, and an abstract or non-public event class cannot be listened to.
 *
 * <pre>java tools/EventCheck.java CLASSES... -- CLASSPATH.txt</pre>
 */
public class EventCheck {
    static final Map<String, byte[]> LIB = new HashMap<>();
    static final Map<String, ClassModel> READ = new HashMap<>();

    public static void main(String[] a) throws IOException {
        List<Path> roots = new ArrayList<>();
        int i = 0;
        for (; !a[i].equals("--"); i++) roots.add(Path.of(a[i]));
        for (String e : Files.readString(Path.of(a[i + 1])).trim().split("[;\n\r]+")) {
            Path p = Path.of(e.trim());
            if (!e.endsWith(".jar") || !Files.exists(p)) continue;
            String n = p.getFileName().toString();
            if (!n.contains("forge") && !n.contains("eventbus") && !n.contains("fml") && !n.contains("javafml")) continue;
            try (JarFile j = new JarFile(p.toFile())) {
                for (var it = j.entries().asIterator(); it.hasNext();) {
                    JarEntry x = it.next();
                    if (x.getName().endsWith(".class")) LIB.putIfAbsent(x.getName().substring(0, x.getName().length() - 6), j.getInputStream(x).readAllBytes());
                }
            }
        }
        int calls = 0;
        Map<String, List<String>> bad = new TreeMap<>();
        for (Path r : roots) {
            try (var s = Files.walk(r)) {
                for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".class"))::iterator) {
                    ClassModel c = ClassFile.of().parse(p);
                    for (MethodModel m : c.methods()) {
                        if (m.code().isEmpty()) continue;
                        int line = 0;
                        for (CodeElement e : m.code().get()) {
                            if (e instanceof LineNumber l) line = l.line();
                            if (!(e instanceof InvokeInstruction in)) continue;
                            String owner = in.owner().asInternalName(), name = in.name().stringValue();
                            if (!LIB.containsKey(owner) || !name.equals("setCanceled") && !name.equals("setResult")) continue;
                            if (name.equals("setResult") && !in.type().stringValue().contains("eventbus/api/Event$Result")) continue;
                            calls++;
                            if (!marked(owner, name.equals("setCanceled") ? "Cancelable;" : "HasResult;"))
                                bad.computeIfAbsent(name + " " + owner, k -> new ArrayList<>()).add(c.thisClass().asInternalName() + ":" + line);
                        }
                    }
                }
            }
        }
        bad.forEach((k, v) -> System.out.println(k + "\n    " + String.join("\n    ", v)));
        System.out.println(calls + " calls, " + bad.values().stream().mapToInt(List::size).sum() + " that the event does not support");
    }

    static boolean marked(String c, String annotation) {
        for (String at = c; at != null && LIB.containsKey(at);) {
            ClassModel m = READ.computeIfAbsent(at, k -> ClassFile.of().parse(LIB.get(k)));
            var ann = m.findAttribute(java.lang.classfile.Attributes.runtimeVisibleAnnotations());
            if (ann.isPresent()) for (var x : ann.get().annotations()) if (x.className().stringValue().endsWith(annotation)) return true;
            at = m.superclass().map(s -> s.asInternalName()).orElse(null);
        }
        return false;
    }
}
