package lcsub;

import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;

/** Attributes the upstream sources against Minecraft 1.21.1 and rewrites the uses of members and types that have a rule. */
final class TypedRewriter {
    private record Edit(int start, int end, java.util.function.Supplier<String> text) {
    }

    private final TypedRules rules;
    private Trees trees;
    private Types types;
    private Elements elements;
    private final Map<ExecutableElement, List<ExecutableElement>> overridden = new HashMap<>();
    int errors;
    final Map<String, Integer> applied = new TreeMap<>();

    TypedRewriter(TypedRules rules) {
        this.rules = rules;
    }

    /** The rewritten text of every file that changes. {@code files} are attributed, other classes come from {@code sourceRoot} on demand. */
    Map<Path, String> rewrite(List<Path> files, Path sourceRoot, String classpath, Path diagnosticsLog) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        List<String> log = new ArrayList<>();
        DiagnosticListener<JavaFileObject> listener = d -> {
            if (d.getKind() == Diagnostic.Kind.ERROR) {
                errors++;
                log.add((d.getSource() == null ? "" : d.getSource().getName() + ":" + d.getLineNumber() + ": ") + d.getMessage(Locale.ENGLISH));
            }
        };
        Map<Path, String> out = new HashMap<>();
        try (StandardJavaFileManager fm = compiler.getStandardFileManager(listener, Locale.ENGLISH, java.nio.charset.StandardCharsets.UTF_8)) {
            JavacTask task = (JavacTask) compiler.getTask(null, fm, listener,
                    List.of("--release", "21", "-proc:none", "-nowarn", "-implicit:none", "-Xmaxerrs", "100000", "-XDshould-stop.ifError=FLOW",
                            "-cp", classpath, "-sourcepath", sourceRoot.toString()), null, fm.getJavaFileObjectsFromPaths(files));
            trees = Trees.instance(task);
            types = task.getTypes();
            elements = task.getElements();
            List<CompilationUnitTree> units = new ArrayList<>();
            task.parse().forEach(units::add);
            task.analyze();
            for (CompilationUnitTree unit : units) {
                String text = new Unit(unit).rewrite();
                if (text != null) out.put(Path.of(unit.getSourceFile().toUri()), text);
            }
        }
        java.nio.file.Files.createDirectories(diagnosticsLog.toAbsolutePath().getParent());
        java.nio.file.Files.write(diagnosticsLog, log);
        return out;
    }

    private static String simple(TypeMirror t) {
        return switch (t.getKind()) {
            case ARRAY -> simple(((ArrayType) t).getComponentType()) + "[]";
            case DECLARED, ERROR -> ((DeclaredType) t).asElement().getSimpleName().toString();
            default -> t.toString();
        };
    }

    private String parameters(ExecutableElement m) {
        return m.getParameters().stream().map(p -> simple(types.erasure(p.asType()))).collect(Collectors.joining(",", "(", ")"));
    }

    private static String owner(Element e) {
        return ((TypeElement) e.getEnclosingElement()).getQualifiedName().toString();
    }

    /** The method itself, then the methods of supertypes it overrides. */
    private List<ExecutableElement> withOverridden(ExecutableElement m) {
        if (!rules.methodNames.contains(m.getSimpleName().toString()) || m.getEnclosingElement().getKind() == ElementKind.PACKAGE) return List.of(m);
        return overridden.computeIfAbsent(m, k -> {
            List<ExecutableElement> l = new ArrayList<>(List.of(k));
            if (k.getModifiers().contains(Modifier.STATIC)) return l;
            TypeElement type = (TypeElement) k.getEnclosingElement();
            Deque<TypeMirror> todo = new ArrayDeque<>(types.directSupertypes(type.asType()));
            Set<String> seen = new HashSet<>();
            while (!todo.isEmpty()) {
                TypeMirror t = todo.poll();
                if (!(types.asElement(t) instanceof TypeElement s) || !seen.add(s.getQualifiedName().toString())) continue;
                for (Element e : s.getEnclosedElements()) {
                    if (e instanceof ExecutableElement x && x.getSimpleName().equals(k.getSimpleName()) && elements.overrides(k, x, type)) l.add(x);
                }
                todo.addAll(types.directSupertypes(t));
            }
            return l;
        });
    }

    private String className(TypeElement t) {
        return rules.className(t.getQualifiedName().toString());
    }

    private final class Unit {
        private final CompilationUnitTree unit;
        private final String source;
        private final SourcePositions positions = trees.getSourcePositions();
        private final List<Edit> edits = new ArrayList<>();

        Unit(CompilationUnitTree unit) throws IOException {
            this.unit = unit;
            this.source = unit.getSourceFile().getCharContent(true).toString();
        }

        String rewrite() {
            new Scanner().scan(new TreePath(unit), null);
            if (edits.isEmpty()) return null;
            // outer edits first, so that an outer edit renders the inner ones through its placeholders
            edits.sort(Comparator.comparingInt(Edit::start).thenComparing(Comparator.comparingInt(Edit::end).reversed()));
            return withoutLeftOverImports(text(0, source.length()));
        }

        /** Drops the imports whose last use a rule has taken away: 1.20.1 may not have the type. */
        private String withoutLeftOverImports(String out) {
            Matcher m = Pattern.compile("(?m)^import [\\w.]+\\.(\\w+);\\R").matcher(out);
            return m.replaceAll(r -> uses(out, r.group(1)) == 1 && uses(source, r.group(1)) > 1 ? "" : Matcher.quoteReplacement(r.group()));
        }

        private static long uses(String text, String name) {
            return Pattern.compile("\\b" + name + "\\b").matcher(text).results().count();
        }

        private int start(Tree t) {
            return (int) positions.getStartPosition(unit, t);
        }

        private int end(Tree t) {
            return (int) positions.getEndPosition(unit, t);
        }

        private String text(Tree t) {
            return text(start(t), end(t));
        }

        private String text(int from, int to) {
            StringBuilder b = new StringBuilder();
            int at = from;
            for (Edit e : edits) {
                if (e.start < at || e.end > to) continue;
                b.append(source, at, e.start).append(e.text.get());
                at = e.end;
            }
            return b.append(source, at, to).toString();
        }

        private void edit(int start, int end, String rule, java.util.function.Supplier<String> text) {
            if (start < 0 || end < start) return;
            for (Edit e : edits) if (e.start == start && e.end == end && end > start) return;
            edits.add(new Edit(start, end, text));
            applied.merge(rule, 1, Integer::sum);
        }

        /** Renders {@code template}; {@code self} is the qualifier text and may be null for an unqualified use. */
        private String fill(String template, java.util.function.Supplier<String> self, List<? extends ExpressionTree> args, String body) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < template.length(); i++) {
                char c = template.charAt(i);
                if (c != '$') {
                    b.append(c);
                } else if (template.startsWith("$this", i)) {
                    b.append(self.get());
                    i += 4;
                } else if (template.startsWith("$body", i)) {
                    b.append(body == null ? "" : body);
                    i += 4;
                } else if (template.startsWith("$*", i)) {
                    b.append(args.stream().map(this::text).collect(Collectors.joining(", ")));
                    i++;
                } else {
                    int j = i + 1;
                    while (j < template.length() && Character.isDigit(template.charAt(j))) j++;
                    b.append(text(args.get(Integer.parseInt(template.substring(i + 1, j)) - 1)));
                    i = j - 1;
                }
            }
            return b.toString();
        }

        private final class Scanner extends TreePathScanner<Void, Void> {
            @java.lang.Override
            public Void visitImport(ImportTree node, Void p) {
                Tree q = node.getQualifiedIdentifier();
                if (!node.isStatic() && rules.classes.containsKey(q.toString())) {
                    // all of a package that moves: the uses get full names here too
                    edit(start(node), end(node), "import", () -> "");
                    return null;
                }
                Element e = trees.getElement(new TreePath(getCurrentPath(), q));
                if (node.isStatic()) {
                    Tree type = ((MemberSelectTree) q).getExpression();
                    e = trees.getElement(new TreePath(new TreePath(getCurrentPath(), q), type));
                }
                if (e instanceof TypeElement t) {
                    String to = className(t);
                    // the uses get the full name, so the import only has to go away
                    if (to != null) edit(start(node), end(node), "import", node.isStatic()
                            ? () -> "import static " + to + "." + ((MemberSelectTree) q).getIdentifier() + ";" : () -> "");
                }
                return null;
            }

            @java.lang.Override
            public Void visitIdentifier(IdentifierTree node, Void p) {
                Element e = trees.getElement(getCurrentPath());
                if (e instanceof TypeElement t) type(node, t);
                else if (e instanceof VariableElement v && v.getKind().isField()) field(node, v, null);
                return super.visitIdentifier(node, p);
            }

            @java.lang.Override
            public Void visitMemberSelect(MemberSelectTree node, Void p) {
                Element e = trees.getElement(getCurrentPath());
                if (e instanceof TypeElement t) type(node, t);
                else if (e instanceof VariableElement v && v.getKind().isField()) field(node, v, node.getExpression());
                return super.visitMemberSelect(node, p);
            }

            private void type(Tree node, TypeElement t) {
                String to = className(t);
                if (to != null) edit(start(node), end(node), "class " + t.getQualifiedName(), () -> to);
            }

            private void field(Tree node, VariableElement v, ExpressionTree qualifier) {
                if (!(v.getEnclosingElement() instanceof TypeElement)) return;
                String key = owner(v) + "#" + v.getSimpleName(), rule = rules.member("field", key, owner(v) + "#*");
                if (rule == null) return;
                String to = rule.replace("$name", v.getSimpleName());
                // a case label of an enum switch has to stay a simple name
                if (getCurrentPath().getParentPath().getLeaf().getKind() == Tree.Kind.CONSTANT_CASE_LABEL && v.getKind() == ElementKind.ENUM_CONSTANT) {
                    edit(start(node), end(node), "field " + key, () -> to.substring(to.lastIndexOf('.') + 1));
                    return;
                }
                edit(start(node), end(node), "field " + key, () -> fill(to, () -> self(v, qualifier), List.of(), null));
            }

            private String self(Element member, ExpressionTree qualifier) {
                if (qualifier != null) return text(qualifier);
                if (member.getModifiers().contains(Modifier.STATIC)) {
                    String c = className((TypeElement) member.getEnclosingElement());
                    return c != null ? c : owner(member);
                }
                return "this";
            }

            @java.lang.Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void p) {
                ExpressionTree select = node.getMethodSelect();
                Element e = trees.getElement(new TreePath(getCurrentPath(), select));
                if (e instanceof ExecutableElement m && m.getKind() == ElementKind.METHOD) {
                    ExpressionTree qualifier = select instanceof MemberSelectTree s ? s.getExpression() : null;
                    // the implicit receiver of a call from an inner class is an outer instance
                    String implicit = qualifier == null && !m.getModifiers().contains(Modifier.STATIC) ? implicitReceiver(m) : null;
                    for (ExecutableElement x : withOverridden(m)) {
                        String base = owner(x) + "#" + x.getSimpleName(), key = base + parameters(x);
                        String to = rules.member("method", key, base + "(..)");
                        if (to == null) continue;
                        edit(start(node), end(node), "method " + key,
                                () -> fill(to, () -> implicit != null ? implicit : self(x, qualifier), node.getArguments(), null));
                        break;
                    }
                }
                return super.visitMethodInvocation(node, p);
            }

            private String implicitReceiver(ExecutableElement m) {
                boolean first = true;
                for (TreePath q = getCurrentPath(); q != null; q = q.getParentPath()) {
                    if (!(q.getLeaf() instanceof ClassTree) || !(trees.getElement(q) instanceof TypeElement t)) continue;
                    if (elements.getAllMembers(t).contains(m)) return first || t.getSimpleName().isEmpty() ? "this" : t.getSimpleName() + ".this";
                    first = false;
                }
                return "this";
            }

            @java.lang.Override
            public Void visitMemberReference(MemberReferenceTree node, Void p) {
                Element e = trees.getElement(getCurrentPath());
                if (e instanceof ExecutableElement m && m.getKind() == ElementKind.METHOD) {
                    for (ExecutableElement x : withOverridden(m)) {
                        String base = owner(x) + "#" + x.getSimpleName(), key = base + parameters(x);
                        String to = rules.member("method", key, base + "(..)");
                        if (to == null) continue;
                        boolean isStatic = x.getModifiers().contains(Modifier.STATIC);
                        boolean unbound = !isStatic && trees.getElement(new TreePath(getCurrentPath(), node.getQualifierExpression())) instanceof TypeElement;
                        edit(start(node), end(node), "method " + key, () -> {
                            List<String> names = new ArrayList<>();
                            for (int i = 0; i < x.getParameters().size(); i++) names.add("lcA" + (i + 1));
                            String call = to.replace("$*", String.join(", ", names));
                            for (int i = names.size(); i > 0; i--) call = call.replace("$" + i, names.get(i - 1));
                            call = call.replace("$this", unbound ? "lcSelf" : text(node.getQualifierExpression()));
                            if (unbound) names.add(0, "lcSelf");
                            return "((" + String.join(", ", names) + ") -> " + call + ")";
                        });
                        break;
                    }
                }
                return super.visitMemberReference(node, p);
            }

            @java.lang.Override
            public Void visitNewClass(NewClassTree node, Void p) {
                if (trees.getElement(getCurrentPath()) instanceof ExecutableElement c && node.getEnclosingExpression() == null) {
                    // an anonymous class has a constructor of its own; its supertype's is the one with the rule
                    TypeElement type = node.getClassBody() == null ? (TypeElement) c.getEnclosingElement()
                            : trees.getElement(new TreePath(getCurrentPath(), node.getIdentifier())) instanceof TypeElement t ? t : (TypeElement) c.getEnclosingElement();
                    String base = type.getQualifiedName().toString(), key = base + parameters(c);
                    String to = rules.member("new", key, base + "(..)");
                    if (to != null && (node.getClassBody() == null || to.contains("$body"))) {
                        String kept = null;
                        edit(start(node), end(node), "new " + key, () -> fill(to, () -> kept, node.getArguments(),
                                node.getClassBody() == null ? "" : " " + body(node)));
                    }
                }
                return super.visitNewClass(node, p);
            }

            @java.lang.Override
            public Void visitBinary(BinaryTree node, Void p) {
                boolean not = node.getKind() == Tree.Kind.NOT_EQUAL_TO;
                List<ExpressionTree> sides = List.of(node.getLeftOperand(), node.getRightOperand());
                if ((not || node.getKind() == Tree.Kind.EQUAL_TO) && sides.stream().noneMatch(s -> s.getKind() == Tree.Kind.NULL_LITERAL)) {
                    for (ExpressionTree side : sides) {
                        if (!(trees.getTypeMirror(new TreePath(getCurrentPath(), side)) instanceof DeclaredType d)) continue;
                        String type = ((TypeElement) d.asElement()).getQualifiedName().toString(), to = rules.compare(type);
                        if (to == null) continue;
                        edit(start(node), end(node), "compare " + type, () -> (not ? "!" : "") + fill(to, () -> "", sides, null));
                        break;
                    }
                }
                return super.visitBinary(node, p);
            }

            private String body(NewClassTree node) {
                int from = node.getArguments().isEmpty() ? end(node.getIdentifier()) : end(node.getArguments().get(node.getArguments().size() - 1));
                return text(source.indexOf('{', from), end(node));
            }

            @java.lang.Override
            public Void visitMethod(MethodTree node, Void p) {
                if (trees.getElement(getCurrentPath()) instanceof ExecutableElement m && m.getKind() == ElementKind.METHOD) {
                    for (ExecutableElement x : withOverridden(m)) {
                        if (x == m) continue;
                        String key = owner(x) + "#" + x.getSimpleName() + parameters(x);
                        TypedRules.Override o = rules.overrides.get(key);
                        if (o == null) continue;
                        rules.used("override " + key);
                        declaration(node, o, "override " + key);
                        break;
                    }
                }
                return super.visitMethod(node, p);
            }

            private void declaration(MethodTree node, TypedRules.Override o, String rule) {
                List<? extends VariableTree> ps = node.getParameters();
                int nameAt = source.indexOf(node.getName().toString(), end(node.getReturnType())), open = source.indexOf('(', nameAt);
                int close = source.indexOf(')', ps.isEmpty() ? open : end(ps.get(ps.size() - 1)));
                edit(nameAt, close + 1, rule, () -> o.name() + "(" + o.parameters().stream()
                        .map(q -> q.matches("\\$\\d+") ? text(ps.get(Integer.parseInt(q.substring(1)) - 1)) : q).collect(Collectors.joining(", ")) + ")");
                int access = source.indexOf("protected ", start(node));
                if (o.isPublic() && access >= 0 && access < nameAt) edit(access, access + 9, rule, () -> "public");
                if (o.returnType() != null) edit(start(node.getReturnType()), end(node.getReturnType()), rule, o::returnType);
                if (node.getBody() != null && !o.locals().isEmpty()) {
                    int at = start(node.getBody()) + 1;
                    edit(at, at, rule, () -> {
                        StringBuilder b = new StringBuilder();
                        o.locals().forEach((i, v) -> b.append(' ').append(text(ps.get(i - 1))).append(" = ").append(v).append(';'));
                        return b.toString();
                    });
                }
            }
        }
    }
}
