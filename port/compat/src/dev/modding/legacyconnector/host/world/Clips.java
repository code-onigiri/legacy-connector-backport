package dev.modding.legacyconnector.host.world;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class Clips {
    private Clips() {
    }

    /** A ray that asks the shapes of the blocks in the given context; 1.20.1 makes the context from an entity. */
    public static ClipContext of(Vec3 from, Vec3 to, ClipContext.Block block, ClipContext.Fluid fluid, CollisionContext context) {
        ClipContext clip = new ClipContext(from, to, block, fluid, null);
        clip.collisionContext = context;
        return clip;
    }
}
