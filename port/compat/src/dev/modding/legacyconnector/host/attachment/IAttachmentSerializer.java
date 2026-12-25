package dev.modding.legacyconnector.host.attachment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;

public interface IAttachmentSerializer<S extends Tag, T> {
    /** {@code holder} is null in 1.20.1. */
    T read(IAttachmentHolder holder, S tag, HolderLookup.Provider registries);

    S write(T attachment, HolderLookup.Provider registries);
}
