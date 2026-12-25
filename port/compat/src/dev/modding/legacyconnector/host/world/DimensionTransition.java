package dev.modding.legacyconnector.host.world;

import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;

/** Where 1.21.1 sends an entity; Forge 1.20.1 asks an {@link ITeleporter} for it. */
public record DimensionTransition(ServerLevel newLevel, Vec3 pos, Vec3 speed, float yRot, float xRot, boolean missingRespawnBlock,
        PostDimensionTransition postDimensionTransition) {
    @FunctionalInterface
    public interface PostDimensionTransition {
        void onTransition(Entity entity);
    }

    public static final PostDimensionTransition DO_NOTHING = entity -> {
    };

    public DimensionTransition(ServerLevel newLevel, Vec3 pos, Vec3 speed, float yRot, float xRot, PostDimensionTransition post) {
        this(newLevel, pos, speed, yRot, xRot, false, post);
    }

    /** {@code Entity.changeDimension}: the entity in the other level, or null when it did not go. */
    public static Entity travel(Entity entity, DimensionTransition to) {
        Entity moved = entity.changeDimension(to.newLevel, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity e, ServerLevel level, Function<ServerLevel, PortalInfo> vanilla) {
                return new PortalInfo(to.pos, to.speed, to.yRot, to.xRot);
            }

            /** Without the obsidian platform of the End. */
            @Override
            public Entity placeEntity(Entity e, ServerLevel from, ServerLevel level, float yaw, Function<Boolean, Entity> place) {
                return place.apply(false);
            }

            @Override
            public boolean playTeleportSound(ServerPlayer player, ServerLevel from, ServerLevel level) {
                return false;
            }
        });
        if (moved != null) to.postDimensionTransition.onTransition(moved);
        return moved;
    }
}
