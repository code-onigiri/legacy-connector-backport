package dev.modding.legacyconnector.v1_7_10.client;

import dev.modding.legacyconnector.v1_7_10.bridge.BlockBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Draws the water of HydroEnergy's dams again when its level changes: the height is part of the chunk mesh, no block changes. Client thread only. */
public final class HydroEnergyWater {
    private HydroEnergyWater() {}

    /** The level of dam {@code id} went from {@code before} to {@code level}; 0 stands for a dam that is not in use, whose water is drawn whole. */
    public static void levelChanged(Object[] waterBlocks, int id, float level, float before) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || id < 0 || id >= waterBlocks.length) return;
        Object water = waterBlocks[id];
        int[] range = sections(level, before, mc.level.getMinSection(), mc.level.getMaxSection() - 1);
        int distance = mc.options.getEffectiveRenderDistance() + 1;
        int cx = SectionPos.blockToSectionCoord(mc.gameRenderer.getMainCamera().getPosition().x);
        int cz = SectionPos.blockToSectionCoord(mc.gameRenderer.getMainCamera().getPosition().z);
        for (int x = cx - distance; x <= cx + distance; x++) {
            for (int z = cz - distance; z <= cz + distance; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, false);
                if (chunk == null) continue;
                for (int y = range[0]; y <= range[1]; y++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(y));
                    if (!section.hasOnlyAir() && section.maybeHas(s -> BlockBridge.legacyBlock(s) == water)) mc.levelRenderer.setSectionDirty(x, y, z);
                }
            }
        }
    }

    /** The first and last section whose water looks different at the two levels. */
    static int[] sections(float level, float before, int lowest, int highest) {
        if (level <= 0 || before <= 0) return new int[] {lowest, highest};
        // the surface of a level at a block's upper edge belongs to that block
        int from = (int) Math.ceil(Math.min(level, before)) - 1 >> 4, to = (int) Math.floor(Math.max(level, before)) >> 4;
        return new int[] {Math.max(lowest, from), Math.min(highest, to)};
    }
}
