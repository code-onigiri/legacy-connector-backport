package dev.modding.legacyconnector.host.auth;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationUnavailableException;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import java.net.InetAddress;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

/** The session service of the authlib 1.21.1 has, over the one of 1.20.1. */
public final class Sessions {
    private Sessions() {
    }

    public static MinecraftProfileTextures textures(MinecraftSessionService service, GameProfile profile) {
        var textures = service.getTextures(profile, false);
        return new MinecraftProfileTextures(textures.get(Type.SKIN), textures.get(Type.CAPE), textures.get(Type.ELYTRA));
    }

    /** Null when the service does not know the player. */
    public static ProfileResult profile(MinecraftSessionService service, UUID id, boolean requireSecure) {
        GameProfile asked = new GameProfile(id, ""), found = service.fillProfileProperties(asked, requireSecure);
        return found == null || found == asked ? null : new ProfileResult(found);
    }

    public static ProfileResult joined(MinecraftSessionService service, String name, String serverId, InetAddress address) throws AuthenticationUnavailableException {
        GameProfile found = service.hasJoinedServer(new GameProfile(null, name), serverId, address);
        return found == null ? null : new ProfileResult(found);
    }

    /** {@code SkullBlockEntity.fetchGameProfile}: the player with this name and their textures. */
    public static CompletableFuture<Optional<GameProfile>> byName(String name) {
        CompletableFuture<Optional<GameProfile>> out = new CompletableFuture<>();
        GameProfile asked = new GameProfile(null, name);
        SkullBlockEntity.updateGameprofile(asked, found -> out.complete(found == null || found == asked ? Optional.empty() : Optional.of(found)));
        return out;
    }
}
