package dev.modding.legacyconnector.host.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;

/**
 * A buffer builder that is used as 1.21.1's: it builds one mesh from its creation on, a vertex ends where the next one starts, and
 * {@link #build} gives no mesh when there was no vertex. It takes 1.20.1's calls as well.
 */
public final class MeshBuilder extends BufferBuilder {
    private static MeshBuilder shared;

    private final Vertex vertex = new Vertex();
    private boolean open;

    MeshBuilder(int capacity) {
        super(capacity);
    }

    /** {@code new BufferBuilder(memory, mode, format)}: the memory keeps its builder, as 1.20.1 builders own theirs and never give it back. */
    public static BufferBuilder in(ByteBufferBuilder memory, VertexFormat.Mode mode, VertexFormat format) {
        return memory.builder().restart(mode, format);
    }

    /** {@code Tesselator.begin}. */
    public static BufferBuilder start(VertexFormat.Mode mode, VertexFormat format) {
        if (shared == null) shared = new MeshBuilder(1 << 18);
        return shared.restart(mode, format);
    }

    private MeshBuilder restart(VertexFormat.Mode mode, VertexFormat format) {
        if (building()) end().release();
        open = false;
        begin(mode, format);
        return this;
    }

    public static BufferBuilder.RenderedBuffer build(BufferBuilder builder) {
        return builder.endOrDiscardIfEmpty();
    }

    public static BufferBuilder.RenderedBuffer buildOrThrow(BufferBuilder builder) {
        BufferBuilder.RenderedBuffer mesh = builder.endOrDiscardIfEmpty();
        if (mesh == null) throw new IllegalStateException("BufferBuilder was empty");
        return mesh;
    }

    VertexConsumer add(float x, float y, float z) {
        finish();
        vertex.start(this, x, y, z);
        open = true;
        return this;
    }

    private void finish() {
        if (!open) return;
        // from here on the calls below are for the buffer itself
        open = false;
        vertex.endVertex();
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        finish();
        return super.vertex(x, y, z);
    }

    @Override
    public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        finish();
        super.vertex(x, y, z, r, g, b, a, u, v, overlay, light, nx, ny, nz);
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        if (!open) return super.color(r, g, b, a);
        vertex.color(r, g, b, a);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        if (!open) return super.uv(u, v);
        vertex.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        if (!open) return super.overlayCoords(u, v);
        vertex.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        if (!open) return super.uv2(u, v);
        vertex.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        if (!open) return super.normal(x, y, z);
        vertex.normal(x, y, z);
        return this;
    }

    @Override
    public void endVertex() {
        // of a vertex that 1.21.1's code started: more elements may follow in the next statement, it ends with the next vertex or the mesh
        if (!open) super.endVertex();
    }

    @Override
    public void putBulkData(ByteBuffer data) {
        finish();
        super.putBulkData(data);
    }

    @Override
    public RenderedBuffer end() {
        finish();
        return super.end();
    }

    @Override
    public RenderedBuffer endOrDiscardIfEmpty() {
        finish();
        return super.endOrDiscardIfEmpty();
    }

    /** A mesh of finished bytes; without indices the draw counts through the vertices. */
    BufferBuilder.RenderedBuffer mesh(ByteBuffer vertices, ByteBuffer indices, BufferBuilder.DrawState state) {
        if (building()) end().release();
        int size = vertices.remaining() + (indices == null ? 0 : indices.remaining());
        ensureCapacity(size);
        int at = nextElementByte;
        ByteBuffer to = buffer.duplicate();
        to.limit(at + size).position(at);
        to.put(vertices.duplicate());
        if (indices != null) to.put(indices.duplicate());
        // 1.20.1 keeps what it stores aligned to 32 bytes and counts what is not released yet
        nextElementByte = net.minecraft.util.Mth.roundToward(at + size, 32);
        renderedBufferPointer = nextElementByte;
        renderedBufferCount++;
        return this.new RenderedBuffer(at, state);
    }
}
