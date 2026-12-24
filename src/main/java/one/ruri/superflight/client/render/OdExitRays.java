package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public final class OdExitRays {
    public static final int RAY_COUNT = 72;
    public static final float RAY_SPEED = 520.0F;
    public static final float RAY_WIDTH = 6.0F;
    public static final float RAY_LEN = 200.0F;
    public static final float RAY_DUR = 1.2F;
    private static final float RAY_BRIGHT_SCALE = 0.8F;
    private static final int MAX_RAYS = 96;
    private static final int FLOATS_PER_VERTEX = 9;
    private static final int UBO_FLOATS = 32;
    private static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute("aPos", GpuFormat.RGB32_FLOAT)
            .addAttribute("aDir", GpuFormat.RGB32_FLOAT)
            .addAttribute("aUWSide", GpuFormat.RGB32_FLOAT)
            .build();
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout("OdExitRaysParams");
    private static final BindGroupLayout DEPTH_LAYOUT = MachPipelines.samplerLayout("uDepthTex");
    private static final RenderPipeline PIPELINE = MachPipelines.create3DPipeline(
            "od_exit_rays",
            "core/mach_od_exit_rays",
            "core/mach_od_exit_rays",
            FORMAT,
            PrimitiveTopology.TRIANGLES,
            null,
            MachPipelines.BLEND_ONE_ONE,
            false,
            UBO_LAYOUT,
            DEPTH_LAYOUT);
    private static final float[] VERTICES = new float[5184];
    private static @Nullable GpuTextureView occlusionDepthView;
    private static int occlusionWidth = 1;
    private static int occlusionHeight = 1;

    /**
     * Legacy entry point kept for callers that still report a raw texture id: the pass binds a
     * texture view now, so only the screen size is recorded.
     */
    public static void setOcclusionDepth(int texture, int width, int height) {
        occlusionWidth = Math.max(1, width);
        occlusionHeight = Math.max(1, height);
    }

    public static void setOcclusionDepthView(@Nullable GpuTextureView view) {
        occlusionDepthView = view;
        occlusionWidth = view != null ? Math.max(1, view.getWidth(0)) : 1;
        occlusionHeight = view != null ? Math.max(1, view.getHeight(0)) : 1;
    }

    private OdExitRays() {}

    public static boolean active(float flashAge) {
        return flashAge > 0.0F && flashAge < 1.2F;
    }

    public static void draw(
            Vec3 head,
            Vec3 camPos,
            Vector3f camRight,
            Vector3f camUp,
            Vector3f camForward,
            float flashAge,
            float worldScale) {
        if (!active(flashAge)) {
            return;
        }

        float scale = Math.max(0.01F, Math.min(40000.0F, worldScale));
        float progress = Math.min(1.0F, flashAge / 1.2F);
        float fade = (float) Math.pow(Math.max(0.0F, 1.0F - progress), 1.5);
        if (fade <= 0.002F) {
            return;
        }

        int cursor = 0;

        for (int i = 0; i < 72; i++) {
            float ha = hash(i * 3.1F + 1.7F);
            float hb = hash(i * 11.9F + 8.3F);
            float hc = hash(i * 5.7F + 2.9F);
            float hd = hash(i * 7.3F + 4.1F);
            float z = ha * 2.0F - 1.0F;
            float angle = hb * 6.2831855F;
            float radius = (float) Math.sqrt(Math.max(0.0F, 1.0F - z * z));
            float dx = radius * (float) Math.cos(angle);
            float dy = z;
            float dz = radius * (float) Math.sin(angle);
            float speed = 520.0F * (0.55F + 0.9F * hc);
            float dist = speed * flashAge * scale;
            float len = 200.0F * (0.45F + 0.9F * hd) * (1.0F - 0.35F * progress) * scale;
            float sx = (float) head.x + dx * dist;
            float sy = (float) head.y + dy * dist;
            float sz = (float) head.z + dz * dist;
            float ex = sx + dx * len;
            float ey = sy + dy * len;
            float ez = sz + dz * len;
            float w = 6.0F * (0.45F + hd) * scale;
            float w0 = w * 0.12F;
            cursor = vertex(cursor, sx, sy, sz, dx, dy, dz, 0.0F, w0, -1.0F);
            cursor = vertex(cursor, sx, sy, sz, dx, dy, dz, 0.0F, w0, 1.0F);
            cursor = vertex(cursor, ex, ey, ez, dx, dy, dz, 1.0F, w, -1.0F);
            cursor = vertex(cursor, ex, ey, ez, dx, dy, dz, 1.0F, w, -1.0F);
            cursor = vertex(cursor, sx, sy, sz, dx, dy, dz, 0.0F, w0, 1.0F);
            cursor = vertex(cursor, ex, ey, ez, dx, dy, dz, 1.0F, w, 1.0F);
        }

        float[] uboFloats = new float[UBO_FLOATS];
        Matrix4f proj = FabricClientBridge.lastProjectionMatrix();
        proj.get(uboFloats, 0);
        uboFloats[16] = (float) camPos.x;
        uboFloats[17] = (float) camPos.y;
        uboFloats[18] = (float) camPos.z;
        uboFloats[19] = 32.0F * fade;
        uboFloats[20] = camRight.x;
        uboFloats[21] = camRight.y;
        uboFloats[22] = camRight.z;
        uboFloats[23] = occlusionDepthView != null ? 1.0F : 0.0F;
        uboFloats[24] = camUp.x;
        uboFloats[25] = camUp.y;
        uboFloats[26] = camUp.z;
        uboFloats[27] = (float) occlusionWidth;
        uboFloats[28] = camForward.x;
        uboFloats[29] = camForward.y;
        uboFloats[30] = camForward.z;
        uboFloats[31] = (float) occlusionHeight;

        GpuBufferSlice vbo = GpuUploads.uploadVertexFloats(VERTICES, cursor);
        GpuBufferSlice ubo = GpuUploads.uploadUniform(GpuUploads.packFloats(uboFloats));

        try (RenderPass pass = MachRender.openMainColorPass("Superflight OdExitRays")) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
            pass.setUniform("OdExitRaysParams", ubo);
            pass.setUniform(
                    "uDepthTex",
                    occlusionDepthView != null ? occlusionDepthView : MachRender.dummyTextureView(),
                    MachRender.nearestClampSampler());
            pass.setVertexBuffer(0, vbo);
            pass.draw(cursor / 9, 1, 0, 0);
        }
    }

    private static int vertex(
            int cursor, float x, float y, float z, float dx, float dy, float dz, float u, float w, float side) {
        VERTICES[cursor] = x;
        VERTICES[cursor + 1] = y;
        VERTICES[cursor + 2] = z;
        VERTICES[cursor + 3] = dx;
        VERTICES[cursor + 4] = dy;
        VERTICES[cursor + 5] = dz;
        VERTICES[cursor + 6] = u;
        VERTICES[cursor + 7] = w;
        VERTICES[cursor + 8] = side;
        return cursor + 9;
    }

    private static float hash(float n) {
        float s = (float) Math.sin(n * 127.1F + 311.7F) * 43758.547F;
        return s - (float) Math.floor(s);
    }
}
