package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Shared RenderPearl rendering utilities for Superflight (Vulkan + OpenGL).
 */
public final class MachRender {
    public static final DepthStencilState DEPTH_READ_WRITE = DepthStencilState.DEFAULT;
    public static final DepthStencilState DEPTH_ALWAYS_NO_WRITE = new DepthStencilState(CompareOp.ALWAYS_PASS, false);

    private static @Nullable GpuTexture dummyTex;
    private static @Nullable GpuTextureView dummyView;

    public record CameraBasis(Vector3f right, Vector3f up, Vector3f forward, float tanHalfFov, float aspect) {}

    private MachRender() {}

    public static CameraBasis stageCameraBasis(Minecraft mc) {
        Vector3f forward = new Vector3f(0.0F, 0.0F, -1.0F);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F);
        Matrix3f inverseView = RenderHelper.inverseViewRotation();
        inverseView.transform(forward);
        inverseView.transform(up);
        inverseView.transform(right);
        if (!(forward.lengthSquared() < 1.0E-6F)
                && !(up.lengthSquared() < 1.0E-6F)
                && !(right.lengthSquared() < 1.0E-6F)) {
            forward.normalize();
            up.normalize();
            right.normalize();
        } else {
            forward.set(0.0F, 0.0F, -1.0F);
            up.set(0.0F, 1.0F, 0.0F);
            right.set(1.0F, 0.0F, 0.0F);
        }
        return cameraBasis(forward, up, right, mc);
    }

    public static CameraBasis cameraBasis(Vector3f forward, Vector3f up, Vector3f right, Minecraft mc) {
        Matrix4f projection = FabricClientBridge.lastProjectionMatrix();
        float tanHalfFov = 1.0F / Math.max(projection.m11(), 1.0E-4F);
        int width = Math.max(mc.getWindow().getWidth(), 1);
        int height = Math.max(mc.getWindow().getHeight(), 1);
        float aspect = (float) width / height;
        return new CameraBasis(new Vector3f(right), new Vector3f(up), new Vector3f(forward), tanHalfFov, aspect);
    }

    public static GpuTextureView dummyTextureView() {
        if (dummyTex == null || dummyTex.isClosed()) {
            if (dummyView != null) {
                dummyView.close();
                dummyView = null;
            }
            GpuDevice device = RenderSystem.getDevice();
            dummyTex = device.createTexture(
                    "Superflight Dummy 1x1", GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, 1, 1, 1, 1);
            dummyView = device.createTextureView(dummyTex);
        }
        return dummyView;
    }

    public static void drawFullscreenOverlay(String label, RenderPipeline pipeline, String uboName, byte[] uboBytes) {
        GpuBufferSlice ubo = GpuUploads.uploadUniform(uboBytes);
        try (RenderPass pass = openMainColorPass(label)) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            pass.setUniform(uboName, ubo);
            pass.draw(3, 1, 0, 0);
        }
    }

    public static void drawFullscreenPost(
            String label, RenderPipeline pipeline, String uboName, byte[] uboBytes, GpuTextureView colorCopy) {
        GpuBufferSlice ubo = GpuUploads.uploadUniform(uboBytes);
        try (RenderPass pass = openMainColorPass(label)) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            pass.setUniform("InSampler", colorCopy, linearClampSampler());
            pass.setUniform(uboName, ubo);
            pass.draw(3, 1, 0, 0);
        }
    }

    public static void drawFullscreenDepthOverlay(
            String label,
            RenderPipeline pipeline,
            String uboName,
            byte[] uboBytes,
            String depthSamplerName,
            @Nullable GpuTextureView depthCopy) {
        GpuBufferSlice ubo = GpuUploads.uploadUniform(uboBytes);
        GpuTextureView view = depthCopy != null ? depthCopy : dummyTextureView();
        try (RenderPass pass = openMainColorPass(label)) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            pass.setUniform(uboName, ubo);
            pass.setUniform(depthSamplerName, view, nearestClampSampler());
            pass.draw(3, 1, 0, 0);
        }
    }

    public static RenderPass openMainColorDepthPass(String label) {
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(
                        () -> label,
                        RenderPassLayouts.COLOR_DEPTH,
                        target.getColorTextureView(),
                        target.getDepthTextureView());
    }

    public static RenderPass openMainColorPass(String label) {
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> label, RenderPassLayouts.COLOR_ONLY, target.getColorTextureView());
    }

    public static GpuSampler linearClampSampler() {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
    }

    public static GpuSampler nearestClampSampler() {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    }

    public static boolean isDepthZeroToOne() {
        return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
    }
}
