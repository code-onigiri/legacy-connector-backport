package dev.modding.legacyconnector.client;

/**
 * A render chunk that a mod keeps outside the game's grid. It is never drawn here: {@link SecondWorldView#renderWorld} draws no whole view on
 * 1.20.1, so the chunk only has to be there for the code that keeps it.
 */
public final class DetachedSection {
    private DetachedSection() {
    }

    public static DetachedSection create(Object owner, int x, int y, int z) {
        return new DetachedSection();
    }

    public void moveTo(int x, int y, int z) {
    }

    public void markDirty() {
    }

    public void release() {
    }

    /** Nothing compiles it here. */
    public net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.CompiledChunk compiled() {
        return null;
    }
}
