package dev.modding.legacyconnector.host.network;

import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Player;

/** The settings of a client as one value. In 1.20.1 the packet is the only thing that holds them together; the player keeps the parts. */
public final class ClientSettings {
    private ClientSettings() {
    }

    public static ServerboundClientInformationPacket createDefault() {
        return new ServerboundClientInformationPacket("en_us", 2, ChatVisiblity.FULL, true, 0, net.minecraft.world.entity.HumanoidArm.RIGHT, false, false);
    }

    /** The view distance is the server's: 1.20.1 does not keep the client's. */
    public static ServerboundClientInformationPacket of(ServerPlayer player) {
        return new ServerboundClientInformationPacket(player.getLanguage(), player.server.getPlayerList().getViewDistance(), player.getChatVisibility(), player.canChatInColor(),
                player.getEntityData().get(Player.DATA_PLAYER_MODE_CUSTOMISATION), player.getMainArm(), player.isTextFilteringEnabled(), player.allowsListing());
    }
}
