package dev.modding.legacyconnector.host.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * One vertex on its way into a consumer. 1.21.1 takes the parts of a vertex in any order; a 1.20.1 buffer drops what does not come in the order of its
 * format. The parts are kept until {@link #endVertex()}, which the converter puts at the end of the chain of calls, and then go out in order.
 */
public final class Vertex implements VertexConsumer {
    private static final int COLOR = 1, UV = 2, OVERLAY = 4, LIGHT = 8, NORMAL = 16;

    private VertexConsumer out;
    private float x, y, z, u, v, nx, ny, nz;
    private int r, g, b, a, ou, ov, lu, lv, has;

    Vertex start(VertexConsumer out, float x, float y, float z) {
        this.out = out;
        this.x = x;
        this.y = y;
        this.z = z;
        has = 0;
        return this;
    }

    /** 1.21.1's {@code addVertex}. */
    public static VertexConsumer add(VertexConsumer out, float x, float y, float z) {
        return out instanceof MeshBuilder b ? b.add(x, y, z) : new Vertex().start(out, x, y, z);
    }

    public static VertexConsumer add(VertexConsumer out, Vector3f at) {
        return add(out, at.x, at.y, at.z);
    }

    public static VertexConsumer add(VertexConsumer out, Matrix4f pose, float x, float y, float z) {
        Vector3f at = pose.transformPosition(x, y, z, new Vector3f());
        return add(out, at.x, at.y, at.z);
    }

    public static VertexConsumer add(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z) {
        return add(out, pose.pose(), x, y, z);
    }

    public static VertexConsumer add(VertexConsumer out, PoseStack.Pose pose, Vector3f at) {
        return add(out, pose.pose(), at.x, at.y, at.z);
    }

    /** A whole vertex: colour as ARGB, overlay and light packed. */
    public static void add(VertexConsumer out, float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        add(out, x, y, z).color(color).uv(u, v).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
    }

    /** A normal as the pose turns it. */
    public static VertexConsumer normal(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z) {
        Vector3f n = pose.normal().transform(x, y, z, new Vector3f());
        return out.normal(n.x, n.y, n.z);
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        endVertex();
        return start(out, (float) x, (float) y, (float) z);
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        this.r = r;
        this.g = g;
        this.b = b;
        this.a = a;
        has |= COLOR;
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        this.u = u;
        this.v = v;
        has |= UV;
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        ou = u;
        ov = v;
        has |= OVERLAY;
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        lu = u;
        lv = v;
        has |= LIGHT;
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        nx = x;
        ny = y;
        nz = z;
        has |= NORMAL;
        return this;
    }

    @Override
    public void endVertex() {
        out.vertex(x, y, z);
        if (out instanceof BufferBuilder buffer) {
            if ((has & COLOR) == 0) r = g = b = a = 255;
            for (VertexFormatElement e = buffer.currentElement(); e.getUsage() != VertexFormatElement.Usage.POSITION; e = buffer.currentElement()) {
                switch (e.getUsage()) {
                    case COLOR -> buffer.color(r, g, b, a);
                    case NORMAL -> buffer.normal((has & NORMAL) != 0 ? nx : 0, (has & NORMAL) != 0 ? ny : 1, (has & NORMAL) != 0 ? nz : 0);
                    case UV -> {
                        if (e.getIndex() == 0) buffer.uv((has & UV) != 0 ? u : 0, (has & UV) != 0 ? v : 0);
                        else if (e.getIndex() == 1) buffer.overlayCoords((has & OVERLAY) != 0 ? ou : 0, (has & OVERLAY) != 0 ? ov : 10);
                        else buffer.uv2((has & LIGHT) != 0 ? lu : 240, (has & LIGHT) != 0 ? lv : 240);
                    }
                    default -> buffer.nextElement();
                }
                if (buffer.currentElement() == e) buffer.nextElement();
            }
        } else {
            if ((has & COLOR) != 0) out.color(r, g, b, a);
            if ((has & UV) != 0) out.uv(u, v);
            if ((has & OVERLAY) != 0) out.overlayCoords(ou, ov);
            if ((has & LIGHT) != 0) out.uv2(lu, lv);
            if ((has & NORMAL) != 0) out.normal(nx, ny, nz);
        }
        out.endVertex();
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
        out.defaultColor(r, g, b, a);
    }

    @Override
    public void unsetDefaultColor() {
        out.unsetDefaultColor();
    }

    public static PoseStack.Pose copy(PoseStack.Pose pose) {
        return new PoseStack.Pose(new Matrix4f(pose.pose()), new org.joml.Matrix3f(pose.normal()));
    }
}
