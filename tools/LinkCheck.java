import java.io.IOException;
import java.lang.classfile.*;
import java.lang.classfile.constantpool.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * LinkCheck.java MOD_JAR JAR...: looks up the classes, methods and fields of the game and of Forge that the classes in the mod's jar use in the given
 * jars of another Forge version (SRG names). Prints what that version does not have, with the classes that use it.
 */
public final class LinkCheck {
    private static final Map<String, ClassModel> CLASSES = new HashMap<>();
    private static final Set<String> KNOWN = new HashSet<>();

    public static void main(String[] a) throws IOException {
        Map<String, ClassModel> own = new LinkedHashMap<>();
        read(Path.of(a[0]), own);
        for (int i = a.length - 1; i > 0; i--) read(Path.of(a[i]), CLASSES);
        KNOWN.addAll(CLASSES.keySet());
        CLASSES.putAll(own);
        Map<String, Set<String>> missing = new TreeMap<>();
        for (var e : own.entrySet()) {
            ConstantPool pool = e.getValue().constantPool();
            for (PoolEntry p : pool) {
                String what = null;
                if (p instanceof ClassEntry c && !c.asInternalName().startsWith("[") && game(c.asInternalName()) && !CLASSES.containsKey(c.asInternalName())) what = c.asInternalName();
                else if (p instanceof MemberRefEntry m && game(m.owner().asInternalName())) {
                    String owner = m.owner().asInternalName(), name = m.name().stringValue(), type = m.type().stringValue();
                    if (KNOWN.contains(owner) && !has(owner, name, type, p instanceof FieldRefEntry)) what = owner + "." + name + type;
                }
                if (what != null) missing.computeIfAbsent(what, k -> new TreeSet<>()).add(e.getKey());
            }
        }
        for (var e : missing.entrySet()) System.out.println(e.getKey() + "  <- " + e.getValue().size() + " " + e.getValue().stream().limit(3).toList());
        System.out.println(own.size() + " classes, " + missing.size() + " missing");
    }

    private static boolean game(String owner) {
        return owner.startsWith("net/minecraft/") || owner.startsWith("net/minecraftforge/") || owner.startsWith("com/mojang/blaze3d/");
    }

    /** Unknown super types count as having it. */
    private static boolean has(String owner, String name, String type, boolean field) {
        if (owner.startsWith("java/")) {
            try {
                for (Class<?> k = Class.forName(owner.replace('/', '.')); k != null; k = k.getSuperclass()) {
                    for (var m : k.getDeclaredMethods()) if (m.getName().equals(name)) return true;
                    for (Class<?> i : k.getInterfaces()) if (has(i.getName().replace('.', '/'), name, type, field)) return true;
                    if (k.isInterface() && has("java/lang/Object", name, type, field)) return true;
                }
            } catch (ClassNotFoundException e) {
                return true;
            }
            return false;
        }
        ClassModel c = CLASSES.get(owner);
        if (c == null) return true;
        if (field ? c.fields().stream().anyMatch(f -> f.fieldName().equalsString(name) && f.fieldType().equalsString(type))
                : c.methods().stream().anyMatch(m -> m.methodName().equalsString(name) && m.methodType().equalsString(type))) return true;
        if (c.superclass().isPresent() && has(c.superclass().get().asInternalName(), name, type, field)) return true;
        for (ClassEntry i : c.interfaces()) if (has(i.asInternalName(), name, type, field)) return true;
        return false;
    }

    private static void read(Path jar, Map<String, ClassModel> into) throws IOException {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            for (var it = z.entries().asIterator(); it.hasNext(); ) {
                ZipEntry e = it.next();
                if (!e.getName().endsWith(".class") || e.getName().contains("META-INF/versions/")) continue;
                ClassModel m = ClassFile.of().parse(z.getInputStream(e).readAllBytes());
                into.put(m.thisClass().asInternalName(), m);
            }
        }
    }
}
