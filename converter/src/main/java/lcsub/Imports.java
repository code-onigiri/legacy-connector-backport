package lcsub;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A source file as its imports and the rest. Patches keep the two apart: the lines of an import block have no order that matters, so a change to
 * them is a set of imports and never fails to apply, whatever upstream does to the lines around it.
 */
record Imports(Set<String> names, String body) {
    private static final Pattern IMPORT = Pattern.compile("import\\s+((?:static\\s+)?[\\w.]+(?:\\.\\*)?)\\s*;\\s*");
    private static final Pattern PACKAGE = Pattern.compile("(?m)^package [\\w.]+;[^\\n]*\\n");

    static Imports of(String text) {
        Set<String> names = new TreeSet<>();
        Matcher p = PACKAGE.matcher(text);
        int at = p.find() ? p.end() : 0;
        List<String> kept = new ArrayList<>();
        String rest = text.substring(at);
        int i = 0;
        while (i < rest.length()) {
            int end = rest.indexOf('\n', i);
            String line = end < 0 ? rest.substring(i) : rest.substring(i, end);
            Matcher m = IMPORT.matcher(line);
            if (m.matches()) names.add(m.group(1).replaceAll("\\s+", " "));
            else if (!line.isBlank()) {
                // a comment between two imports stays, anything else ends the block
                if (!line.startsWith("//") || !rest.substring(i).contains("\nimport ")) break;
                kept.add(line + "\n");
            }
            if (end < 0) return new Imports(names, text.substring(0, at) + String.join("", kept));
            i = end + 1;
        }
        return new Imports(names, text.substring(0, at) + "\n" + String.join("", kept) + rest.substring(i));
    }

    /** Whether the body names what the import is for. */
    static boolean used(String name, String body) {
        String simple = name.substring(name.lastIndexOf('.') + 1);
        return simple.equals("*") || Pattern.compile("(?<![\\w.])" + Pattern.quote(simple) + "\\b").matcher(PACKAGE.matcher(body).replaceFirst("")).find();
    }

    /** The source again, with the imports it uses. */
    static String join(Set<String> names, String body) {
        Matcher p = PACKAGE.matcher(body);
        int at = p.find() ? p.end() : 0;
        StringBuilder block = new StringBuilder();
        for (boolean isStatic : new boolean[] {false, true}) {
            for (String n : new TreeSet<>(names)) if (n.startsWith("static ") == isStatic && used(n, body)) block.append("import ").append(n).append(";\n");
        }
        return body.substring(0, at) + (block.isEmpty() || at == 0 ? "" : "\n") + block + body.substring(at);
    }
}
