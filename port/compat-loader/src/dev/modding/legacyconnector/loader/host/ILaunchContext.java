package dev.modding.legacyconnector.loader.host;

import java.nio.file.Path;
import java.util.List;

/** Which files are taken already, as the locators of 1.21.1 tell each other. */
public interface ILaunchContext {
    boolean isLocated(Path path);

    /** The archives on disk of the mods Forge found. */
    List<Path> modArchives();

    /** False when the file was taken before. */
    boolean addLocated(Path path);
}
