package legacyconnector.v1_7_10.net.minecraft.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TessellatorCountTest {
    /** As GTNHLib's DirectTessellator: the vertices go to its own buffer and it counts them in the inherited field. */
    private static final class OwnBuffer extends Tessellator {
        @Override
        public void addVertex(double x, double y, double z) {
            vertexCount++;
        }
    }

    @Test
    void aSubclassWithItsOwnVerticesKeepsItsCount() {
        Tessellator t = new OwnBuffer();
        for (int i = 0; i < 4; i++) t.addVertex(i, 0, 0);
        assertEquals(4, Tessellator.mcc$get$vertexCount(t));
    }

    @Test
    void theTessellatorCountsWhatItRecorded() {
        Tessellator t = new Tessellator();
        t.vertexCount = 99;
        assertEquals(0, Tessellator.mcc$get$vertexCount(t));
        t.startDrawingQuads();
        for (int i = 0; i < 4; i++) t.addVertex(i, 0, 0);
        assertEquals(4, Tessellator.mcc$get$vertexCount(t));
        t.mcc$reset();
    }
}
