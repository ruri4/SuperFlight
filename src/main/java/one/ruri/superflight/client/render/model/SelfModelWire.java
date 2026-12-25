package one.ruri.superflight.client.render.model;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.Arrays;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public final class SelfModelWire {
    private static final Logger LOG = ModLog.forClass(SelfModelWire.class);
    private static final int LINE_STRIDE_FLOATS = 4;
    private static final int MAX_LINE_FLOATS = 1048576;
    private static final int UBO_FLOATS = 20;
    private static final VertexFormat FORMAT =
            VertexFormat.builder(0).addAttribute("aPos", GpuFormat.RGBA32_FLOAT).build();
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout("SelfWireParams");
    private static final RenderPipeline PIPELINE = MachPipelines.create3DPipeline(
            "self_wire",
            "core/mach_self_wire",
            "core/mach_self_wire",
            FORMAT,
            PrimitiveTopology.DEBUG_LINES,
            null,
            MachPipelines.BLEND_ONE_ONE,
            false,
            UBO_LAYOUT);
    private static final Matrix3f viewToWorld = new Matrix3f();
    private static final Vector3f upAxis = new Vector3f(0.0F, 1.0F, 0.0F);
    private static final Vector3f scratch = new Vector3f();
    private static float[] lineData = new float[4096];
    private static int lineFloats;
    private static float progress;
    private static boolean open;
    private static double originX;
    private static double originY;
    private static double originZ;
    private static long lastLogNanos;

    public static void begin(
            float progress,
            Matrix3f viewToWorldMatrix,
            Quaternionf worldToModel,
            Vector3f modelUp,
            double ox,
            double oy,
            double oz) {
        SelfModelWire.progress = Math.clamp(progress, 0.0F, 1.0F);
        viewToWorld.set(viewToWorldMatrix);
        upAxis.set(modelUp == null ? new Vector3f(0.0F, 1.0F, 0.0F) : modelUp);
        originX = ox;
        originY = oy;
        originZ = oz;
        lineFloats = 0;
        open = true;
    }

    public static void endCapture() {
        open = false;
    }

    public static boolean hasGeometry() {
        return lineFloats >= LINE_STRIDE_FLOATS * 2;
    }

    // Appends one wire vertex in model space; the fourth channel carries the world height used by the dissolve
    // gradient.
    public static void addVertex(float x, float y, float z) {
        if (!open || lineFloats + LINE_STRIDE_FLOATS > MAX_LINE_FLOATS) {
            return;
        }

        if (lineFloats + LINE_STRIDE_FLOATS > lineData.length) {
            lineData = Arrays.copyOf(
                    lineData,
                    Math.max(lineFloats + LINE_STRIDE_FLOATS, Math.min(MAX_LINE_FLOATS, lineData.length * 2)));
        }

        scratch.set(x, y, z);
        viewToWorld.transform(scratch);
        float height = (float) ((scratch.x - originX) * upAxis.x
                + (scratch.y - originY) * upAxis.y
                + (scratch.z - originZ) * upAxis.z);
        lineData[lineFloats++] = x;
        lineData[lineFloats++] = y;
        lineData[lineFloats++] = z;
        lineData[lineFloats++] = Math.clamp(height * 0.5F + 0.5F, 0.0F, 1.0F);
    }

    public static void draw(float partialTick, double gameTime) {
        if (!hasGeometry()) {
            return;
        }

        float time = (float) ((gameTime + partialTick) * 0.05);
        int lineVertices = lineFloats / LINE_STRIDE_FLOATS;
        GpuBufferSlice vbo = GpuUploads.uploadVertexFloats(lineData, lineFloats);
        float[] uboFloats = new float[UBO_FLOATS];
        FabricClientBridge.lastProjectionMatrix().get(uboFloats, 0);
        uboFloats[16] = progress;
        uboFloats[17] = time;
        GpuBufferSlice ubo = GpuUploads.uploadUniform(GpuUploads.packFloats(uboFloats));

        try (RenderPass pass = MachRender.openMainColorPass("Superflight SelfModelWire")) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
            pass.setUniform("SelfWireParams", ubo);
            pass.setVertexBuffer(0, vbo);
            pass.draw(lineVertices, 1, 0, 0);
        }

        long now = System.nanoTime();
        if (now - lastLogNanos > 1000000000L) {
            lastLogNanos = now;
            LOG.debug("od_wire progress={} lines={}", new Object[] {String.format("%.2f", progress), lineVertices});
        }

        lineFloats = 0;
    }
}
