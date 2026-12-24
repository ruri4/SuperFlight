package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import one.ruri.superflight.client.hud.HudFx;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

/**
 * Shared RenderPearl rendering utilities for Superflight (Vulkan + OpenGL).
 */
public final class MachRender {
    public static final String HUD_PARAMS_UNIFORM = "HudParams";
    public static final BindGroupLayout HUD_PARAMS_LAYOUT = BindGroupLayout.builder()
            .withUniform(HUD_PARAMS_UNIFORM, UniformType.UNIFORM_BUFFER)
            .build();
    public static final DepthStencilState DEPTH_READ_WRITE = DepthStencilState.DEFAULT;
    public static final DepthStencilState DEPTH_ALWAYS_NO_WRITE = new DepthStencilState(CompareOp.ALWAYS_PASS, false);
    public static final ColorTargetState BLEND_TRANSLUCENT = new ColorTargetState(BlendFunction.TRANSLUCENT);
    public static final ColorTargetState BLEND_ADDITIVE = new ColorTargetState(BlendFunction.LIGHTNING);
    public static final ColorTargetState BLEND_ONE_ONE = new ColorTargetState(BlendFunction.ADDITIVE);
    public static final ColorTargetState BLEND_OPAQUE = ColorTargetState.DEFAULT;

    private static @Nullable GpuTexture depthCopyTex;
    private static @Nullable GpuTextureView depthCopyView;
    private static int depthCopyW;
    private static int depthCopyH;

    private static @Nullable GpuTexture colorCopyTex;
    private static @Nullable GpuTextureView colorCopyView;
    private static int colorCopyW;
    private static int colorCopyH;

    private static @Nullable GpuTexture dummyTex;
    private static @Nullable GpuTextureView dummyView;

    public record CameraBasis(Vector3f right, Vector3f up, Vector3f forward, float tanHalfFov, float aspect) {}

    private MachRender() {}

    public static BindGroupLayout uboLayout(String name) {
        return BindGroupLayout.builder()
                .withUniform(name, UniformType.UNIFORM_BUFFER)
                .build();
    }

    public static BindGroupLayout samplerLayout(String name) {
        return BindGroupLayout.builder()
                .withUniform(name, UniformType.COMBINED_IMAGE_SAMPLER)
                .build();
    }

    public static GuiPipeline createHudPipeline(String name, String shaderPath, boolean textured, boolean additive) {
        Identifier shaderId = Identifier.fromNamespaceAndPath("superflight", shaderPath);
        return GuiPipeline.of(() -> {
            RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(HUD_PARAMS_LAYOUT)
                    .withVertexShader(shaderId)
                    .withFragmentShader(shaderId)
                    .withColorTargetState(additive ? BLEND_ADDITIVE : BLEND_TRANSLUCENT)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withCull(false);
            if (textured) {
                b.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
            } else {
                b.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
            }
            return b.build();
        });
    }

