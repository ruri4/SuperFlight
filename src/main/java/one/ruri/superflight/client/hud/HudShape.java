package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;

public final class HudShape {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_shape", "core/mach_hud_shape", false, false);

    private HudShape() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static boolean available() {
        return true;
    }

    public static void roundedBox(
            GuiGraphicsExtractor graphics,
            float left,
            float top,
            float width,
            float height,
            float radius,
            int fillColor,
            int strokeColor,
            float strokeThickness,
            int glowColor,
            float glowWidth,
            float progress,
            float sweepAmount,
            float sweepSpeed,
            float sweepWidth,
            float time) {
        if (!(width <= 0.0F) && !(height <= 0.0F)) {
            float centerX = left + width * 0.5F;
            float centerY = top + height * 0.5F;
            float halfW = width * 0.5F;
            float halfH = height * 0.5F;
            float margin = Math.max(4.0F, strokeThickness * 2.0F + glowWidth);
            float x0 = left - margin;
            float y0 = top - margin;
            float x1 = left + width + margin;
            float y1 = top + height + margin;
            float poseScale = UiScale.poseScale(graphics);
            float[] fill = argb(fillColor);
            float[] stroke = argb(strokeColor);
            float[] glow = argb(glowColor);
            byte[] ubo = GpuUploads.packFloats(
                    UiScale.poseX(graphics, centerX, centerY),
                    UiScale.poseY(graphics, centerX, centerY),
                    halfW * poseScale,
                    halfH * poseScale,
                    fill[0],
                    fill[1],
                    fill[2],
                    fill[3],
                    stroke[0],
                    stroke[1],
                    stroke[2],
                    stroke[3],
                    glow[0],
                    glow[1],
                    glow[2],
                    glow[3],
                    Math.min(radius, Math.min(halfW, halfH)) * poseScale,
                    Math.max(0.0F, strokeThickness) * poseScale,
                    Math.max(0.0F, glowWidth) * poseScale,
                    Math.max(0.0F, Math.min(1.0F, progress)),
                    1.0F,
                    Math.max(0.0F, Math.min(1.0F, sweepAmount)),
                    sweepSpeed,
                    Math.max(0.02F, Math.min(0.5F, sweepWidth)),
                    time,
                    0.0F,
                    HudFx.offline(),
                    0.0F);
            HudQuads.submitHudQuad(graphics, PIPELINE, x0, y0, x1, y1, -1, ubo);
        }
    }

    public static void panel(
            GuiGraphicsExtractor graphics,
            float left,
            float top,
            float width,
            float height,
            float radius,
            int fillColor,
            int strokeColor,
            float strokeThickness,
            int glowColor,
            float glowWidth,
            float sweepAmount,
            float sweepSpeed,
            float sweepWidth,
            float time) {
        roundedBox(
                graphics,
                left,
                top,
                width,
                height,
                radius,
                fillColor,
                strokeColor,
                strokeThickness,
                glowColor,
                glowWidth,
                1.0F,
                sweepAmount,
                sweepSpeed,
                sweepWidth,
                time);
    }

    public static void bar(
            GuiGraphicsExtractor graphics,
            float left,
            float top,
            float width,
            float height,
            float radius,
            int trackColor,
            int fillColor,
            int strokeColor,
            float strokeThickness,
            float progress,
            float time) {
        roundedBox(
                graphics,
                left,
                top,
                width,
                height,
                radius,
                trackColor,
                0,
                0.0F,
                0,
                0.0F,
                1.0F,
                0.0F,
                0.0F,
                0.02F,
                time);
        roundedBox(
                graphics,
                left,
                top,
                width,
                height,
                radius,
                fillColor,
                strokeColor,
                strokeThickness,
                0,
                0.0F,
                progress,
                0.0F,
                0.0F,
                0.02F,
                time);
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
