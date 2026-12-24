package dev.modding.legacyconnector.host.event;

import net.minecraftforge.eventbus.api.Event;

public abstract class ClientTickEvent extends Event {
    public static class Pre extends ClientTickEvent {
    }

    public static class Post extends ClientTickEvent {
    }
}
