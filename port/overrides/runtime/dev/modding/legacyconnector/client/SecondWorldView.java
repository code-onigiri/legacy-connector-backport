package dev.modding.legacyconnector.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.modding.legacyconnector.v1_7_10.client.RenderContext;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

/**
 * Views of the client level that legacy code draws itself. A single block layer is drawn with the game's compiled chunks. A whole view (a camera
 * monitor) is not drawn: it needs a renderer of its own for 1.20.1's chunk graph.
 */
public final class SecondWorldView {
    /** Block layers in 1.12's order ({@code BlockRenderLayer}): solid, cutout mipped, cutout, translucent. */
    public static final int SOLID = 0, CUTOUT_MIPPED = 1, CUTOUT = 2, TRANSLUCENT = 3;

    private static final List<SectionDirtyListener> DIRTY_LISTENERS = new CopyOnWriteArrayList<>();
    private static boolean drawing;
    private static boolean failureLogged;

    private SecondWorldView() {
    }

    public interface ModView {
        boolean collect(Vec3 camera, Frustum frustum, List<ChunkRenderDispatcher.RenderChunk> game, List<DetachedSection> own);
    }

    /** Hears every section the game marks dirty: legacy renderers that keep render chunks of their own mark theirs. */
    public interface SectionDirtyListener {
        void sectionDirty(int sectionX, int sectionY, int sectionZ, boolean immediate);
    }

    /** The number of layers drawn: 0 without a level, for another world and outside a legacy frame. */
    public static int drawLayer(int layer, Entity camera, double partialTicks) {
        if (!RenderSystem.isOnRenderThread() || drawing || camera == null) return 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.levelRenderer == null || camera.level() != mc.level) return 0;
        RenderType type = switch (layer) {
            case SOLID -> RenderType.solid();
            case CUTOUT_MIPPED -> RenderType.cutoutMipped();
            case CUTOUT -> RenderType.cutout();
            case TRANSLUCENT -> RenderType.translucent();
            default -> null;
        };
        if (type == null) return 0;
        // what the legacy code drew before this pass (the stencil mask of a portal) reaches the target first
        RenderContext.flushPending();
        Matrix4f modelView = new Matrix4f(), projection = new Matrix4f();
        if (!RenderContext.legacyViewMatrices(modelView, projection)) return 0;
        PoseStack pose = new PoseStack();
        pose.last().pose().set(modelView);
        drawing = true;
        try {
            mc.levelRenderer.renderChunkLayer(type, pose, Mth.lerp(partialTicks, camera.xOld, camera.getX()), Mth.lerp(partialTicks, camera.yOld, camera.getY()),
                    Mth.lerp(partialTicks, camera.zOld, camera.getZ()), projection);
            return 1;
        } catch (RuntimeException e) {
            failed("A legacy second world view could not draw its terrain", e);
            return 0;
        } finally {
            drawing = false;
        }
    }

    public static boolean drawingWholeView() {
        return false;
    }

    public static boolean renderWorld(Entity camera, float partialTick, RenderTarget target) {
        return false;
    }

    public static boolean renderWorld(Entity camera, float partialTick, RenderTarget target, ModView modView) {
        return false;
    }

    public static void addSectionDirtyListener(SectionDirtyListener listener) {
        if (!DIRTY_LISTENERS.contains(listener)) DIRTY_LISTENERS.add(listener);
    }

    public static void sectionDirty(int sectionX, int sectionY, int sectionZ, boolean immediate) {
        for (SectionDirtyListener listener : DIRTY_LISTENERS) {
            try {
                listener.sectionDirty(sectionX, sectionY, sectionZ, immediate);
            } catch (RuntimeException e) {
                failed("A legacy renderer failed to hear a changed section", e);
            }
        }
    }

    /** The game's chunk at the block origin, or null when that place is outside the game's grid. */
    public static ChunkRenderDispatcher.RenderChunk gameSectionAt(int x, int y, int z) {
        var renderer = Minecraft.getInstance().levelRenderer;
        if (renderer == null || renderer.viewArea == null) return null;
        var chunk = renderer.viewArea.getRenderChunkAt(new BlockPos(x, y, z));
        if (chunk == null) return null;
        BlockPos origin = chunk.getOrigin();
        return origin.getX() == x && origin.getY() == y && origin.getZ() == z ? chunk : null;
    }

    /** The game's compiled chunk at the block origin, or null: outside the grid, or not compiled yet. */
    public static ChunkRenderDispatcher.CompiledChunk gameCompiledAt(int x, int y, int z) {
        var chunk = gameSectionAt(x, y, z);
        var compiled = chunk == null ? null : chunk.getCompiledChunk();
        return compiled == ChunkRenderDispatcher.CompiledChunk.UNCOMPILED ? null : compiled;
    }

    private static void failed(String message, RuntimeException e) {
        if (failureLogged) return;
        failureLogged = true;
        LoggerFactory.getLogger("LegacyConnector/SecondView").warn(message, e);
    }
}
