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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;

/** Owns the contrail GPU pipeline, vertex buffer, depth remap, and draw submission. */
final class ContrailDraw {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("superflight", "textures/effect/contrail_puff.png");
    private static final float FAR_EXTENDED = 100000.0F;
    private static final float NEAR_EXTENDED = 0.05F;
    static final float[] RAW = new float[252000];
    private static final int RAW_FLOATS_PER_VERTEX = 7;
    static int rawVertexCount;
    static float brightness = 1.0F;
    private static double depthAlpha = 1.0;
    private static double depthBeta;
    private static final BindGroupLayout CONTRAIL_UBO = MachPipelines.uboLayout("ContrailParams");
    private static final BindGroupLayout CONTRAIL_TEX_SAMPLER = MachPipelines.samplerLayout("uTex");
    private static final BindGroupLayout CONTRAIL_DEPTH_SAMPLER = MachPipelines.samplerLayout("uDepth");
    private static final VertexFormat CONTRAIL_FORMAT = VertexFormat.builder(0)
            .addAttribute("aClip", GpuFormat.RGBA32_FLOAT)
            .addAttribute("aUv", GpuFormat.RG32_FLOAT)
            .addAttribute("aAlpha", GpuFormat.R32_FLOAT)
            .build();
    private static final RenderPipeline CONTRAIL_PIPELINE = MachPipelines.create3DPipeline(
            "contrail",
            "core/mach_contrail",
            "core/mach_contrail",
            CONTRAIL_FORMAT,
            PrimitiveTopology.TRIANGLES,
            null,
            MachPipelines.BLEND_TRANSLUCENT,
            false,
            CONTRAIL_UBO,
            CONTRAIL_TEX_SAMPLER,
            CONTRAIL_DEPTH_SAMPLER);
    static boolean gpuDepthActive = true;
    static int pendingRawVertices;
    static final double[] SCRATCH_A = new double[4];
    static final double[] SCRATCH_B = new double[4];

    private ContrailDraw() {}

    static void updateDepthRemap(Minecraft mc) {
        double near = 0.05000000074505806;
        double farScene = Math.max(1.0, mc.options.getEffectiveRenderDistance() * 16.0 * 4.0);
        double farWanted = 100000.0;
        double a = (farScene + near) / (near - farScene);
        double b = 2.0 * farScene * near / (near - farScene);
        double aWanted = (farWanted + near) / (near - farWanted);
        double bWanted = 2.0 * farWanted * near / (near - farWanted);
        depthAlpha = bWanted / b;
        depthBeta = depthAlpha * a - aWanted;
    }

    static void mul4(float[] m, double x, double y, double z, double w, double[] out) {
        out[0] = m[0] * x + m[4] * y + m[8] * z + m[12] * w;
        out[1] = m[1] * x + m[5] * y + m[9] * z + m[13] * w;
        out[2] = m[2] * x + m[6] * y + m[10] * z + m[14] * w;
        out[3] = m[3] * x + m[7] * y + m[11] * z + m[15] * w;
    }

    static int pushRawVertex(int write, double wx, double wy, double wz, float u, float v, float alpha) {
        mul4(ContrailRenderer.VIEW_FLOATS, wx, wy, wz, 1.0, SCRATCH_A);
        mul4(ContrailRenderer.PROJECTION_FLOATS, SCRATCH_A[0], SCRATCH_A[1], SCRATCH_A[2], SCRATCH_A[3], SCRATCH_B);
        double clipZ = depthAlpha * SCRATCH_B[2] + depthBeta * SCRATCH_B[3];
        RAW[write++] = (float) SCRATCH_B[0];
        RAW[write++] = (float) SCRATCH_B[1];
        RAW[write++] = (float) clipZ;
        RAW[write++] = (float) SCRATCH_B[3];
        RAW[write++] = u;
        RAW[write++] = v;
        RAW[write++] = alpha;
        return write;
    }

    static void drawRaw(Minecraft mc, int vertices) {
        if (vertices <= 0 || mc.getWindow() == null) {
            return;
        }

        int width = Math.max(1, mc.getWindow().getWidth());
        int height = Math.max(1, mc.getWindow().getHeight());
        SceneDepth.fxScreenW = width;
        SceneDepth.fxScreenH = height;
        GpuTextureView depthView = SceneCopies.copyMainDepth();
        gpuDepthActive = depthView != null;
        boolean debug = false;

        float[] ubo = new float[24];
        System.arraycopy(ContrailRenderer.PROJECTION_FLOATS, 0, ubo, 0, 16);
        ubo[16] = width;
        ubo[17] = height;
        ubo[18] = brightness;
        ubo[19] = debug ? 1.0F : 0.0F;
        ubo[20] = depthView != null ? 1.0F : 0.0F;
        ubo[21] = 0.0F;
        ubo[22] = 0.0F;
        ubo[23] = 0.0F;

        GpuBufferSlice uboSlice = GpuUploads.uploadUniform(GpuUploads.packFloats(ubo));
        GpuBufferSlice vboSlice = GpuUploads.uploadVertexFloats(RAW, vertices * 7);
        TextureHandle puffTex = mc.getTextureManager().getTexture(TEXTURE);
        GpuTextureView depthBind = depthView != null ? depthView : MachRender.dummyTextureView();

        try (RenderPass pass = MachRender.openMainColorPass("Superflight Contrail")) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(CONTRAIL_PIPELINE, pass.activeSubpass()));
            pass.setUniform("ContrailParams", uboSlice);
            pass.setUniform("uTex", puffTex.textureView(), MachRender.linearClampSampler());
            pass.setUniform("uDepth", depthBind, MachRender.nearestClampSampler());
            pass.setVertexBuffer(0, vboSlice);
            pass.draw(vertices, 1, 0, 0);
        }
    }
}
