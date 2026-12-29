package dev.modding.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ClientArraysTest {
    private static final int FLOAT = 0x1406, BYTE = 0x1400, UNSIGNED_SHORT = 0x1403;

    @AfterEach
    void reset() {
        ClientArrays.bindVertexArray(0);
        ClientArrays.clientActiveTexture(0x84C0);
        for (int array : new int[] {ClientArrays.VERTEX_ARRAY, ClientArrays.NORMAL_ARRAY, ClientArrays.TEXTURE_COORD_ARRAY}) ClientArrays.enable(array, false);
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, 0);
        ClientArrays.bind(ClientArrays.GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    private static int floats(float... values) {
        int id = ClientArrays.genBuffer();
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, id);
        ClientArrays.data(ClientArrays.GL_ARRAY_BUFFER, FloatBuffer.wrap(values));
        return id;
    }

    /** One mesh as GTNHLib sets it up: its arrays and its index buffer belong to the vertex array object. */
    private static void mesh(int vao, float x, int... indices) {
        ClientArrays.bindVertexArray(vao);
        floats(x, 0, 0);
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, FLOAT, 12, 0);
        ClientArrays.enable(ClientArrays.VERTEX_ARRAY, true);
        ByteBuffer data = ByteBuffer.allocate(indices.length * 2).order(ByteOrder.nativeOrder());
        for (int i : indices) data.putShort((short) i);
        ClientArrays.bind(ClientArrays.GL_ELEMENT_ARRAY_BUFFER, ClientArrays.genBuffer());
        ClientArrays.data(ClientArrays.GL_ELEMENT_ARRAY_BUFFER, data.flip());
        ClientArrays.bindVertexArray(0);
    }

    @Test
    void aVertexArrayKeepsItsArraysAndIndexBuffer() {
        mesh(101, 1, 0, 1, 2);
        mesh(102, 2, 2, 1, 0);
        assertFalse(ClientArrays.hasArray(ClientArrays.VERTEX_ARRAY), "nothing leaks into the default object");
        assertEquals(0, ClientArrays.boundId(ClientArrays.GL_ELEMENT_ARRAY_BUFFER));

        ClientArrays.bindVertexArray(101);
        assertEquals(1, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 0));
        assertArrayEquals(new int[] {0, 1, 2}, ClientArrays.indicesOf(3, UNSIGNED_SHORT, 0));
        ClientArrays.bindVertexArray(102);
        assertEquals(2, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 0));
        assertArrayEquals(new int[] {2, 1, 0}, ClientArrays.indicesOf(3, UNSIGNED_SHORT, 0));

        ClientArrays.deleteVertexArray(102);
        assertFalse(ClientArrays.hasArray(ClientArrays.VERTEX_ARRAY), "deleting the bound object goes back to the default one");
    }

    @Test
    void lightmapCoordinatesDoNotReplaceTheTextureCoordinates() {
        floats(0.25F, 0.5F);
        ClientArrays.setPointer(ClientArrays.TEXTURE_COORD_ARRAY, 2, FLOAT, 8, 0);
        ClientArrays.enable(ClientArrays.TEXTURE_COORD_ARRAY, true);
        ClientArrays.clientActiveTexture(0x84C1);
        floats(240, 240);
        ClientArrays.setPointer(ClientArrays.TEXTURE_COORD_ARRAY, 2, FLOAT, 8, 0);
        ClientArrays.enable(ClientArrays.TEXTURE_COORD_ARRAY, false);
        ClientArrays.clientActiveTexture(0x84C0);
        assertEquals(0.25F, ClientArrays.arrayValue(ClientArrays.TEXTURE_COORD_ARRAY, 0, 0));
        assertEquals(0.5F, ClientArrays.arrayValue(ClientArrays.TEXTURE_COORD_ARRAY, 0, 1));
    }

    @Test
    void byteNormalsAreNormalised() {
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, ClientArrays.genBuffer());
        ClientArrays.data(ClientArrays.GL_ARRAY_BUFFER, ByteBuffer.wrap(new byte[] {127, 0, -128, 0}));
        ClientArrays.setPointer(ClientArrays.NORMAL_ARRAY, 3, BYTE, 4, 0);
        ClientArrays.enable(ClientArrays.NORMAL_ARRAY, true);
        assertEquals(1, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 0, 0));
        assertEquals(-1, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 0, 2));
    }

    @Test
    void partOfABufferCanBeReplaced() {
        floats(1, 2, 3);
        assertTrue(ClientArrays.subData(ClientArrays.GL_ARRAY_BUFFER, 4, FloatBuffer.wrap(new float[] {9})));
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, FLOAT, 12, 0);
        ClientArrays.enable(ClientArrays.VERTEX_ARRAY, true);
        assertEquals(1, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 0));
        assertEquals(9, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 1));
        assertEquals(3, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 2));
    }
}
