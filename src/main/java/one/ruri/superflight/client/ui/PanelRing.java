package one.ruri.superflight.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;

public final class PanelRing {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_panel_ring", "core/mach_panel_ring", false, false);

    private PanelRing() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static boolean available() {
        return true;
    }

    public static void arc(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float radius,
            float thickness,
            float fill,
            int colorA,
            int colorB,
            int trackColor) {
        draw(
                graphics,
                centerX,
                centerY,
                radius,
                thickness,
                fill,
                colorA,
                colorB,
                trackColor,
                0.0F,
                0.7F,
                0,
                0.0F,
                0,
                0,
                0,
                0.0F);
    }

    public static void ticks(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float radius,
            float thickness,
            int count,
            float tickWidthDegrees,
            int color) {
        draw(
                graphics,
                centerX,
                centerY,
                radius,
                thickness,
                0.0F,
                0,
                0,
                0,
                count,
                tickWidthDegrees,
                color,
                0.0F,
                0,
                0,
                0,
                0.0F);
    }

    public static void disc(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float radius,
            int colorA,
            int colorB,
            int strokeColor,
            float strokeWidth) {
        draw(
                graphics,
                centerX,
                centerY,
                radius,
                0.0F,
                0.0F,
                0,
                0,
                0,
                0.0F,
                0.0F,
                0,
                radius,
                colorA,
                colorB,
                strokeColor,
                strokeWidth);
    }

    private static void draw(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float radius,
            float thickness,
            float fill,
            int colorA,
            int colorB,
            int trackColor,
            float ticks,
            float tickWidth,
            int tickColor,
            float discRadius,
            int discA,
            int discB,
            int discStroke,
            float discStrokeWidth) {
        if (!(radius <= 0.5F)) {
            float extent = Math.max(radius + thickness * 0.5F, discRadius) + 14.0F;
            float x0 = centerX - extent;
            float y0 = centerY - extent;
            float x1 = centerX + extent;
            float y1 = centerY + extent;
            float poseScale = UiScale.poseScale(graphics);
            float[] a = argb(colorA);
            float[] b = argb(colorB);
            float[] track = argb(trackColor);
            float[] tickCol = argb(tickColor);
            float[] discColA = argb(discA);
            float[] discColB = argb(discB);
            float[] discStrokeCol = argb(discStroke);
            byte[] ubo = GpuUploads.packFloats(
                    UiScale.poseX(graphics, centerX, centerY),
                    UiScale.poseY(graphics, centerX, centerY),
                    extent * poseScale,
                    extent * poseScale,
                    a[0],
                    a[1],
                    a[2],
                    a[3],
                    b[0],
                    b[1],
                    b[2],
                    b[3],
                    track[0],
                    track[1],
                    track[2],
                    track[3],
                    tickCol[0],
                    tickCol[1],
                    tickCol[2],
                    tickCol[3],
                    discColA[0],
                    discColA[1],
                    discColA[2],
                    discColA[3],
                    discColB[0],
                    discColB[1],
                    discColB[2],
                    discColB[3],
                    discStrokeCol[0],
                    discStrokeCol[1],
                    discStrokeCol[2],
                    discStrokeCol[3],
                    radius * poseScale,
                    Math.max(0.0F, thickness) * poseScale,
                    Math.max(0.0F, Math.min(1.0F, fill)),
                    Math.max(0.0F, ticks),
                    Math.max(0.15F, tickWidth) * poseScale,
                    Math.max(0.0F, discRadius) * poseScale,
                    Math.max(0.0F, discStrokeWidth) * poseScale,
                    (float) (System.currentTimeMillis() % 1000000L) / 1000.0F);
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
