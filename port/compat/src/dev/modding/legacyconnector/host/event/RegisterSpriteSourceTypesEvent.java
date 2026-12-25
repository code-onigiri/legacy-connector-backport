package dev.modding.legacyconnector.host.event;

import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Forge 1.20.1 has no event for the types of atlas sources, but they are a map that is read when an atlas file is. */
public class RegisterSpriteSourceTypesEvent extends Event implements IModBusEvent {
    public void register(ResourceLocation id, SpriteSourceType type) {
        SpriteSources.TYPES.put(id, type);
    }
}
