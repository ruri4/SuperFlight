package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.world.ChunkSkip;

public class PreloadMarkerRenderer {
    private static final int FLOATS_PER_VERTEX = 4;
    private static final int MAX_FLOATS = 16384;
    private static final int SEGMENTS = 96;
    private static final float MIN_ANGULAR = 0.06F;
    private static final int UBO_FLOATS = 20;
    private static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute("aPosGlow", GpuFormat.RGBA32_FLOAT)
            .build();
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout("PreloadMarkerParams");
    private static final RenderPipeline PIPELINE = MachPipelines.create3DPipeline(
            "preload_marker",
            "core/mach_preload_marker",
            "core/mach_preload_marker",
            FORMAT,
            PrimitiveTopology.TRIANGLES,
            null,
            MachPipelines.BLEND_ONE_ONE,
            false,
            UBO_LAYOUT);
    private static final float[] DATA = new float[16384];
    private static int cursor;

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (!ChunkSkip.isPreloadMarkerVisible()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        double mx = ChunkSkip.getPreloadMarkX();
        double my = ChunkSkip.getPreloadMarkY() + 0.25;
        double mz = ChunkSkip.getPreloadMarkZ();
        float radius = (float) ((ChunkSkip.getPreloadRadiusChunks() * 2 + 1) * 8.0);
        Vec3 camera = frame.cameraPosition();
        double dx = mx - camera.x;
        double dy = my - camera.y;
        double dz = mz - camera.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float scale = 1.0F;
        if (distance > 1.0) {
            scale = (float) Math.max(1.0, 0.05999999865889549 * distance / Math.max(0.001, radius));
        }

        float ringRadius = radius * Math.min(scale, 40.0F);
        float band = Math.max(0.9F, ringRadius * 0.035F);
        cursor = 0;
        addRing(mx, my, mz, ringRadius, band * 3.2F, 0.16F);
        addRing(mx, my, mz, ringRadius, band, 0.85F);
        long nanos = System.nanoTime();
        float sweep = (float) (nanos / 5.0E8 % 6.283185307179586);
        float pulse = 0.78F + 0.22F * (float) Math.sin(nanos / 2.2E8);

        for (int tail = 0; tail < 3; tail++) {
            float angle = sweep - tail * 0.11F;
            float glow = 1.0F - tail * 0.3F;
            addWedge(mx, my, mz, ringRadius, angle, 0.045F, glow);
        }

        if (!ChunkSkip.isScanActive()) {
            float cycle = (float) (nanos / 1.4E9 % 1.0);
            float drop = cycle * 26.0F;
            float arrowSize = Math.max(7.0F, ringRadius * 0.55F);
            addDownArrow((float) mx, (float) my + 34.0F - drop, (float) mz, arrowSize);
        }

        float dotSize = Math.max(0.6F, ringRadius * 0.012F);
        addQuad(mx - dotSize, my, mz - dotSize, mx + dotSize, my, mz + dotSize, 1.0F);
        draw(mc, frame, pulse);
    }

    private static void addRing(double mx, double my, double mz, float radius, float width, float glow) {
        double inner = radius - width * 0.5;
        double outer = radius + width * 0.5;

        for (int i = 0; i < 96; i++) {
            double a0 = i * 3.141592653589793 * 2.0 / 96.0;
            double a1 = (i + 1) * 3.141592653589793 * 2.0 / 96.0;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            addVertex(mx + c0 * inner, my, mz + s0 * inner, glow);
            addVertex(mx + c1 * inner, my, mz + s1 * inner, glow);
            addVertex(mx + c1 * outer, my, mz + s1 * outer, glow);
            addVertex(mx + c0 * inner, my, mz + s0 * inner, glow);
            addVertex(mx + c1 * outer, my, mz + s1 * outer, glow);
            addVertex(mx + c0 * outer, my, mz + s0 * outer, glow);
        }
    }

    private static void addWedge(
            double mx, double my, double mz, float radius, float angle, float halfWidth, float glow) {
        double a0 = angle - halfWidth;
        double a1 = angle + halfWidth;
        addVertex(mx, my, mz, glow);
        addVertex(mx + Math.cos(a0) * radius, my, mz + Math.sin(a0) * radius, glow * 0.55F);
        addVertex(mx + Math.cos(a1) * radius, my, mz + Math.sin(a1) * radius, glow * 0.55F);
    }

