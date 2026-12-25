package dev.modding.legacyconnector.host.network;

import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.network.protocol.status.ClientStatusPacketListener;

public final class Connections {
    private Connections() {
    }

    /** Asks a server for its status; 1.21.1 has a method for both steps. */
    public static void status(Connection connection, String host, int port, ClientStatusPacketListener listener) {
        connection.setListener(listener);
        connection.send(new ClientIntentionPacket(host, port, ConnectionProtocol.STATUS));
    }
}
