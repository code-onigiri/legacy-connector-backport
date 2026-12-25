package dev.modding.legacyconnector.loader.host;

import cpw.mods.niofs.union.UnionFileSystem;
import java.nio.file.Path;
import java.util.function.BiPredicate;

/** The filter of a union file system as 1.21.1 has it: it gets the path of the archive, not its name. */
public interface UnionPathFilter {
    boolean test(String entry, Path basePath);

    static UnionPathFilter of(UnionFileSystem files) {
        BiPredicate<String, String> filter = files.getFilesystemFilter();
        return filter == null ? null : filter instanceof Adapter a ? a.to : (entry, base) -> filter.test(entry, base.toString());
    }

    static BiPredicate<String, String> of(UnionPathFilter filter, Path... paths) {
        java.util.Map<String, Path> archives = new java.util.HashMap<>();
        for (Path p : paths) archives.put(p.toAbsolutePath().normalize().toString().replace('\\', '/'), p);
        return new Adapter(filter, archives);
    }

    /** 1.20.1 names the archives with slashes, and some entries with one in front. */
    record Adapter(UnionPathFilter to, java.util.Map<String, Path> archives) implements BiPredicate<String, String> {
        @Override
        public boolean test(String entry, String base) {
            Path archive = base == null ? null : archives.get(base.replace('\\', '/'));
            return archive == null || to.test(entry.startsWith("/") ? entry.substring(1) : entry, archive);
        }
    }
}