    private static void addQuad(double x0, double y0, double z0, double x1, double y1, double z1, float glow) {
        addVertex(x0, y0, z0, glow);
        addVertex(x1, y0, z0, glow);
        addVertex(x1, y1, z1, glow);
        addVertex(x0, y0, z0, glow);
        addVertex(x1, y1, z1, glow);
        addVertex(x0, y1, z1, glow);
    }

    private static void addVertex(double x, double y, double z, float glow) {
        if (cursor + 4 <= 16384) {
            DATA[cursor++] = (float) x;
            DATA[cursor++] = (float) y;
            DATA[cursor++] = (float) z;
            DATA[cursor++] = glow;
        }
    }

    private static void draw(Minecraft mc, LevelRenderFrame frame, float pulse) {
        if (cursor < 12) {
            return;
        }

        GpuBufferSlice vbo = GpuUploads.uploadVertexFloats(DATA, cursor);
        MachRender.CameraBasis basis = MachRender.stageCameraBasis(mc);
        Vec3 cam = frame.cameraPosition();
        float[] uboFloats = new float[UBO_FLOATS];
        uboFloats[0] = (float) cam.x;
        uboFloats[1] = (float) cam.y;
        uboFloats[2] = (float) cam.z;
        uboFloats[3] = basis.tanHalfFov();
        uboFloats[4] = basis.right().x;
        uboFloats[5] = basis.right().y;
        uboFloats[6] = basis.right().z;
        uboFloats[7] = basis.aspect();
        uboFloats[8] = basis.up().x;
        uboFloats[9] = basis.up().y;
        uboFloats[10] = basis.up().z;
        uboFloats[11] = 0.0F;
        uboFloats[12] = basis.forward().x;
        uboFloats[13] = basis.forward().y;
        uboFloats[14] = basis.forward().z;
        uboFloats[15] = 0.0F;
        uboFloats[16] = 0.28F;
        uboFloats[17] = 0.58F;
        uboFloats[18] = 1.0F;
        uboFloats[19] = pulse;
        GpuBufferSlice ubo = GpuUploads.uploadUniform(GpuUploads.packFloats(uboFloats));

        try (RenderPass pass = MachRender.openMainColorPass("Superflight PreloadMarker")) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
            pass.setUniform("PreloadMarkerParams", ubo);
            pass.setVertexBuffer(0, vbo);
            pass.draw(cursor / 4, 1, 0, 0);
        }
    }

    private static void addDownArrow(float x, float y, float z, float size) {
        float w = size * 0.15F;
        float shaftTop = y + size * 1.9F;
        float shaftBottom = y + size * 0.75F;
        addVerticalQuadXY(x - w, shaftBottom, x + w, shaftTop, z, 0.9F);
        addTriangle(x, y, z, x - size * 0.45F, y + size * 0.8F, z, x + size * 0.45F, y + size * 0.8F, z, 1.0F);
        addVerticalQuadZY(z - w, shaftBottom, z + w, shaftTop, x, 0.9F);
        addTriangle(x, y, z, x, y + size * 0.8F, z - size * 0.45F, x, y + size * 0.8F, z + size * 0.45F, 1.0F);
    }

    private static void addVerticalQuadXY(float x0, float y0, float x1, float y1, float z, float glow) {
        addVertex(x0, y0, z, glow);
        addVertex(x1, y0, z, glow);
        addVertex(x1, y1, z, glow);
        addVertex(x0, y0, z, glow);
        addVertex(x1, y1, z, glow);
        addVertex(x0, y1, z, glow);
    }

    private static void addVerticalQuadZY(float z0, float y0, float z1, float y1, float x, float glow) {
        addVertex(x, y0, z0, glow);
        addVertex(x, y0, z1, glow);
        addVertex(x, y1, z1, glow);
        addVertex(x, y0, z0, glow);
        addVertex(x, y1, z1, glow);
        addVertex(x, y1, z0, glow);
    }

    private static void addTriangle(
            float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float glow) {
        addVertex(x0, y0, z0, glow);
        addVertex(x1, y1, z1, glow);
        addVertex(x2, y2, z2, glow);
    }
}
