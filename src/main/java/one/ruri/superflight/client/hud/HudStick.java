package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;
import one.ruri.superflight.config.client.HudSettings;

public final class HudStick {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_stick", "core/mach_hud_stick", false, false);

    private HudStick() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static boolean available() {
        return true;
    }

    public static void draw(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int color,
            int ringColor,
            float thickness,
            float phase,
            boolean round,
            float dashCount,
            float progress,
            float stickX,
            float stickY,
            float dotSize,
            float slideX,
            float slideY,
            float superFlow,
            float redness,
            float overGlitch,
            float warp,
            float heat,
            float heatAlpha,
            float time) {
        if (!(progress <= 0.001F) && !(halfW <= 0.0F) && !(halfH <= 0.0F)) {
            float poseScale = UiScale.poseScale(graphics);
            float pad = 4.0F + Math.max(Math.abs(slideX), Math.abs(slideY));
            float x0 = centerX - halfW - pad;
            float y0 = centerY - halfH - pad;
            float x1 = centerX + halfW + pad;
            float y1 = centerY + halfH + pad;
            float[] col = argb(color);
            float[] ring = argb(ringColor);
            byte[] ubo = GpuUploads.packFloats(
                    UiScale.poseX(graphics, centerX, centerY),
                    UiScale.poseY(graphics, centerX, centerY),
                    halfW * poseScale,
                    halfH * poseScale,
                    col[0],
                    col[1],
                    col[2],
                    col[3],
                    ring[0],
                    ring[1],
                    ring[2],
                    ring[3],
                    Math.max(0.6F, thickness) * poseScale,
                    phase,
                    round ? 1.0F : 0.0F,
                    Math.max(0.8F, dotSize) * poseScale,
                    Math.max(-1.0F, Math.min(1.0F, stickX)),
                    Math.max(-1.0F, Math.min(1.0F, stickY)),
                    slideX * poseScale,
                    slideY * poseScale,
                    Math.max(0.0F, Math.min(1.0F, progress)),
                    Math.max(0.0F, Math.min(1.0F, superFlow)),
                    Math.max(0.0F, Math.min(1.0F, redness)),
                    Math.max(0.0F, Math.min(1.0F, overGlitch)),
                    Math.max(0.0F, Math.min(1.0F, warp)),
                    Math.max(0.0F, Math.min(1.0F, heat)),
                    Math.max(0.0F, Math.min(1.0F, heatAlpha)),
                    time,
                    HudFx.offline(),
                    HudSettings.HUD_OUTLINE.get().floatValue(),
                    0.0F,
                    0.0F);
            HudQuads.submitHudQuad(graphics, PIPELINE, x0, y0, x1, y1, -1, ubo);
        }
    }

    private static float[] argb(int color) {
        return new float[] {
            (color >>> 16 & 0xFF) / 255.0F,
            (color >>> 8 & 0xFF) / 255.0F,
            (color & 0xFF) / 255.0F,
            (color >>> 24 & 0xFF) / 255.0F
        };
    }
}
