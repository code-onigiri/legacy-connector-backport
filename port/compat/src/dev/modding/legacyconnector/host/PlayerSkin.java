package dev.modding.legacyconnector.host;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;

/** 1.21.1's textures of a player in one object; 1.20.1 answers each by its own method. {@code textureUrl} is null while the skin is the default one. */
public record PlayerSkin(ResourceLocation texture, String textureUrl, ResourceLocation capeTexture, ResourceLocation elytraTexture, Model model, boolean secure) {
    public enum Model {
        SLIM("slim"), WIDE("default");

        private final String id;

        Model(String id) {
            this.id = id;
        }

        public static Model byName(String name) {
            return "slim".equals(name) ? SLIM : WIDE;
        }

        public String id() {
            return id;
        }
    }

    public static PlayerSkin of(AbstractClientPlayer player) {
        return new PlayerSkin(player.getSkinTextureLocation(), player.isSkinLoaded() ? "" : null, player.getCloakTextureLocation(), player.getElytraTextureLocation(),
                Model.byName(player.getModelName()), false);
    }

    /** Of the cape only, for a hook that asks about it while the game does. */
    public static PlayerSkin ofCape(ResourceLocation cape) {
        return new PlayerSkin(null, null, cape, null, Model.WIDE, false);
    }

    public static PlayerSkin of(PlayerInfo info) {
        return new PlayerSkin(info.getSkinLocation(), info.isSkinLoaded() ? "" : null, info.getCapeLocation(), info.getElytraLocation(),
                Model.byName(info.getModelName()), false);
    }

    /** The default skin the id picks. */
    public static PlayerSkin of(java.util.UUID id) {
        return new PlayerSkin(DefaultPlayerSkin.getDefaultSkin(id), null, null, null, Model.byName(DefaultPlayerSkin.getSkinModelName(id)), true);
    }

    public static PlayerSkin of(GameProfile profile) {
        var manager = Minecraft.getInstance().getSkinManager();
        var textures = manager.getInsecureSkinInformation(profile);
        var skin = textures.get(MinecraftProfileTexture.Type.SKIN);
        var id = UUIDUtil.getOrCreatePlayerUUID(profile);
        return new PlayerSkin(skin == null ? DefaultPlayerSkin.getDefaultSkin(id) : manager.registerTexture(skin, MinecraftProfileTexture.Type.SKIN),
                skin == null ? null : skin.getUrl(), texture(textures, MinecraftProfileTexture.Type.CAPE), texture(textures, MinecraftProfileTexture.Type.ELYTRA),
                Model.byName(skin == null ? DefaultPlayerSkin.getSkinModelName(id) : skin.getMetadata("model")), false);
    }

    private static ResourceLocation texture(java.util.Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> textures, MinecraftProfileTexture.Type type) {
        var texture = textures.get(type);
        return texture == null ? null : Minecraft.getInstance().getSkinManager().registerTexture(texture, type);
    }
}
