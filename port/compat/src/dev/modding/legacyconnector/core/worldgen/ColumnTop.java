package dev.modding.legacyconnector.core.worldgen;

import net.minecraft.world.level.LevelReader;

/** Where to start looking for the surface of a column in a chunk that is being generated. */
public final class ColumnTop {
    private ColumnTop() {
    }

    /**
     * The top y of the highest section of the chunk that holds a block. Everything above is air, and a generator that asks for the height once per
     * block (Et Futurum's coarse dirt) would read those hundreds of blocks each time. The chunk must be readable, see {@link RegionChunks}.
     */
    public static int of(LevelReader level, int x, int z) {
        return level.getChunk(x >> 4, z >> 4).getHighestSectionPosition() + 15;
    }
}
