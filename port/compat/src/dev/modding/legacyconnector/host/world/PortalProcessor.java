package dev.modding.legacyconnector.host.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/** 1.21.1's state of an entity in a portal, over the fields 1.20.1 has for it. */
public final class PortalProcessor {
    private final Entity entity;

    private PortalProcessor(Entity entity) {
        this.entity = entity;
    }

    /** Null when the entity is in no portal and has left the last one for good. */
    public static PortalProcessor of(Entity entity) {
        return entity.portalEntrancePos != null && (entity.isInsidePortal || entity.portalTime > 0) ? new PortalProcessor(entity) : null;
    }

    public boolean isInsidePortalThisTick() {
        return entity.isInsidePortal;
    }

    public void setAsInsidePortalThisTick(boolean inside) {
        entity.isInsidePortal = inside;
    }

    public int getPortalTime() {
        return entity.portalTime;
    }

    public BlockPos getEntryPosition() {
        return entity.portalEntrancePos;
    }

    public void updateEntryPosition(BlockPos pos) {
        entity.portalEntrancePos = pos;
    }
}
