package dev.modding.legacyconnector.host;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** 1.21.1 identifies an attribute modifier by a ResourceLocation, 1.20.1 by a UUID: the UUID is derived from the id, the name keeps it. */
public final class Modifiers {
    private Modifiers() {
    }

    private static UUID uuid(ResourceLocation id) {
        return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static AttributeModifier create(ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        return new AttributeModifier(uuid(id), id.toString(), amount, operation);
    }

    /** The id {@link #create} was given, or one made of the UUID for a modifier of another mod or of the game. */
    public static ResourceLocation id(AttributeModifier modifier) {
        ResourceLocation id = ResourceLocation.tryParse(modifier.getName());
        return id != null && uuid(id).equals(modifier.getId()) ? id : new ResourceLocation("minecraft", modifier.getId().toString());
    }

    public static AttributeModifier get(AttributeInstance attribute, ResourceLocation id) {
        AttributeModifier made = attribute.getModifier(uuid(id));
        if (made != null) return made;
        for (AttributeModifier m : attribute.getModifiers()) if (id(m).equals(id)) return m;
        return null;
    }

    public static boolean remove(AttributeInstance attribute, ResourceLocation id) {
        AttributeModifier modifier = get(attribute, id);
        if (modifier == null) return false;
        attribute.removeModifier(modifier);
        return true;
    }

    public static void addOrUpdate(AttributeInstance attribute, AttributeModifier modifier) {
        attribute.removeModifier(modifier.getId());
        attribute.addTransientModifier(modifier);
    }
}
