package dev.modding.legacyconnector.host.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;

/** Meshes from finished bytes. The bytes are copied into a 1.20.1 buffer, so the result they came in is closed here. */
public final class Meshes {
    private Meshes() {
    }

    public static BufferBuilder.DrawState state(VertexFormat format, int vertices, int indices, VertexFormat.Mode mode, VertexFormat.IndexType type) {
        return new BufferBuilder.DrawState(format, vertices, indices, mode, type, false, true);
    }

    public static BufferBuilder.RenderedBuffer of(ByteBufferBuilder.Result vertices, BufferBuilder.DrawState state) {
        BufferBuilder.RenderedBuffer mesh = vertices.memory().builder().mesh(vertices.byteBuffer(), null, state);
        vertices.close();
        return mesh;
    }

    /** The same vertices with an index buffer of their own; the mesh given is released. */
    public static BufferBuilder.RenderedBuffer withIndices(ByteBufferBuilder memory, BufferBuilder.RenderedBuffer mesh, ByteBuffer indices) {
        BufferBuilder.DrawState s = mesh.drawState();
        BufferBuilder.RenderedBuffer indexed = memory.builder().mesh(mesh.vertexBuffer(), indices,
                new BufferBuilder.DrawState(s.format(), s.vertexCount(), s.indexCount(), s.mode(), s.indexType(), false, false));
        mesh.release();
        return indexed;
    }

    /** The mesh's own index buffer, or null when the draw counts through the vertices. */
    public static ByteBuffer indexBuffer(BufferBuilder.RenderedBuffer mesh) {
        return mesh.drawState().sequentialIndex() ? null : mesh.indexBuffer();
    }
}
