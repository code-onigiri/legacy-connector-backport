package dev.modding.legacyconnector.loader.host;

import cpw.mods.jarhandling.SecureJar;
import java.nio.file.Path;

/** Several archives and folders as one jar. */
public final class JarContentsBuilder {
    private Path[] paths = {};
    private UnionPathFilter filter;

    public JarContentsBuilder paths(Path... paths) {
        this.paths = paths;
        return this;
    }

    public JarContentsBuilder pathFilter(UnionPathFilter filter) {
        this.filter = filter;
        return this;
    }

    public SecureJar build() {
        return filter == null ? SecureJar.from(paths) : SecureJar.from(UnionPathFilter.of(filter, paths), paths);
    }
}
