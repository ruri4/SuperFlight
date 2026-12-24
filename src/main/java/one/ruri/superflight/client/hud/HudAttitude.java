package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;
import one.ruri.superflight.config.client.HudSettings;

public final class HudAttitude {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_attitude", "core/mach_hud_attitude", false, false);

    private HudAttitude() {}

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
            int skyColor,
            float thickness,
            float roll,
            float pitch,
            float pxPerDeg,
            float heading,
            float slip,
            float slideX,
            float slideY,
            float superFlow,
            float redness,
            float overGlitch,
            float warp,
            float heat,
            float heatAlpha,
            float time) {
        if (halfW <= 0.0F || halfH <= 0.0F) {
            return;
        }

        float poseScale = UiScale.poseScale(graphics);
        float[] col = argb(color);
        float[] ringCol = argb(ringColor);
        float[] skyCol = argb(skyColor);
        byte[] ubo = GpuUploads.packFloats(
                UiScale.poseX(graphics, centerX, centerY),
                UiScale.poseY(graphics, centerX, centerY),
                halfW * poseScale,
                halfH * poseScale,
                col[0],
                col[1],
                col[2],
                col[3],
                ringCol[0],
                ringCol[1],
                ringCol[2],
                ringCol[3],
                Math.max(0.6F, thickness) * poseScale,
                roll,
                pitch,
                Math.max(0.0F, pxPerDeg) * poseScale,
                heading,
                slip,
                slideX * poseScale,
                slideY * poseScale,
                Math.max(0.0F, Math.min(1.0F, superFlow)),
                Math.max(0.0F, Math.min(1.0F, redness)),
                Math.max(0.0F, Math.min(1.0F, overGlitch)),
                Math.max(0.0F, Math.min(1.0F, warp)),
                Math.max(0.0F, Math.min(1.0F, heat)),
                Math.max(0.0F, Math.min(1.0F, heatAlpha)),
                time,
                HudFx.offline(),
                skyCol[0],
                skyCol[1],
                skyCol[2],
                skyCol[3],
                HudSettings.HUD_OUTLINE.get().floatValue(),
                0.0F,
                0.0F,
                0.0F);
        float pad = 7.0F + Math.max(Math.abs(slideX), Math.abs(slideY));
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
