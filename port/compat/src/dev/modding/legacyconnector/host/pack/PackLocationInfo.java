package dev.modding.legacyconnector.host.pack;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackSource;

/** What 1.21.1 knows of a pack before it opens it. */
public record PackLocationInfo(String id, Component title, PackSource source, Optional<?> knownPackInfo) {
}
