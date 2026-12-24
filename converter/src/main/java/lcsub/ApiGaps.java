package lcsub;

import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;

/**
 * Lists the Minecraft and NeoForge API the converted sources use that Forge 1.20.1 lacks and that no rule covers, most used first.
 *
 * <pre>source-root targets.txt rules-dir file-with-1.21.1-classpath file-with-1.20.1-classpath out.txt</pre>
 * {@code targets.txt} is written by {@link SourceConverter}. A line is {@code uses files state api}: {@code none} has no counterpart,
 * {@code type} exists with another result type, {@code class} belongs to a missing class; {@code rule} is covered.
 */
final class ApiGaps {
    private static final class Use {
        int count;
        final Set<String> files = new TreeSet<>();
    }

    public static void main(String[] a) throws IOException {
        Path root = Path.of(a[0]).toAbsolutePath().normalize();
        List<Path> files = Files.readAllLines(Path.of(a[1])).stream().map(root::resolve).toList();
        TypedRules rules = TypedRules.read(Path.of(a[2]));
        List<SourceConverter.Rule> names = SourceConverter.rules(Path.of(a[2]));
        Map<String, Use> uses = new TreeMap<>();
        Map<String, String> results = new HashMap<>();
        collect(root, files, Files.readString(Path.of(a[3])).strip(), uses, results);
        JavacTask port = task(List.of(), List.of("-cp", Files.readString(Path.of(a[4])).strip()));
        Elements elements = port.getElements();
        Types types = port.getTypes();
        List<String> out = new ArrayList<>();
        uses.entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<String, Use> e) -> -e.getValue().count)).forEach(e -> {
            String key = e.getKey(), kind = key.substring(0, key.indexOf(' ')), api = key.substring(kind.length() + 1);
            String owner = api.contains("#") ? api.substring(0, api.indexOf('#')) : kind.equals("new") ? api.substring(0, api.indexOf('(')) : api;
            String state = state(rules, names, elements, types, kind, api, owner, results.get(key));
            if (state != null) out.add(e.getValue().count + "\t" + e.getValue().files.size() + "\t" + state + "\t" + key + (results.get(key) == null ? "" : " : " + results.get(key)));
        });
        Files.write(Path.of(a[5]), out);
        System.out.println(out.size() + " APIs differ, " + out.stream().filter(l -> !l.contains("\trule\t")).count() + " of them without a rule");
    }

    private static String state(TypedRules rules, List<SourceConverter.Rule> names, Elements elements, Types types, String kind, String api, String owner, String result) {
        String member = kind.equals("class") ? null : rules.member(kind, api, kind.equals("field") ? owner + "#*" : api.substring(0, api.indexOf('(')) + "(..)");
        // a type that is replaced has to have the member itself
        String to = member != null ? null : rules.className(owner);
        boolean ruled = member != null;
        TypeElement type = elements.getTypeElement(to != null ? to : SourceConverter.apply(names, "", owner, false));
        if (type == null) return ruled ? "rule" : "class";
        if (kind.equals("class")) return null;
        String name = kind.equals("new") ? "<init>" : api.substring(api.indexOf('#') + 1).replaceAll("\\(.*", "");
        String parameters = kind.equals("field") ? "" : api.substring(api.indexOf('('));
        String found = null;
        for (Element m : name.equals("<init>") ? type.getEnclosedElements() : elements.getAllMembers(type)) {
            if (!m.getSimpleName().contentEquals(name)) continue;
            if (m instanceof ExecutableElement x && !kind.equals("field") && parameters(types, x).equals(parameters)) {
                found = simple(types.erasure(x.getReturnType()));
                if (found.equals(result)) return null;
            } else if (m instanceof VariableElement && kind.equals("field")) {
                found = simple(types.erasure(m.asType()));
                if (found.equals(result)) return null;
            }
        }
        if (ruled) return "rule";
        return found == null ? "none" : name.equals("<init>") ? null : "type";
    }

    private static JavacTask task(List<Path> files, List<String> options) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = compiler.getStandardFileManager(d -> { }, Locale.ENGLISH, StandardCharsets.UTF_8);
        List<String> all = new ArrayList<>(List.of("--release", "21", "-proc:none", "-nowarn", "-implicit:none", "-XDshould-stop.ifError=FLOW"));
        all.addAll(options);
        return (JavacTask) compiler.getTask(null, fm, d -> { }, all, files.isEmpty() ? List.of("java.lang.Object") : null, files.isEmpty() ? null : fm.getJavaFileObjectsFromPaths(files));
    }

    private static String simple(TypeMirror t) {
        return switch (t.getKind()) {
            case ARRAY -> simple(((ArrayType) t).getComponentType()) + "[]";
            case DECLARED, ERROR -> ((DeclaredType) t).asElement().getSimpleName().toString();
            default -> t.toString();
        };
    }

    private static String parameters(Types types, ExecutableElement m) {
        return m.getParameters().stream().map(p -> simple(types.erasure(p.asType()))).collect(Collectors.joining(",", "(", ")"));
    }

    private static void collect(Path root, List<Path> files, String classpath, Map<String, Use> uses, Map<String, String> results) throws IOException {
        JavacTask task = task(files, List.of("-cp", classpath, "-sourcepath", root.toString()));
        Trees trees = Trees.instance(task);
        Types types = task.getTypes();
        List<CompilationUnitTree> units = new ArrayList<>();
        task.parse().forEach(units::add);
        task.analyze();
        for (CompilationUnitTree unit : units) {
            String file = root.relativize(Path.of(unit.getSourceFile().toUri())).toString();
            new TreePathScanner<Void, Void>() {
                @Override
                public Void visitImport(ImportTree node, Void p) {
                    return null;
                }

                @Override
                public Void visitIdentifier(IdentifierTree node, Void p) {
                    use(trees.getElement(getCurrentPath()));
                    return super.visitIdentifier(node, p);
                }

                @Override
                public Void visitMemberSelect(MemberSelectTree node, Void p) {
                    use(trees.getElement(getCurrentPath()));
                    return super.visitMemberSelect(node, p);
                }

                @Override
                public Void visitMemberReference(MemberReferenceTree node, Void p) {
                    use(trees.getElement(getCurrentPath()));
                    return super.visitMemberReference(node, p);
                }

                @Override
                public Void visitNewClass(NewClassTree node, Void p) {
                    if (node.getClassBody() == null) use(trees.getElement(getCurrentPath()));
                    return super.visitNewClass(node, p);
                }

                private void use(Element e) {
                    TypeElement owner = e instanceof TypeElement t ? t : e != null && e.getEnclosingElement() instanceof TypeElement t ? t : null;
                    if (owner == null || e instanceof TypeParameterElement || e.getSimpleName().contentEquals("class")) return;
                    String name = owner.getQualifiedName().toString();
                    if (!name.startsWith("net.minecraft.") && !name.startsWith("net.neoforged.") && !name.startsWith("com.mojang.")) return;
                    String key, result = null;
                    if (e instanceof TypeElement) {
                        key = "class " + name;
                    } else if (e instanceof ExecutableElement m) {
                        boolean isNew = m.getKind() == ElementKind.CONSTRUCTOR;
                        key = isNew ? "new " + name + parameters(types, m) : "method " + name + "#" + m.getSimpleName() + parameters(types, m);
                        if (!isNew) result = simple(types.erasure(m.getReturnType()));
                    } else if (e.getKind().isField()) {
                        key = "field " + name + "#" + e.getSimpleName();
                        result = simple(types.erasure(e.asType()));
                    } else {
                        return;
                    }
                    Use u = uses.computeIfAbsent(key, k -> new Use());
                    u.count++;
                    u.files.add(file);
                    if (result != null) results.put(key, result);
                }
            }.scan(unit, null);
        }
    }
}
