package dev.modding.legacyconnector.host.pack;

import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;

/** A pack of 1.21.1 opens once for its description and once for its files. */
public interface ResourcesSupplier {
    PackResources openPrimary(PackLocationInfo location);

    PackResources openFull(PackLocationInfo location, Pack.Info metadata);

    /** {@link Pack#readMetaAndCreate}; null when the pack has no description. */
    static Pack create(PackLocationInfo location, ResourcesSupplier resources, net.minecraft.server.packs.PackType type, PackSelectionConfig selection) {
        Pack.Info metadata = Pack.readPackInfo(location.id(), id -> resources.openPrimary(location));
        return metadata == null ? null : Pack.create(location.id(), location.title(), selection.required(), id -> resources.openFull(location, metadata),
                metadata, type, selection.defaultPosition(), selection.fixedPosition(), location.source());
    }
}
