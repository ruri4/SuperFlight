package one.ruri.superflight.client.render.gpu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.device.GpuDevice;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.system.MemoryUtil;

/**
 * Transient GPU buffer upload and direct-memory packing helpers.
 */
public final class GpuUploads {
    private GpuUploads() {}

    public static GpuBufferSlice uploadUniform(byte[] std140Bytes) {
        GpuDevice device = RenderSystem.getDevice();
        long align = Math.max(16L, device.getDeviceInfo().limits().minUniformOffsetAlignment());
        int padded = (std140Bytes.length + 15) & ~15;
        if (padded == 0) {
            padded = 16;
        }
        try (GpuBufferSlice.MappedView mapped = device.createCommandEncoder()
                .transientMemory()
                .allocateGpuMapped(padded, align, GpuBuffer.USAGE_UNIFORM)) {
            ByteBuffer dst = mapped.data();
            dst.position(0);
            dst.put(std140Bytes);
            for (int i = std140Bytes.length; i < padded; i++) {
                dst.put((byte) 0);
            }
            return mapped.slice();
        }
    }

    public static GpuBufferSlice uploadUniform(ByteBuffer directData) {
        GpuDevice device = RenderSystem.getDevice();
        long align = Math.max(16L, device.getDeviceInfo().limits().minUniformOffsetAlignment());
        return device.createCommandEncoder().transientMemory().uploadGpu(directData, align, GpuBuffer.USAGE_UNIFORM);
    }

    public static GpuBufferSlice uploadFloats(float[] floats, int floatCount, @GpuBuffer.Usage int usage) {
        long byteSize = (long) floatCount * 4L;
        GpuDevice device = RenderSystem.getDevice();
        try (GpuBufferSlice.MappedView mapped =
                device.createCommandEncoder().transientMemory().allocateGpuMapped(byteSize, 16L, usage)) {
            ByteBuffer dst = mapped.data();
            dst.order(ByteOrder.nativeOrder());
            dst.position(0);
            dst.asFloatBuffer().put(floats, 0, floatCount);
            return mapped.slice();
        }
    }

    public static GpuBufferSlice uploadVertexFloats(float[] floats, int floatCount) {
        return uploadFloats(floats, floatCount, GpuBuffer.USAGE_VERTEX);
    }

    public static GpuBufferSlice uploadIndexInts(int[] indices, int count) {
        long byteSize = (long) count * 4L;
        GpuDevice device = RenderSystem.getDevice();
        try (GpuBufferSlice.MappedView mapped = device.createCommandEncoder()
                .transientMemory()
                .allocateGpuMapped(byteSize, 16L, GpuBuffer.USAGE_INDEX)) {
            ByteBuffer dst = mapped.data();
            dst.order(ByteOrder.nativeOrder());
            dst.position(0);
            dst.asIntBuffer().put(indices, 0, count);
            return mapped.slice();
        }
    }

    public static GpuBufferSlice uploadIndexShorts(short[] indices, int count) {
        long byteSize = (long) count * 2L;
        GpuDevice device = RenderSystem.getDevice();
        try (GpuBufferSlice.MappedView mapped = device.createCommandEncoder()
                .transientMemory()
                .allocateGpuMapped(byteSize, 16L, GpuBuffer.USAGE_INDEX)) {
            ByteBuffer dst = mapped.data();
            dst.order(ByteOrder.nativeOrder());
            dst.position(0);
            dst.asShortBuffer().put(indices, 0, count);
            return mapped.slice();
        }
    }

    public static ByteBuffer allocDirect(int capacity) {
        return MemoryUtil.memAlloc(capacity).order(ByteOrder.nativeOrder());
    }

    public static byte[] packFloats(float... values) {
        int paddedFloats = ((values.length + 3) / 4) * 4;
        byte[] out = new byte[paddedFloats * 4];
        ByteBuffer bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : values) {
            bb.putFloat(v);
        }
        return out;
    }
}
