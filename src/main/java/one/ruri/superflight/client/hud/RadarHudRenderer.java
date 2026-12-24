package one.ruri.superflight.client.hud;

import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.util.Mth;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.render.GpuUploads;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;
import one.ruri.superflight.config.client.RadarSettings;

public final class RadarHudRenderer {
    private static final GuiPipeline OVERLAY_PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_radar_overlay", "core/mach_hud_radar_overlay", false, false);

    private static final float PAD_X = 14.0F;
    private static final float PAD_TOP = 14.0F;
    private static final float PAD_BOTTOM = 26.0F;
    private static final float RING_THICKNESS = 1.25F;
    private static final float SWEEP_SPEED = 1.8F;
    private static final float RANGE_LABEL_ALPHA = 0.78F;
    private static final float NORTH_LABEL_SIZE = 7.5F;
    private static final float COORD_GAP = 6.0F;
    private static final float SCREEN_EDGE = 4.0F;
    private static final float BACKDROP_ALPHA = 0.62F;

    private static final long START_NANOS = System.nanoTime();

    private RadarHudRenderer() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static void onRenderGuiPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (!RadarSettings.ENABLE_RADAR.get()
                || mc.level == null
                || mc.player == null
                || mc.player.isSpectator()
                || mc.gui.hud.isHidden()) {
            return;
        }

        float presence = RadarSettings.RADAR_ALWAYS_SHOW.get() ? 1.0F : HudPresence.now();
        if (presence <= 0.0F) {
            return;
        }

        LocalPlayer player = mc.player;

        float guiWidth = graphics.guiWidth();
        float guiHeight = graphics.guiHeight();
        float diameter = RadarSettings.RADAR_SIZE.get();
        float radius = diameter * 0.5F;
        float cx = centreX(guiWidth, radius);
        float cy = centreY(guiHeight, radius);

        float pt = deltaTracker.getGameTimeDeltaPartialTick(false);
        double px = Mth.lerp(pt, player.xo, player.getX());
        double py = Mth.lerp(pt, player.yo, player.getY());
        double pz = Mth.lerp(pt, player.zo, player.getZ());
        float headingRad = (float) Math.toRadians(player.getViewYRot(pt));
        double fwdX = -Math.sin(headingRad);
        double fwdZ = Math.cos(headingRad);
        double rightX = -Math.cos(headingRad);
        double rightZ = -Math.sin(headingRad);

        int themeRgb = UiSkin.mainRgb();
        float baseR = ((themeRgb >>> 16) & 0xFF) / 255.0F;
        float baseG = ((themeRgb >>> 8) & 0xFF) / 255.0F;
        float baseB = (themeRgb & 0xFF) / 255.0F;
        float opacity = RadarSettings.RADAR_OPACITY.get().floatValue() * HudPop.fade(presence);
        if (opacity <= 0.003F) {
            return;
        }
        float redness = FlightState.current().stage() >= 3 ? 0.65F : 0.0F;
        float offline = HudFx.offline();
        float time = (float) ((System.nanoTime() - START_NANOS) * 1.0E-9);
        graphics.pose().pushMatrix();
        HudPop.pull(graphics, presence, cx, cy);
        float poseScale = UiScale.poseScale(graphics);
        float pcx = UiScale.poseX(graphics, cx, cy);
        float pcy = UiScale.poseY(graphics, cx, cy);
        float range = RadarTracker.displayRange();
        int step = RadarTracker.cellStep();
        boolean terrainOn = RadarSettings.RADAR_TERRAIN.get() && RadarTracker.terrainSupported();

        int glassArgb = (Math.round(255.0F * BACKDROP_ALPHA * opacity) << 24) | 0x05080D;
        HudShape.roundedBox(
                graphics,
                cx - radius,
                cy - radius,
                diameter,
                diameter,
                radius,
                glassArgb,
                0,
                0.0F,
                0,
                0.0F,
                1.0F,
                0.0F,
                0.0F,
                0.0F,
                time);

        if (terrainOn && range > 0.0F && step > 0) {
            RadarTerrain.renderTerrain(
                    graphics, cx, cy, radius, diameter, pcx, pcy, poseScale, py, range, step, px, pz, fwdX, fwdZ,
                    rightX, rightZ, baseR, baseG, baseB, opacity, offline, time, redness);
        }

        byte[] overlayUbo = GpuUploads.packFloats(
                pcx,
                pcy,
                radius * poseScale,
                headingRad,
                baseR,
                baseG,
                baseB,
                opacity,
                time,
                offline,
                redness,
                terrainOn ? 1.0F : 0.0F,
                RING_THICKNESS * poseScale,
                SWEEP_SPEED,
                0.0F,
                0.0F);
        float overlayX0 = cx - radius - 10.0F;
        float overlayY0 = cy - radius - 10.0F;
        float overlaySize = diameter + 20.0F;
        HudQuads.submitHudQuad(
                graphics,
                OVERLAY_PIPELINE,
                overlayX0,
                overlayY0,
                overlayX0 + overlaySize,
                overlayY0 + overlaySize,
                -1,
                overlayUbo);

