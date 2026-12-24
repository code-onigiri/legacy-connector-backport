package dev.modding.legacyconnector.host;

import net.minecraft.client.multiplayer.ServerData;

public final class ClientHost {
    public enum ServerType {
        LAN, REALM, OTHER
    }

    private ClientHost() {
    }

    public static ServerData serverData(String name, String address, ServerType type) {
        return new ServerData(name, address, type == ServerType.LAN);
    }
}
