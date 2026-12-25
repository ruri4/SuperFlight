package one.ruri.superflight.client.render.pack;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.ARGB;
import one.ruri.superflight.client.render.gpu.BulkVertexAccess;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

/**
 * Poses the solid pack and hands it over as one block, because single vertices are slow while a shader pack is active.
 * Render thread only. The memory is kept for the next frame and lives as long as the game.
 */
final class WornPackVertices {
    private static final @Nullable BulkVertexAccess BULK = BulkVertexAccess.bind();
    private static final int STRIDE = DefaultVertexFormat.ENTITY.getVertexSize();
    private static final int START_VERTICES = 8192;

    private final Matrix3f normalMatrix = new Matrix3f();
    private final Vector3f normal = new Vector3f();
    private Matrix4f matrix = new Matrix4f();
    private float meshNormalX;
    private float meshNormalY;
    private float meshNormalZ;
    private int packedNormal;
    private VertexConsumer out;
    private @Nullable Object writer;
    private int overlay;
    private long memory;
    private int capacity;
    private int count;

    void begin(VertexConsumer out, int overlay) {
        this.out = out;
        this.writer = BULK == null ? null : BULK.writerFor(out);
        this.overlay = overlay;
        this.count = 0;
    }

    /** Poses every following vertex. The matrix must not change until the next pose or the end. */
    void pose(Matrix4f matrix) {
        this.matrix = matrix;
        matrix.normal(this.normalMatrix);
        this.meshNormalX = Float.NaN;
    }

    void add(
            float x,
            float y,
            float z,
            float normalX,
            float normalY,
            float normalZ,
            int color,
            float u,
            float v,
            int light) {
        Matrix4f m = this.matrix;
        float atX = m.m00() * x + (m.m10() * y + (m.m20() * z + m.m30()));
        float atY = m.m01() * x + (m.m11() * y + (m.m21() * z + m.m31()));
        float atZ = m.m02() * x + (m.m12() * y + (m.m22() * z + m.m32()));
        if (normalX != this.meshNormalX || normalY != this.meshNormalY || normalZ != this.meshNormalZ) {
            this.turnNormal(normalX, normalY, normalZ);
        }

        if (this.writer == null) {
            this.out.addVertex(
                    atX, atY, atZ, color, u, v, this.overlay, light, this.normal.x, this.normal.y, this.normal.z);
            return;
        }

        if (this.count == this.capacity) {
            this.grow();
        }

        long at = this.memory + (long) this.count * STRIDE;
        MemoryUtil.memPutFloat(at, atX);
        MemoryUtil.memPutFloat(at + 4L, atY);
        MemoryUtil.memPutFloat(at + 8L, atZ);
        MemoryUtil.memPutInt(at + 12L, ARGB.toABGR(color));
        MemoryUtil.memPutFloat(at + 16L, u);
        MemoryUtil.memPutFloat(at + 20L, v);
        MemoryUtil.memPutInt(at + 24L, this.overlay);
        MemoryUtil.memPutInt(at + 28L, light);
        MemoryUtil.memPutInt(at + 32L, this.packedNormal);
        this.count++;
    }

    void end() {
        if (this.writer != null && this.count > 0) {
            BULK.push(this.writer, this.memory, this.count, DefaultVertexFormat.ENTITY);
        }

        this.out = null;
        this.writer = null;
    }

    /** Most faces are flat, so this only runs when the normal differs from the previous vertex. */
    private void turnNormal(float x, float y, float z) {
        this.meshNormalX = x;
        this.meshNormalY = y;
        this.meshNormalZ = z;
        this.normalMatrix.transform(x, y, z, this.normal).normalize();
        this.packedNormal = pack(this.normal.x) | pack(this.normal.y) << 8 | pack(this.normal.z) << 16;
    }

    /** The input is at most a rounding error longer than 1, which the cast drops. */
    private static int pack(float part) {
        return (int) (part * 127.0F) & 0xFF;
    }

    private void grow() {
        int wanted = Math.max(START_VERTICES, this.capacity * 2);
        this.memory = MemoryUtil.nmemReallocChecked(this.memory, (long) wanted * STRIDE);
        this.capacity = wanted;
    }
}
