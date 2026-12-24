package lcsub;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Rules keyed by the Minecraft 1.21.1 / NeoForge API a piece of source refers to ({@code port/rules/*.rules}).
 *
 * <pre>
 * class  a.b.C => x.y.D                     every use of the type, nested types follow their outer type
 * class  a.b.* => x.y.*                     the same for all other types of a package
 * class  a.b.C => x.y.D<>                   the new type has no type parameters: the arguments go
 * super  a.b.C => x.y.D                     the type behind extends or implements, or of an anonymous class; other uses keep it
 * field  a.b.C#NAME => expression           $this is the qualifier (the type name for a static member);
 *                                           C#* is the rule of all other fields of C, with $name for the name
 * method a.b.C#name(T1,T2) => expression    $this, $1, $2 ... and $* for all arguments; (..) matches any parameters;
 *                                           with @own after the parameters it is for calls from classes that are a C themselves
 * chain  a.b.C#name => .call()              text to add to a statement that is a chain of calls with this one in it
 * new    a.b.C(T1,T2) => expression         constructor call; $body keeps an anonymous class body
 * override a.b.C#name(T1,T2) => name($1) { $2 = expression }
 *                                           a declaration that overrides the method: parameters to keep (or literal new ones),
 *                                           dropped parameters become local variables with the given value;
 *                                           "public name(...)" also widens the access, "Type name(...)" changes the return type,
 *                                           { return = $r.x() } wraps what the method returns, "void name(...)" drops it;
 *                                           { member = declaration } adds one to the class (or "none") and makes this an ordinary method;
 *                                           $1 in a value is the name of the parameter; "delete" takes the declaration out
 * public a.b.C => *                         declarations that override protected methods of the type become public
 * compare a.b.C => expression               == and != where a side is of the type (a.b.* for a package) and none is null: $1, $2
 * </pre>
 * A line {@code @path regex} limits the member rules below it to source files whose path matches, {@code @path} alone ends that.
 * Parameter types are the simple names of the erased types. Calls of an overriding method follow the rule of the overridden one.
 */
final class TypedRules {
    record Override(String name, List<String> parameters, Map<Integer, String> locals, String returnType, boolean isPublic, String result,
            String member, boolean delete) {
    }

    final Map<String, String> classes = new HashMap<>();
    final Map<String, String> superclasses = new HashMap<>();
    final Map<String, String> members = new HashMap<>();
    final Map<String, Override> overrides = new HashMap<>();
    final Map<String, String> chains = new HashMap<>();
    /** Types whose protected methods are public in the target version. */
    final Set<String> publics = new LinkedHashSet<>();
    /** Types whose new type takes no arguments. */
    final Set<String> raw = new LinkedHashSet<>();
    /** Names of methods with a rule, to skip the search through supertypes for all others. */
    final Set<String> methodNames = new LinkedHashSet<>();
    final Set<String> unused = new LinkedHashSet<>();
    /** Member rules for some source files only. */
    private final Map<String, Pattern> paths = new HashMap<>();

    private static final Pattern LINE = Pattern.compile("(class|super|field|method|new|override|compare|chain|public)\\s+(.+?)\\s+=>\\s+(.+)");
    private static final Pattern OVERRIDE = Pattern.compile("(?:(.+?)\\s+)?(\\w+)\\((.*?)\\)\\s*(?:\\{(.*)})?");

    static TypedRules read(Path dir) throws IOException {
        TypedRules r = new TypedRules();
        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) {
            files = s.filter(p -> p.toString().endsWith(".rules")).sorted().toList();
        }
        for (Path f : files) {
            int n = 0;
            Pattern path = null;
            for (String line : Files.readAllLines(f)) {
                n++;
                if (line.isBlank() || line.startsWith("#")) continue;
                if (line.startsWith("@path")) {
                    path = line.strip().equals("@path") ? null : Pattern.compile(line.substring(6).strip());
                    continue;
                }
                Matcher m = LINE.matcher(line.strip());
                if (!m.matches()) throw new IOException(f + ":" + n + ": not a rule: " + line);
                String key = m.group(2).replace(" ", ""), value = m.group(3).strip();
                Object old = switch (m.group(1)) {
                    case "class" -> {
                        if (value.endsWith("<>")) {
                            r.raw.add(key);
                            value = value.substring(0, value.length() - 2);
                        }
                        yield r.classes.put(key, value);
                    }
                    case "chain" -> {
                        r.methodNames.add(key.substring(key.indexOf('#') + 1));
                        yield r.chains.put(key, value);
                    }
                    case "super" -> r.superclasses.put(key, value);
                    case "override" -> {
                        r.methodNames.add(key.substring(key.indexOf('#') + 1, key.indexOf('(')));
                        yield r.overrides.put(key, override(f + ":" + n, value));
                    }
                    case "method" -> {
                        r.methodNames.add(key.substring(key.indexOf('#') + 1, key.indexOf('(')));
                        yield r.members.put(key, value);
                    }
                    case "public" -> publics(r, key);
                    case "new", "compare" -> r.members.put(m.group(1) + " " + key, value);
                    default -> r.members.put(key, value);
                };
                if (old != null) throw new IOException(f + ":" + n + ": second rule for " + key);
                if (path != null) {
                    if (!m.group(1).equals("method") && !m.group(1).equals("field")) throw new IOException(f + ":" + n + ": @path is for method and field rules");
                    r.paths.put(key, path);
                }
                r.unused.add(m.group(1) + " " + key);
            }
        }
        return r;
    }

    private static String publics(TypedRules r, String type) {
        return r.publics.add(type) ? null : type;
    }

    private static Override override(String where, String value) throws IOException {
        if (value.equals("delete")) return new Override(null, List.of(), Map.of(), null, false, null, null, true);
        Matcher m = OVERRIDE.matcher(value);
        if (!m.matches()) throw new IOException(where + ": not an override: " + value);
        List<String> parameters = new ArrayList<>();
        for (String p : m.group(3).split(",")) if (!p.isBlank()) parameters.add(p.strip());
        Map<Integer, String> locals = new LinkedHashMap<>();
        String result = null, member = null;
        if (m.group(4) != null && m.group(4).strip().startsWith("member =")) {
            member = m.group(4).strip().substring(8).strip();
        } else if (m.group(4) != null) {
            for (String l : m.group(4).split(";")) {
                if (l.isBlank()) continue;
                if (l.strip().startsWith("return ")) {
                    result = l.substring(l.indexOf('=') + 1).strip();
                    if (!result.contains("$r")) throw new IOException(where + ": no $r in " + l);
                    continue;
                }
                Matcher a = Pattern.compile("\\$(\\d+)\\s*=\\s*(.+)").matcher(l.strip());
                if (!a.matches()) throw new IOException(where + ": not a local: " + l);
                locals.put(Integer.parseInt(a.group(1)), a.group(2));
            }
        }
        String type = m.group(1);
        boolean isPublic = type != null && (type.equals("public") || type.startsWith("public "));
        if (isPublic) type = type.equals("public") ? null : type.substring(7);
        return new Override(m.group(2), parameters, locals, type, isPublic, result, member, false);
    }

    /** The name a type gets, or null when it keeps its own. */
    String className(String name) {
        for (String outer = name; outer.indexOf('.') > 0; outer = outer.substring(0, outer.lastIndexOf('.'))) {
            String to = classes.get(outer), rest = name.substring(outer.length());
            if (to != null) {
                used("class " + outer);
                return to + rest;
            }
            String all = outer + ".*";
            // only a type directly in the package, or nested in one
            if (!rest.isEmpty() && Character.isUpperCase(rest.charAt(1)) && (to = classes.get(all)) != null) {
                used("class " + all);
                return to.substring(0, to.length() - 2) + rest;
            }
        }
        return null;
    }

    /** The rule for == between values of a type, or null. */
    String compare(String type) {
        return member("compare", type, type.substring(0, type.lastIndexOf('.') + 1) + "*");
    }

    /** The rule of a method or field for a source file. */
    String member(String kind, String key, String anyParameters, String file) {
        Pattern p = paths.get(key), any = anyParameters == null ? null : paths.get(anyParameters);
        if (p != null && !p.matcher(file).find()) return null;
        return member(kind, key, any != null && !any.matcher(file).find() ? null : anyParameters);
    }

    String member(String kind, String key, String anyParameters) {
        String prefix = kind.equals("new") || kind.equals("compare") ? kind + " " : "";
        String v = members.get(prefix + key);
        if (v != null) {
            used(kind + " " + key);
            return v;
        }
        v = anyParameters == null ? null : members.get(prefix + anyParameters);
        if (v != null) used(kind + " " + anyParameters);
        return v;
    }

    synchronized void used(String rule) {
        unused.remove(rule);
    }
}
