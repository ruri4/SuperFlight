package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;

public final class HudOd {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_od", "core/mach_hud_od", false, false);

    private HudOd() {}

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
            int borderColor,
            int fillColor,
            float borderWidth,
            float radius,
            float fill,
            float open,
            float borderAlpha,
            float slideX,
            float slideY,
            float superFlow,
            float redness,
            float overGlitch,
            float warp,
            float time) {
        if (open <= 0.002F || halfW <= 0.0F || halfH <= 0.0F) {
            return;
        }

        float poseScale = UiScale.poseScale(graphics);
        float[] borderCol = argb(borderColor);
        float[] fillCol = argb(fillColor);
        byte[] ubo = GpuUploads.packFloats(
                UiScale.poseX(graphics, centerX, centerY),
                UiScale.poseY(graphics, centerX, centerY),
                halfW * poseScale,
                halfH * poseScale,
                borderCol[0],
                borderCol[1],
                borderCol[2],
                borderCol[3],
                fillCol[0],
                fillCol[1],
                fillCol[2],
                fillCol[3],
                Math.max(0.6F, borderWidth) * poseScale,
                Math.max(0.0F, radius) * poseScale,
                Math.max(0.0F, Math.min(1.0F, fill)),
                Math.max(0.0F, Math.min(1.0F, open)),
                Math.max(0.0F, Math.min(1.0F, borderAlpha)),
                time,
                slideX * poseScale,
                slideY * poseScale,
                Math.max(0.0F, Math.min(1.0F, superFlow)),
                Math.max(0.0F, Math.min(1.0F, redness)),
                Math.max(0.0F, Math.min(1.0F, overGlitch)),
                Math.max(0.0F, Math.min(1.0F, warp)),
                HudFx.offline(),
                0.0F,
                0.0F,
                0.0F);
        float pad = 5.0F + Math.max(Math.abs(slideX), Math.abs(slideY));
        HudQuads.submitHudQuad(
                graphics,
                PIPELINE,
                centerX - halfW - pad,
                centerY - halfH - pad,
                centerX + halfW + pad,
                centerY + halfH + pad,
                -1,
                ubo);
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
