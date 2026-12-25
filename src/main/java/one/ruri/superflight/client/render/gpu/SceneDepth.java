package one.ruri.superflight.client.render.gpu;

import net.minecraft.client.Minecraft;

/** Tracks viewport dimensions and exposes scene depth hooks for effect renderers. */
public final class SceneDepth {
    public static int fxScreenW = 1;
    public static int fxScreenH = 1;

    private SceneDepth() {}

    public static int requestSceneDepth(Minecraft mc) {
        return -1;
    }

    public static void onCaptureEffectDepth(LevelRenderFrame frame) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() != null) {
            fxScreenW = Math.max(1, mc.getWindow().getWidth());
            fxScreenH = Math.max(1, mc.getWindow().getHeight());
        }
    }

    public static boolean effectDepthActive() {
        return true;
    }

    public static int requestEffectSceneDepth(Minecraft mc) {
        if (mc != null && mc.getWindow() != null) {
            fxScreenW = Math.max(1, mc.getWindow().getWidth());
            fxScreenH = Math.max(1, mc.getWindow().getHeight());
        }
        return -1;
    }

    public static int effectDepthWidth() {
        return fxScreenW;
    }

    public static int effectDepthHeight() {
        return fxScreenH;
    }

    public static void captureOcclusionDepth(Minecraft mc) {
        if (mc != null && mc.getWindow() != null) {
            fxScreenW = Math.max(1, mc.getWindow().getWidth());
            fxScreenH = Math.max(1, mc.getWindow().getHeight());
        }
    }

    public static int occlusionDepthTexture() {
        return -1;
    }

    public static int occlusionScreenWidth() {
        return fxScreenW;
    }

    public static int occlusionScreenHeight() {
        return fxScreenH;
    }

    public static void captureHandDepthForFrame() {}

    public static void setExternalContrailDepth(int texId) {}
}
