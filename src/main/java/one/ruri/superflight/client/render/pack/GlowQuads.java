package one.ruri.superflight.client.render.pack;

import java.util.Arrays;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Collects coloured quads as triangles, ready to upload as position and colour floats. */
final class GlowQuads {
    static final int VERTEX_FLOATS = 7;
    private static final int CORNERS = 4;
    private static final int[] TRIANGLES = {0, 1, 2, 0, 2, 3};

    private final float[] quad = new float[CORNERS * VERTEX_FLOATS];
    private float[] data = new float[4096];
    private int corner;
    private int floats;

    void clear() {
        this.corner = 0;
        this.floats = 0;
    }

    float[] data() {
        return this.data;
    }

    int floats() {
        return this.floats;
    }

    void vertex(Matrix4f matrix, float x, float y, float z, int argb) {
        Vector3f position = matrix.transformPosition(x, y, z, new Vector3f());
        this.vertex(position.x, position.y, position.z, argb);
    }

    void vertex(float x, float y, float z, int argb) {
        int at = this.corner * VERTEX_FLOATS;
        this.quad[at] = x;
        this.quad[at + 1] = y;
        this.quad[at + 2] = z;
        this.quad[at + 3] = (argb >> 16 & 0xFF) / 255.0F;
        this.quad[at + 4] = (argb >> 8 & 0xFF) / 255.0F;
        this.quad[at + 5] = (argb & 0xFF) / 255.0F;
        this.quad[at + 6] = (argb >>> 24) / 255.0F;
        this.corner++;
        if (this.corner == CORNERS) {
            this.corner = 0;
            this.appendQuad();
        }
    }

    private void appendQuad() {
        int needed = this.floats + TRIANGLES.length * VERTEX_FLOATS;
        if (needed > this.data.length) {
            this.data = Arrays.copyOf(this.data, Math.max(needed, this.data.length * 2));
        }

        for (int source : TRIANGLES) {
            System.arraycopy(this.quad, source * VERTEX_FLOATS, this.data, this.floats, VERTEX_FLOATS);
            this.floats += VERTEX_FLOATS;
        }
    }
}
