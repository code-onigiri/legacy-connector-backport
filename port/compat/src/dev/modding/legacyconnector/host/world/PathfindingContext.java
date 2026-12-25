package dev.modding.legacyconnector.host.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** What a mob looks at when it asks how to walk on a block. */
public record PathfindingContext(BlockGetter level, Mob mob) {
    public BlockPathTypes getPathTypeFromState(int x, int y, int z) {
        return WalkNodeEvaluator.getBlockPathTypeStatic(level, new BlockPos.MutableBlockPos(x, y, z));
    }
}
