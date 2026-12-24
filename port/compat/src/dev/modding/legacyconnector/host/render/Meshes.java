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

    /** The quads in drawing order for {@code sorting}, as an index buffer; the mesh given is released. Other modes stay as they are. */
    public static BufferBuilder.RenderedBuffer sorted(ByteBufferBuilder memory, BufferBuilder.RenderedBuffer mesh, com.mojang.blaze3d.vertex.VertexSorting sorting) {
        BufferBuilder.DrawState s = mesh.drawState();
        if (s.mode() != VertexFormat.Mode.QUADS || sorting == null) return mesh;
        ByteBuffer v = mesh.vertexBuffer();
        int size = s.format().getVertexSize(), quads = s.vertexCount() / 4;
        int at = v.position() + dev.modding.legacyconnector.host.Rendering.offset(s.format(), com.mojang.blaze3d.vertex.DefaultVertexFormat.ELEMENT_POSITION);
        org.joml.Vector3f[] centres = new org.joml.Vector3f[quads];
        for (int q = 0; q < quads; q++) {
            int a = at + q * 4 * size, c = a + 2 * size;
            centres[q] = new org.joml.Vector3f((v.getFloat(a) + v.getFloat(c)) / 2.0F, (v.getFloat(a + 4) + v.getFloat(c + 4)) / 2.0F,
                    (v.getFloat(a + 8) + v.getFloat(c + 8)) / 2.0F);
        }
        boolean shorts = s.indexType() == VertexFormat.IndexType.SHORT;
        ByteBuffer indices = ByteBuffer.allocateDirect(quads * 6 * s.indexType().bytes).order(java.nio.ByteOrder.nativeOrder());
        for (int q : sorting.sort(centres)) {
            for (int corner : QUAD) {
                if (shorts) indices.putShort((short) (q * 4 + corner));
                else indices.putInt(q * 4 + corner);
            }
        }
        indices.flip();
        return withIndices(memory, mesh, indices);
    }

    private static final int[] QUAD = {0, 1, 2, 2, 3, 0};

    /** {@code RenderType.draw(MeshData)}. */
    public static void draw(net.minecraft.client.renderer.RenderType type, BufferBuilder.RenderedBuffer mesh) {
        type.setupRenderState();
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
        type.clearRenderState();
    }
}
