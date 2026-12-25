import java.io.IOException;
import java.lang.classfile.*;
import java.lang.classfile.attribute.InnerClassInfo;
import java.lang.classfile.attribute.InnerClassesAttribute;
import java.lang.reflect.AccessFlag;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;

/**
 * Widen.java JAR LIST OUT: writes copies of the listed classes with the listed members public. For compiling only, in front of the jar.
 * A line that starts with ? may name a class or members the jar does not have.
 */
public final class Widen {
    public static void main(String[] a) throws IOException {
        Map<String, Set<String>> wanted = new LinkedHashMap<>();
        Set<String> optional = new HashSet<>();
        for (String l : Files.readAllLines(Path.of(a[1]))) {
            if (l.isBlank() || l.startsWith("#")) continue;
            boolean maybe = l.startsWith("?");
            String[] w = l.substring(maybe ? 1 : 0).trim().split("\\s+");
            if (maybe) optional.add(w[0].replace('.', '/'));
            wanted.computeIfAbsent(w[0].replace('.', '/'), k -> new LinkedHashSet<>()).addAll(Arrays.stream(w).skip(1).map(m -> m.replaceAll("\\(.*", "")).toList());
        }
        Path out = Path.of(a[2]);
        // a nested class is named in the attribute of every class that uses it; javac reads the one of the outer class and of the class itself
        Set<String> all = new LinkedHashSet<>(wanted.keySet());
        for (String c : wanted.keySet()) for (int i = c.lastIndexOf('$'); i > 0; i = c.lastIndexOf('$', i - 1)) all.add(c.substring(0, i));
        try (ZipFile jar = new ZipFile(a[0])) {
            for (String c : all) {
                var e = jar.getEntry(c + ".class");
                if (e == null && optional.contains(c)) continue;
                if (e == null) throw new IOException("no class " + c);
                Set<String> members = wanted.getOrDefault(c, Set.of());
                boolean open = members.contains("+f");
                Set<String> left = new HashSet<>(members);
                left.removeAll(Set.of("*", "+f"));
                ClassModel m = ClassFile.of().parse(jar.getInputStream(e).readAllBytes());
                byte[] b = ClassFile.of().transformClass(m, (cb, x) -> {
                    if (x instanceof AccessFlags f && members.contains("*")) {
                        cb.withFlags(wide(f.flagsMask(), open));
                    } else if (x instanceof FieldModel f && members.contains(f.fieldName().stringValue())) {
                        left.remove(f.fieldName().stringValue());
                        cb.transformField(f, (fb, y) -> { if (y instanceof AccessFlags g) fb.withFlags(wide(g.flagsMask(), open)); else fb.with(y); });
                    } else if (x instanceof MethodModel f && members.contains(f.methodName().stringValue())) {
                        left.remove(f.methodName().stringValue());
                        cb.transformMethod(f, (fb, y) -> { if (y instanceof AccessFlags g) fb.withFlags(wide(g.flagsMask(), open)); else fb.with(y); });
                    } else if (x instanceof InnerClassesAttribute t) {
                        cb.with(InnerClassesAttribute.of(t.classes().stream().map(i -> wanted.getOrDefault(i.innerClass().asInternalName(), Set.of()).contains("*")
                                ? InnerClassInfo.of(i.innerClass(), i.outerClass(), i.innerName(), wide(i.flagsMask(), wanted.get(i.innerClass().asInternalName()).contains("+f"))) : i).toList()));
                    } else {
                        cb.with(x);
                    }
                });
                if (!left.isEmpty() && !optional.contains(c)) throw new IOException("no member " + left + " in " + c);
                Path to = out.resolve(c + ".class");
                Files.createDirectories(to.getParent());
                Files.write(to, b);
            }
        }
        System.out.println("widened " + all.size() + " classes");
    }

    private static int wide(int flags, boolean open) {
        int f = flags & ~(ClassFile.ACC_PRIVATE | ClassFile.ACC_PROTECTED) | ClassFile.ACC_PUBLIC;
        return open ? f & ~ClassFile.ACC_FINAL : f;
    }
}
