package one.ruri.superflight.client.hud.text;

import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.gpu.GpuUploads;
import one.ruri.superflight.config.client.HudSettings;
import org.slf4j.Logger;

/** Holds MSDF text shader effect state and builds HUD uniforms. */
public final class MsdfEffects {
    private static final Logger LOG = ModLog.forClass(MsdfEffects.class);
    static boolean fxSuppressed;
    static boolean fxTintSuppressed;
    static boolean fxFlowSuppressed;
    static boolean stageFxEnabled;
    static float stageFxLevel;
    static float stageFxPulse;
    static float stageFxSoft;
    static float stageFxPad;
    private static boolean outlined;
    private static float fxFlow;
    private static float fxGlitch;
    private static float fxRedness;
    static float fxSlideX;
    static float fxSlideY;
    static float fxTime;
    private static float fxFlowPhase;
    private static float fxWarp;
    private static float fxHeat;
    private static float fxHeatAlpha = 1.0F;
    private static float fxOffline;
    private static float fxWipe = 1.0F;
    private static float fxWipeFlash;
    private static float fxWipeX0;
    private static float fxWipeX1;
    private static long lastFxDiagMs;

    private MsdfEffects() {}

    /** Puts a dark edge around all text until it is turned off again, so light text stays readable on a bright sky. */
    public static void setOutlined(boolean enabled) {
        outlined = enabled;
    }

    static float outlineWidth(float size, float poseScale) {
        return outlined
                ? Math.max(0.3F, size * 0.04F)
                        * poseScale
                        * HudSettings.HUD_OUTLINE.get().floatValue()
                : 0.0F;
    }

    public static void setHeat(float heat, float alpha) {
        fxHeat = heat;
        fxHeatAlpha = alpha;
    }

    public static void setOffline(float offline) {
        fxOffline = offline;
    }

    public static void setWarp(float warp) {
        fxWarp = warp;
    }

    public static void setFlowPhase(float phase) {
        fxFlowPhase = phase;
    }

    public static void setFrameFx(float flow, float glitch, float redness, float slideX, float slideY, float time) {
        fxFlow = flow;
        fxGlitch = glitch;
        fxRedness = redness;
        fxSlideX = slideX;
        fxSlideY = slideY;
        fxTime = time;
    }

    static void diagFx(float flowTime) {
        long now = System.currentTimeMillis();
        if (now - lastFxDiagMs >= 1000L) {
            lastFxDiagMs = now;
            boolean superUniform = true;
            boolean redUniform = true;
            LOG.debug(
                    "[msdf] t={} super={} red={} uniforms(super={}, red={})",
                    new Object[] {Math.round(flowTime * 100.0F) / 100.0F, fxFlow, fxRedness, superUniform, redUniform});
        }
    }

    public static void setWipe(float wipe, float flash, float x0, float x1) {
        fxWipe = wipe;
        fxWipeFlash = flash;
        fxWipeX0 = x0;
        fxWipeX1 = x1;
    }

    public static void resetWipe() {
        fxWipe = 1.0F;
        fxWipeFlash = 0.0F;
    }

    static byte[] hudUniforms(
            int color,
            float flowTime,
            float flowAmount,
            float marqueeAmount,
            float rimAmount,
            float flowScale,
            float effectMode,
            float effectSeed,
            float outlineWidth,
            float pixelScale,
            float slideX,
            float slideY) {
        boolean plain = fxSuppressed;
        boolean noFlow = plain || fxTintSuppressed;
        return GpuUploads.packFloats(
                (color >>> 16 & 0xFF) / 255.0F,
                (color >>> 8 & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F,
                (color >>> 24 & 0xFF) / 255.0F,
                slideX,
                slideY,
                fxWipeX0,
                fxWipeX1,
                flowTime,
                Math.max(0.0F, Math.min(1.0F, flowAmount)),
                Math.max(0.0F, Math.min(1.0F, marqueeAmount)),
                Math.max(0.0F, Math.min(1.0F, rimAmount)),
                Math.max(1.0F, flowScale),
                effectMode,
                effectSeed,
                stageFxEnabled ? 1.0F : 0.0F,
                stageFxLevel,
                stageFxPulse,
                stageFxSoft,
                outlineWidth,
                pixelScale,
                !noFlow && !fxFlowSuppressed ? fxFlow : 0.0F,
                fxFlowPhase,
                fxWarp,
                fxHeat,
                fxHeatAlpha,
                fxOffline,
                noFlow ? 0.0F : fxGlitch,
                plain ? 0.0F : fxRedness,
                plain ? 1.0F : fxWipe,
                plain ? 0.0F : fxWipeFlash,
                0.0F);
    }
}
