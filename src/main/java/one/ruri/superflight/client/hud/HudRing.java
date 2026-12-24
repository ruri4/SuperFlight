package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;

public final class HudRing {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_ring", "core/mach_hud_ring", false, false);

    private HudRing() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static boolean available() {
        return true;
    }

    public static void draw(
            GuiGraphicsExtractor graphics,
            float left,
            float top,
            float width,
            float height,
            float radius,
            float thickness,
            int baseColor,
            float sweep,
            float speed,
            float tail,
            float time) {
        if (!(width <= 1.0F) && !(height <= 1.0F) && !(thickness <= 0.0F)) {
            float centerX = left + width * 0.5F;
            float centerY = top + height * 0.5F;
            float halfW = width * 0.5F;
            float halfH = height * 0.5F;
            float margin = Math.max(6.0F, thickness * 4.0F);
            float x0 = left - margin;
            float y0 = top - margin;
            float x1 = left + width + margin;
            float y1 = top + height + margin;
            float poseScale = UiScale.poseScale(graphics);
            float[] base = argb(baseColor);
            byte[] ubo = GpuUploads.packFloats(
                    UiScale.poseX(graphics, centerX, centerY),
                    UiScale.poseY(graphics, centerX, centerY),
                    halfW * poseScale,
                    halfH * poseScale,
                    base[0],
                    base[1],
                    base[2],
                    base[3],
                    Math.min(radius, Math.min(halfW, halfH)) * poseScale,
                    Math.max(0.5F, thickness) * poseScale,
                    time,
                    Math.max(0.0F, Math.min(1.0F, sweep)),
                    speed,
                    Math.max(0.02F, Math.min(0.5F, tail)),
                    0.0F,
                    HudFx.offline());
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
