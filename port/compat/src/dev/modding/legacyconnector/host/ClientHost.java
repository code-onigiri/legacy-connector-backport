package dev.modding.legacyconnector.host;

import java.net.UnknownHostException;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class ClientHost {
    public enum ServerType {
        LAN, REALM, OTHER
    }

    /** What 1.21.1 records of a ping in the server's data. */
    public enum ServerState {
        INITIAL, PINGING, UNREACHABLE, INCOMPATIBLE, SUCCESSFUL
    }

    private static final Map<ServerData, ServerState> STATES = Collections.synchronizedMap(new WeakHashMap<>());

    private ClientHost() {
    }

    public static ServerData serverData(String name, String address, ServerType type) {
        return new ServerData(name, address, type == ServerType.LAN);
    }

    public static void toggleDebug(net.minecraft.client.Options options) {
        options.renderDebug = !options.renderDebug;
    }

    public static boolean serverPaused(net.minecraft.server.MinecraftServer server) {
        return !server.isDedicatedServer() && server instanceof net.minecraft.client.server.IntegratedServer integrated && integrated.paused;
    }

    /** The pinger of 1.20.1 does not tell when the answer is there: {@link #state} finds it in the data, so {@code answered} is not run. */
    public static void ping(ServerStatusPinger pinger, ServerData server, Runnable save, Runnable answered) throws UnknownHostException {
        STATES.put(server, ServerState.PINGING);
        pinger.pingServer(server, save);
    }

    public static void setState(ServerData server, ServerState state) {
        STATES.put(server, state);
    }

    public static ServerState state(ServerData server) {
        ServerState state = STATES.getOrDefault(server, server.pinged ? ServerState.PINGING : ServerState.INITIAL);
        if (state != ServerState.PINGING) return state;
        // the ping is negative until the answer is there
        if (server.ping >= 0L) return server.protocol == SharedConstants.getCurrentVersion().getProtocolVersion() ? ServerState.SUCCESSFUL : ServerState.INCOMPATIBLE;
        return server.motd != null && server.motd.getContents() instanceof TranslatableContents t && t.getKey().startsWith("multiplayer.status.cannot_")
                ? ServerState.UNREACHABLE : ServerState.PINGING;
    }

    /** Whether the first loading of the resources is over. */
    public static boolean loaded(net.minecraft.client.Minecraft mc) {
        return !(mc.getOverlay() instanceof net.minecraft.client.gui.screens.LoadingOverlay) || mc.screen != null || mc.level != null;
    }

    public static net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess book(java.util.List<? extends net.minecraft.network.chat.FormattedText> pages) {
        return new net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess() {
            @Override
            public int getPageCount() {
                return pages.size();
            }

            @Override
            public net.minecraft.network.chat.FormattedText getPageRaw(int page) {
                return pages.get(page);
            }
        };
    }

    public static void close(net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess access) {
        try {
            access.close();
        } catch (java.io.IOException e) {
            org.slf4j.LoggerFactory.getLogger("Legacy Connector").warn("Failed to unlock the access to level {}", access.getLevelId(), e);
        }
    }
}
