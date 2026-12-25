package dev.modding.legacyconnector.loader.host;

import java.util.List;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.forgespi.locating.IModFile;

public final class ModInfos {
    private ModInfos() {
    }

    /** A library has no mod list. */
    public static List<IModInfo> of(IModFile file) {
        return file.getModFileInfo() == null ? List.of() : file.getModInfos();
    }
}
