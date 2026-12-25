package one.ruri.superflight.client.render.gpu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

/**
 * Reusable copies of the main render target color and depth textures.
 */
public final class SceneCopies {
    private static @Nullable GpuTexture depthCopyTex;
    private static @Nullable GpuTextureView depthCopyView;
    private static int depthCopyW;
    private static int depthCopyH;

    private static @Nullable GpuTexture colorCopyTex;
    private static @Nullable GpuTextureView colorCopyView;
    private static int colorCopyW;
    private static int colorCopyH;

    private SceneCopies() {}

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
}