    public static RenderPipeline createFullscreenPostPipeline(
            String name, String fragShaderPath, BindGroupLayout uboLayout, @Nullable ColorTargetState colorTarget) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screentriangle"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragShaderPath))
                .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
                .withBindGroupLayout(uboLayout)
                .withColorTargetState(colorTarget != null ? colorTarget : BLEND_OPAQUE)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false)
                .build();
    }

    public static RenderPipeline createFullscreenOverlayPipeline(
            String name, String fragShaderPath, BindGroupLayout uboLayout, ColorTargetState colorTarget) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screentriangle"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragShaderPath))
                .withBindGroupLayout(uboLayout)
                .withColorTargetState(colorTarget)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false)
                .build();
    }

    public static RenderPipeline createFullscreenDepthOverlayPipeline(
            String name,
            String fragShaderPath,
            BindGroupLayout uboLayout,
            BindGroupLayout depthSamplerLayout,
            ColorTargetState colorTarget) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screentriangle"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragShaderPath))
                .withBindGroupLayout(uboLayout)
                .withBindGroupLayout(depthSamplerLayout)
                .withColorTargetState(colorTarget)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false)
                .build();
    }

    public static RenderPipeline create3DPipeline(
            String name,
            String vertPath,
            String fragPath,
            VertexFormat format,
            PrimitiveTopology topology,
            @Nullable DepthStencilState depthState,
            ColorTargetState colorTarget,
            boolean cull,
            BindGroupLayout... layouts) {
        RenderPipeline.Builder b = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("superflight", "pipeline/" + name))
                .withVertexShader(Identifier.fromNamespaceAndPath("superflight", vertPath))
                .withFragmentShader(Identifier.fromNamespaceAndPath("superflight", fragPath))
                .withVertexBinding(0, format)
                .withColorTargetState(colorTarget)
                .withPrimitiveTopology(topology)
                .withCull(cull);
        if (depthState != null) {
            b.withDepthStencilState(depthState);
        }
        for (BindGroupLayout layout : layouts) {
            b.withBindGroupLayout(layout);
        }
        return b.build();
    }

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
        GpuBufferSlice ubo = uploadUniform(uboBytes);
        try (RenderPass pass = openMainColorPass(label)) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            pass.setUniform(uboName, ubo);
            pass.draw(3, 1, 0, 0);
        }
    }

    public static void drawFullscreenPost(
            String label, RenderPipeline pipeline, String uboName, byte[] uboBytes, GpuTextureView colorCopy) {
        GpuBufferSlice ubo = uploadUniform(uboBytes);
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
        GpuBufferSlice ubo = uploadUniform(uboBytes);
        GpuTextureView view = depthCopy != null ? depthCopy : dummyTextureView();
        try (RenderPass pass = openMainColorPass(label)) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            pass.setUniform(uboName, ubo);
            pass.setUniform(depthSamplerName, view, nearestClampSampler());
            pass.draw(3, 1, 0, 0);
        }
    }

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

    public static @Nullable GpuTextureView copyMainDepth() {
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        GpuTexture srcDepth = target.getDepthTexture();
        if (srcDepth == null) {
            return null;
        }
        int w = srcDepth.getWidth(0);
        int h = srcDepth.getHeight(0);
        if (w <= 0 || h <= 0) {
            return null;
        }
        GpuDevice device = RenderSystem.getDevice();
        if (depthCopyTex == null
                || depthCopyTex.isClosed()
                || depthCopyW != w
                || depthCopyH != h
                || depthCopyTex.getFormat() != srcDepth.getFormat()) {
            if (depthCopyView != null) {
                depthCopyView.close();
                depthCopyView = null;
            }
            if (depthCopyTex != null) {
                depthCopyTex.close();
                depthCopyTex = null;
            }
            depthCopyTex = device.createTexture(
                    "Superflight Depth Copy",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    srcDepth.getFormat(),
                    w,
                    h,
                    1,
                    1);
            depthCopyView = device.createTextureView(depthCopyTex);
            depthCopyW = w;
            depthCopyH = h;
        }
        CommandEncoder enc = device.createCommandEncoder();
        enc.copyTextureToTexture(srcDepth, depthCopyTex, 0, 0, 0, 0, 0, w, h);
        return depthCopyView;
    }

    public static @Nullable GpuTextureView copyMainColor() {
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        GpuTexture srcColor = target.getColorTexture();
        if (srcColor == null) {
            return null;
        }
        int w = srcColor.getWidth(0);
        int h = srcColor.getHeight(0);
        if (w <= 0 || h <= 0) {
            return null;
        }
        GpuDevice device = RenderSystem.getDevice();
        if (colorCopyTex == null
                || colorCopyTex.isClosed()
                || colorCopyW != w
                || colorCopyH != h
                || colorCopyTex.getFormat() != srcColor.getFormat()) {
            if (colorCopyView != null) {
                colorCopyView.close();
                colorCopyView = null;
            }
            if (colorCopyTex != null) {
                colorCopyTex.close();
                colorCopyTex = null;
            }
            colorCopyTex = device.createTexture(
                    "Superflight Color Copy",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    srcColor.getFormat(),
                    w,
                    h,
                    1,
                    1);
            colorCopyView = device.createTextureView(colorCopyTex);
            colorCopyW = w;
            colorCopyH = h;
        }
        CommandEncoder enc = device.createCommandEncoder();
        enc.copyTextureToTexture(srcColor, colorCopyTex, 0, 0, 0, 0, 0, w, h);
        return colorCopyView;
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

    public static void submitHudQuad(
            GuiGraphicsExtractor graphics,
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            float x0,
            float y0,
            float x1,
            float y1,
            float u0,
            float v0,
            float u1,
            float v1,
            int color,
            byte[] uniformBytes) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle raw = new ScreenRectangle(
                        (int) Math.floor(Math.min(x0, x1)),
                        (int) Math.floor(Math.min(y0, y1)),
                        Math.max(1, (int) Math.ceil(Math.abs(x1 - x0))),
                        Math.max(1, (int) Math.ceil(Math.abs(y1 - y0))))
                .transformMaxBounds(pose);
        ScreenRectangle bounds = scissor != null ? scissor.intersection(raw) : raw;
        graphics.guiRenderState.addGuiElement(new UniformGuiQuadState(
                pipeline,
                textureSetup,
                pose,
                x0,
                y0,
                x1,
                y1,
                u0,
                v0,
                u1,
                v1,
                HudFx.fade(color),
                uniformBytes,
                scissor,
                bounds));
    }

    public static void submitHudQuad(
            GuiGraphicsExtractor graphics,
            GuiPipeline pipeline,
            float x0,
            float y0,
            float x1,
            float y1,
            int color,
            byte[] uniformBytes) {
        submitHudQuad(
                graphics,
                pipeline,
                TextureSetup.noTexture(),
                x0,
                y0,
                x1,
                y1,
                0.0F,
                0.0F,
                1.0F,
                1.0F,
                color,
                uniformBytes);
    }

    public static void submitHudMesh(
            GuiGraphicsExtractor graphics,
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            ScreenRectangle rawBounds,
            byte[] uniformBytes,
            Consumer<VertexConsumer> vertexEmitter) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle transformed = rawBounds.transformMaxBounds(pose);
        ScreenRectangle bounds = scissor != null ? scissor.intersection(transformed) : transformed;
        graphics.guiRenderState.addGuiElement(
                new UniformGuiMeshState(pipeline, textureSetup, uniformBytes, vertexEmitter, scissor, bounds));
    }

    public interface UniformGuiElementRenderState extends GuiElementRenderState {
        byte[] superflight$uniformBytes();
    }

    public record UniformGuiQuadState(
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            Matrix3x2fc pose,
            float x0,
            float y0,
            float x1,
            float y1,
            float u0,
            float v0,
            float u1,
            float v1,
            int color,
            byte[] uniformBytes,
            @Nullable ScreenRectangle scissorArea,
            @Nullable ScreenRectangle bounds)
            implements UniformGuiElementRenderState {
        @Override
        public byte[] superflight$uniformBytes() {
            return this.uniformBytes;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            consumer.addVertexWith2DPose(this.pose, this.x0, this.y0)
                    .setUv(this.u0, this.v0)
                    .setColor(this.color);
            consumer.addVertexWith2DPose(this.pose, this.x0, this.y1)
                    .setUv(this.u0, this.v1)
                    .setColor(this.color);
            consumer.addVertexWith2DPose(this.pose, this.x1, this.y1)
                    .setUv(this.u1, this.v1)
                    .setColor(this.color);
            consumer.addVertexWith2DPose(this.pose, this.x1, this.y0)
                    .setUv(this.u1, this.v0)
                    .setColor(this.color);
        }
    }

    public record UniformGuiMeshState(
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            byte[] uniformBytes,
            Consumer<VertexConsumer> vertexEmitter,
            @Nullable ScreenRectangle scissorArea,
            @Nullable ScreenRectangle bounds)
            implements UniformGuiElementRenderState {
        @Override
        public byte[] superflight$uniformBytes() {
            return this.uniformBytes;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            this.vertexEmitter.accept(consumer);
        }
    }
}