        if (RadarSettings.RADAR_BLIPS.get() && range > 0.0F) {
            RadarBlips.renderBlips(
                    graphics, cx, cy, radius, diameter, pcx, pcy, poseScale, range, px, py, pz, fwdX, fwdZ, rightX,
                    rightZ, opacity, themeRgb, offline);
        }
        renderLabels(graphics, cx, cy, radius, headingRad, range, opacity);
        if (RadarSettings.RADAR_COORDINATES.get()) {
            renderCoords(graphics, px, py, pz, cx, cy + radius + 10.5F, withAlpha(UiSkin.textRgb(), opacity));
        }
        graphics.pose().popMatrix();
    }

    static float centreX(float guiWidth, float radius) {
        return switch (RadarSettings.RADAR_CORNER.get()) {
            case TOP_RIGHT, BOTTOM_RIGHT -> guiWidth - PAD_X - radius;
            case TOP_LEFT, BOTTOM_LEFT -> PAD_X + radius;
        };
    }

    static float centreY(float guiHeight, float radius) {
        return switch (RadarSettings.RADAR_CORNER.get()) {
            case TOP_RIGHT, TOP_LEFT -> PAD_TOP + radius;
            case BOTTOM_RIGHT, BOTTOM_LEFT -> guiHeight - PAD_BOTTOM - radius;
        };
    }

    private static void renderLabels(
            GuiGraphicsExtractor graphics,
            float cx,
            float cy,
            float radius,
            float headingRad,
            float range,
            float opacity) {
        if (range <= 0.0F) {
            return;
        }

        int textRgb = UiSkin.textRgb();
        float nx = cx + (float) Math.sin(headingRad) * (radius - 11.0F);
        float ny = cy + (float) Math.cos(headingRad) * (radius - 11.0F);
        drawCenteredText(graphics, "N", nx, ny, NORTH_LABEL_SIZE, withAlpha(textRgb, opacity));

        if (!RadarSettings.RADAR_RANGE_LABEL.get()) {
            return;
        }

        String rangeText;
        if (range >= 1000.0F) {
            rangeText = String.format(Locale.ROOT, "%.1fKM", (double) range / 1000.0D);
        } else {
            rangeText = (int) Math.round(range / 10.0F) * 10 + "M";
        }
        MsdfEffects.setOutlined(true);
        float rangeY = cy + radius + (RadarSettings.RADAR_COORDINATES.get() ? 20.0F : 10.5F);
        drawCenteredText(
                graphics,
                "RANGE " + rangeText,
                cx,
                rangeY,
                NORTH_LABEL_SIZE,
                withAlpha(textRgb, opacity * RANGE_LABEL_ALPHA));
        MsdfEffects.setOutlined(false);
    }

    private static void renderCoords(
            GuiGraphicsExtractor graphics, double px, double py, double pz, float cx, float y, int color) {
        String[] parts = {"X " + Mth.floor(px), "Y " + Mth.floor(py), "Z " + Mth.floor(pz)};
        float[] widths = new float[parts.length];
        float total = COORD_GAP * (parts.length - 1);
        for (int i = 0; i < parts.length; i++) {
            // Measured with the widest digit, so the row holds still while the numbers change.
            widths[i] = textWidth(parts[i].replaceAll("\\d", "0"), NORTH_LABEL_SIZE);
            total += widths[i];
        }

        float x = Math.clamp(cx - total * 0.5F, SCREEN_EDGE, graphics.guiWidth() - SCREEN_EDGE - total);
        MsdfEffects.setOutlined(true);
        for (int i = 0; i < parts.length; i++) {
            drawText(graphics, parts[i], x, y, NORTH_LABEL_SIZE, color);
            x += widths[i] + COORD_GAP;
        }
        MsdfEffects.setOutlined(false);
    }

    private static void drawCenteredText(
            GuiGraphicsExtractor graphics, String text, float centerX, float centerY, float size, int color) {
        drawText(graphics, text, centerX - textWidth(text, size) * 0.5F, centerY, size, color);
    }

    private static boolean usesHudFont(String text, float size) {
        return !UiSkin.vanilla() && MsdfFont.supports(text, size);
    }

    private static float textWidth(String text, float size) {
        return usesHudFont(text, size)
                ? MsdfFont.width(text, size)
                : HudText.measure(Minecraft.getInstance().font, text, size / 8.0F);
    }

    private static void drawText(
            GuiGraphicsExtractor graphics, String text, float x, float centerY, float size, int color) {
        if ((color >>> 24) == 0) {
            return;
        }
        if (usesHudFont(text, size)) {
            MsdfFont.drawPlain(graphics, text, x, centerY + size * 0.35F, size, color);
            return;
        }
        Font font = Minecraft.getInstance().font;
        float scale = size / 8.0F;
        HudText.drawScaled(graphics, font, text, Math.round(x), Math.round(centerY - 4.0F * scale), scale, color);
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }
}
