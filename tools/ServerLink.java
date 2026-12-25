import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * ServerLink.java OUT JAR LIB...: links every class of the jar with the libraries as the only class path, and writes the ones that fail with the
 * reason. Run by server-link.sh with the files of a dedicated server, where the verifier must not ask for a class only the client has.
 */
public final class ServerLink {
    public static void main(String[] a) throws Exception {
        List<URL> urls = new ArrayList<>();
        for (int i = 1; i < a.length; i++) urls.add(Path.of(a[i]).toUri().toURL());
        List<String> names;
        try (ZipFile zip = new ZipFile(a[1])) {
            names = zip.stream().map(ZipEntry::getName).filter(n -> n.endsWith(".class") && !n.startsWith("META-INF") && !n.endsWith("module-info.class"))
                    .map(n -> n.substring(0, n.length() - 6).replace('/', '.')).sorted().toList();
        }
        try (URLClassLoader loader = new URLClassLoader(urls.toArray(URL[]::new), ClassLoader.getPlatformClassLoader())) {
            // asking for the methods links the class without running its initializer
            List<String> failed = names.parallelStream().map(n -> {
                try {
                    Class.forName(n, false, loader).getDeclaredMethods();
                    return null;
                } catch (ClassNotFoundException | LinkageError e) {
                    return n + "\t" + e.toString().split("\n")[0];
                }
            }).filter(Objects::nonNull).toList();
            Files.write(Path.of(a[0]), failed);
            System.out.println(names.size() + " classes, " + failed.size() + " do not link: " + a[1]);
        }
    }
}
