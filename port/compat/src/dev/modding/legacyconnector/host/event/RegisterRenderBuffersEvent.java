package dev.modding.legacyconnector.host.event;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Adds fixed buffers to the game's buffer source. Forge 1.20.1 has no such event; {@link HostEvents} posts it in the client setup. */
public class RegisterRenderBuffersEvent extends Event implements IModBusEvent {
    public void registerRenderBuffer(RenderType type) {
        registerRenderBuffer(type, new BufferBuilder(type.bufferSize()));
    }

    public void registerRenderBuffer(RenderType type, BufferBuilder buffer) {
        if (Minecraft.getInstance().renderBuffers().bufferSource().fixedBuffers.putIfAbsent(type, buffer) != null) {
            throw new IllegalStateException("Duplicate attempt to register render buffer: " + type);
        }
    }
}
