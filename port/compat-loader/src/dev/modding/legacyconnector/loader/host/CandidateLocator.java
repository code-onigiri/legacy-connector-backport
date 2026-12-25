package dev.modding.legacyconnector.loader.host;

import cpw.mods.jarhandling.SecureJar;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileDependencyLocator;
import net.minecraftforge.forgespi.locating.IModFile;
import net.minecraftforge.forgespi.locating.ModFileFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A candidate locator of 1.21.1 on Forge 1.20.1. There it runs before the locator of the mods folder and takes the files it wants; here only a
 * dependency locator is told what the others found, so it runs after them and leaves alone what they took. A file the mods folder's locator could not
 * read is not among those: Forge has put it on its list of broken files by then, which is why the legacy jars are moved out of the folder first.
 */
public abstract class CandidateLocator extends AbstractJarFileDependencyLocator implements IOrderedProvider {
    /** Issues for the runtime to show, one per line: severity, tab, text. The two halves share no classes, only system properties. */
    public static final String ISSUES = "legacyconnector.host.issues";
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    public abstract void findCandidates(ILaunchContext context, IDiscoveryPipeline pipeline);

    @Override
    public String name() {
        return "legacyconnector";
    }

    @Override
    public void initArguments(Map<String, ?> arguments) {
    }

    @Override
    public final List<IModFile> scanMods(Iterable<IModFile> loadedMods) {
        Discovery d = new Discovery();
        for (IModFile file : loadedMods) {
            Path path = file.getFilePath();
            if (path == null) continue;
            d.addLocated(path);
            if (path.getFileSystem() == FileSystems.getDefault() && Files.isRegularFile(path)) d.archives.add(path);
        }
        findCandidates(d, d);
        System.setProperty(ISSUES, String.join("\n", d.issues));
        return d.files;
    }

    private final class Discovery implements ILaunchContext, IDiscoveryPipeline {
        private final Set<Path> located = new HashSet<>();
        private final List<Path> archives = new ArrayList<>();
        private final List<IModFile> files = new ArrayList<>();
        private final List<String> issues = new ArrayList<>();

        @Override
        public boolean isLocated(Path path) {
            return located.contains(path.toAbsolutePath().normalize());
        }

        @Override
        public List<Path> modArchives() {
            return List.copyOf(archives);
        }

        @Override
        public boolean addLocated(Path path) {
            return located.add(path.toAbsolutePath().normalize());
        }

        @Override
        public Optional<IModFile> addPath(Path path, ModFileDiscoveryAttributes attributes, IncompatibleFileReporting reporting) {
            if (!addLocated(path)) return Optional.empty();
            var made = createMod(path);
            if (made.file() != null) return add(made.file());
            LOG.error("Legacy Connector: Forge does not take {} as a mod file", path.getFileName(), made.ex());
            if (reporting == IncompatibleFileReporting.ERROR) addIssue(ModLoadingIssue.error("Forge does not take " + path.getFileName() + " as a mod file").withCause(made.ex()));
            return Optional.empty();
        }

        @Override
        public Optional<IModFile> addJarContent(SecureJar jar, ModFileDiscoveryAttributes attributes, IncompatibleFileReporting reporting) {
            return add(ModFileFactory.FACTORY.build(jar, CandidateLocator.this, CandidateLocator.this::manifestParser));
        }

        private Optional<IModFile> add(IModFile file) {
            files.add(file);
            return Optional.of(file);
        }

        @Override
        public void addIssue(ModLoadingIssue issue) {
            String text = issue.text().replace('\n', ' ');
            if (issue.severity() == ModLoadingIssue.Severity.ERROR) LOG.error("Legacy Connector: {}", text);
            else LOG.warn("Legacy Connector: {}", text);
            issues.add(issue.severity() + "\t" + text);
        }
    }
}
