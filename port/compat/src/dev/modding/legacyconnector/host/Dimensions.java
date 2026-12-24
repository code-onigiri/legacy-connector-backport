package dev.modding.legacyconnector.host;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraftforge.event.entity.EntityEvent;

/** Dimensions with an eye height, as all have in 1.21.1. In 1.20.1 the entity answers that itself, and the size event has it as a value of its own. */
public final class Dimensions extends EntityDimensions {
    private final float eyeHeight;

    private Dimensions(EntityDimensions size, float eyeHeight) {
        super(size.width, size.height, size.fixed);
        this.eyeHeight = eyeHeight;
    }

    public static EntityDimensions withEyeHeight(EntityDimensions size, float eyeHeight) {
        return new Dimensions(size, eyeHeight);
    }

    /** Without one given, the share of the height that both versions start from. */
    public static float eyeHeight(EntityDimensions size) {
        return size instanceof Dimensions d ? d.eyeHeight : size.height * 0.85f;
    }

    public static EntityDimensions newSize(EntityEvent.Size event) {
        return new Dimensions(event.getNewSize(), event.getNewEyeHeight());
    }

    public static void setNewSize(EntityEvent.Size event, EntityDimensions size) {
        event.setNewSize(size);
        if (size instanceof Dimensions d) event.setNewEyeHeight(d.eyeHeight);
    }

    @Override
    public EntityDimensions scale(float width, float height) {
        return fixed ? this : new Dimensions(super.scale(width, height), eyeHeight * height);
    }
}
