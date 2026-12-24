package dev.modding.legacyconnector.host.event;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/** NeoForge's events around {@code Entity.tick}, posted by {@code EntityTickServerMixin}, {@code EntityTickClientMixin} and {@code EntityRideTickMixin}. */
public abstract class EntityTickEvent extends EntityEvent {
    protected EntityTickEvent(Entity entity) {
        super(entity);
    }

    public static void around(Entity entity, Runnable tick) {
        if (MinecraftForge.EVENT_BUS.post(new Pre(entity))) return;
        tick.run();
        MinecraftForge.EVENT_BUS.post(new Post(entity));
    }

    @Cancelable
    public static class Pre extends EntityTickEvent {
        public Pre(Entity entity) {
            super(entity);
        }
    }

    public static class Post extends EntityTickEvent {
        public Post(Entity entity) {
            super(entity);
        }
    }
}
