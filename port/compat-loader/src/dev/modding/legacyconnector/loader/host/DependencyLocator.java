package dev.modding.legacyconnector.loader.host;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraftforge.forgespi.locating.IDependencyLocator;
import net.minecraftforge.forgespi.locating.IModFile;

/** A dependency locator of 1.21.1 that only looks at the files. Forge gives each the files of those listed before it in the service file. */
public abstract class DependencyLocator implements IDependencyLocator, IOrderedProvider {
    public abstract void scanMods(List<IModFile> loadedMods, IDiscoveryPipeline pipeline);

    @Override
    public final List<IModFile> scanMods(Iterable<IModFile> loadedMods) {
        List<IModFile> mods = new ArrayList<>();
        loadedMods.forEach(mods::add);
        scanMods(mods, null);
        return List.of();
    }

    @Override
    public String name() {
        return "legacyconnector_" + getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public void scanFile(IModFile file, Consumer<Path> pathConsumer) {
    }

    @Override
    public void initArguments(Map<String, ?> arguments) {
    }

    @Override
    public boolean isValid(IModFile file) {
        return true;
    }
}
