package dev.modding.legacyconnector.host.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.levelgen.feature.configurations.EndGatewayConfiguration;
import net.minecraft.world.phys.Vec3;

public final class Gateways {
    private Gateways() {
    }

    /** Where the gateway leads; makes the exit when there is none yet. In 1.20.1 this is a part of {@code teleportEntity}. */
    public static Vec3 exit(TheEndGatewayBlockEntity gateway, ServerLevel level, BlockPos pos) {
        if (gateway.exitPortal == null && level.dimension() == Level.END) {
            BlockPos exit = TheEndGatewayBlockEntity.findOrCreateValidTeleportPos(level, pos).above(10);
            TheEndGatewayBlockEntity.spawnGatewayPortal(level, exit, EndGatewayConfiguration.knownExit(pos, false));
            gateway.exitPortal = exit;
            gateway.setChanged();
        }
        if (gateway.exitPortal == null) return null;
        return Vec3.atBottomCenterOf(gateway.exactTeleport ? gateway.exitPortal : TheEndGatewayBlockEntity.findExitPosition(level, gateway.exitPortal));
    }

    /** {@code EndPlatformFeature.createEndPlatform}: five by five blocks of obsidian under {@code at} and air for three above it. */
    public static void endPlatform(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.core.BlockPos at, boolean dropBlocks) {
        for (var p : net.minecraft.core.BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 2, 2))) {
            var block = p.getY() < at.getY() ? net.minecraft.world.level.block.Blocks.OBSIDIAN : net.minecraft.world.level.block.Blocks.AIR;
            if (level.getBlockState(p).is(block)) continue;
            if (dropBlocks) level.destroyBlock(p, true, null);
            level.setBlock(p, block.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
    }
}
