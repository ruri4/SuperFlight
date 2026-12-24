package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;
import one.ruri.superflight.config.client.HudSettings;

public final class HudFpm {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_fpm", "core/mach_hud_fpm", false, false);
    private static final float GAP_SIN = 0.342F;

    private HudFpm() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static boolean available() {
        return true;
    }

    public static void draw(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float radius,
            float thickness,
            float wingLength,
            float dotRadius,
            int color,
            int dotColor,
            float warp,
            float heat,
            float heatAlpha) {
        if (radius < 0.5F) {
            return;
        }

        float margin = Math.max(6.0F, radius * 0.6F + wingLength + thickness * 4.0F);
        float poseScale = UiScale.poseScale(graphics);
        byte[] ubo = GpuUploads.packFloats(
                UiScale.poseX(graphics, centerX, centerY),
                UiScale.poseY(graphics, centerX, centerY),
                HudFx.offline(),
                HudSettings.HUD_OUTLINE.get().floatValue(),
                (color >>> 16 & 0xFF) / 255.0F,
                (color >>> 8 & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F,
                (color >>> 24 & 0xFF) / 255.0F,
                (dotColor >>> 16 & 0xFF) / 255.0F,
                (dotColor >>> 8 & 0xFF) / 255.0F,
                (dotColor & 0xFF) / 255.0F,
                (dotColor >>> 24 & 0xFF) / 255.0F,
                radius * poseScale,
                Math.max(0.5F, thickness) * poseScale,
                GAP_SIN,
                Math.max(1.0F, wingLength) * poseScale,
                Math.max(0.8F, dotRadius) * poseScale,
                Math.max(0.0F, Math.min(1.0F, warp)),
                Math.max(0.0F, Math.min(1.0F, heat)),
                Math.max(0.0F, Math.min(1.0F, heatAlpha)));
        HudQuads.submitHudQuad(
                graphics,
                PIPELINE,
                centerX - radius - wingLength - margin,
                centerY - radius - margin,
                centerX + radius + wingLength + margin,
                centerY + radius + margin,
                -1,
                ubo);
    }
}
