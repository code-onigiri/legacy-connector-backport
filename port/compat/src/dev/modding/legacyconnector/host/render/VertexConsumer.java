package dev.modding.legacyconnector.host.render;

/**
 * The supertype of a consumer that is written with 1.21.1's methods: 1.20.1's lead to them. {@code endVertex()} is left to the class, as nothing in
 * 1.21.1's source says what it has to do: a consumer around another one passes it on.
 */
public interface VertexConsumer extends com.mojang.blaze3d.vertex.VertexConsumer {
    com.mojang.blaze3d.vertex.VertexConsumer addVertex(float x, float y, float z);

    com.mojang.blaze3d.vertex.VertexConsumer setColor(int r, int g, int b, int a);

    com.mojang.blaze3d.vertex.VertexConsumer setUv(float u, float v);

    com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u, int v);

    com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u, int v);

    com.mojang.blaze3d.vertex.VertexConsumer setNormal(float x, float y, float z);

    /** A whole vertex: colour as ARGB, overlay and light packed. */
    default void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        addVertex(x, y, z);
        color(color);
        setUv(u, v);
        overlayCoords(overlay);
        uv2(light);
        setNormal(nx, ny, nz);
        endVertex();
    }

    @Override
    default void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        addVertex(x, y, z, net.minecraft.util.FastColor.ARGB32.color((int) (a * 255), (int) (r * 255), (int) (g * 255), (int) (b * 255)), u, v, overlay, light, nx, ny, nz);
    }

    @Override
    default com.mojang.blaze3d.vertex.VertexConsumer vertex(double x, double y, double z) {
        return addVertex((float) x, (float) y, (float) z);
    }

    @Override
    default com.mojang.blaze3d.vertex.VertexConsumer color(int r, int g, int b, int a) {
        return setColor(r, g, b, a);
    }

    @Override
    default com.mojang.blaze3d.vertex.VertexConsumer uv(float u, float v) {
        return setUv(u, v);
    }

    @Override
    default com.mojang.blaze3d.vertex.VertexConsumer overlayCoords(int u, int v) {
        return setUv1(u, v);
    }

    @Override
    default com.mojang.blaze3d.vertex.VertexConsumer uv2(int u, int v) {
        return setUv2(u, v);
    }

    @Override
    default com.mojang.blaze3d.vertex.VertexConsumer normal(float x, float y, float z) {
        return setNormal(x, y, z);
    }

    @Override
    default void defaultColor(int r, int g, int b, int a) {
    }

    @Override
    default void unsetDefaultColor() {
    }
}
