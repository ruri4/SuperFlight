package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;

public final class HudStageFx {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_stagefx", "core/mach_hud_stagefx", false, false);

    private HudStageFx() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static void draw(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int mode,
            float strength,
            float time,
            int color,
            float margin) {
        if (!(strength < 0.01F)) {
            float extra = Math.max(20.0F, margin);
            float x0 = centerX - halfW - extra;
            float y0 = centerY - halfH - extra;
            float x1 = centerX + halfW + extra;
            float y1 = centerY + halfH + extra;
            float poseScale = UiScale.poseScale(graphics);
            float[] col = argb(color);
            byte[] ubo = GpuUploads.packFloats(
                    UiScale.poseX(graphics, centerX, centerY),
                    UiScale.poseY(graphics, centerX, centerY),
                    halfW * poseScale,
                    halfH * poseScale,
                    col[0],
                    col[1],
                    col[2],
                    col[3],
                    mode,
                    Math.min(1.0F, strength),
                    time,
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
