package one.ruri.superflight.client.hud.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.util.Mth;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.client.hud.*;
import one.ruri.superflight.client.hud.radar.RadarHudRenderer;
import one.ruri.superflight.client.hud.text.MsdfFont;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.client.theme.Theme;
import one.ruri.superflight.config.client.HudSettings;
import one.ruri.superflight.config.client.RadarSettings;

/** Faint horizon, compass and pitch lines aligned with the rendered world. Lengths are in HUD stage units from the screen centre. */
public final class HudHorizon {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("mach_hud_horizon", "core/mach_hud_horizon", false, false);
    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final String[] AXES = {" -Z", "", " +X", "", " +Z", "", " -X", ""};
    private static final int LINE_COLOR = 0xFF7FC9FF;
    private static final float MAX_PITCH = 89.5F * Mth.DEG_TO_RAD;
    private static final float OFF_SCREEN = 100000.0F;
    private static final float MARKER_LABEL_FADE = 0.25F;
    private static final float MARKER_CLEAR = 20.0F;
    private static final float HOP_SLACK = 4.0F;
    private static final float HOP_SECONDS = 0.15F;
    /** How far each compass label has moved over the flight marker, 0 on the line and 1 above the marker. */
    private static final float[] HOPS = new float[COMPASS.length];

    private static long lastFrameNanos;
    private static float markerX = OFF_SCREEN;
    private static float markerY = OFF_SCREEN;

    private HudHorizon() {}

    /** An area with readouts in it, where the guide fades out. */
    private record KeepOut(float x, float y, float halfW, float halfH, float radius) {
        float visibility(float px, float py) {
            float edgeX = Math.abs(px - this.x) - this.halfW + this.radius;
            float edgeY = Math.abs(py - this.y) - this.halfH + this.radius;
            float outside = Mth.sqrt(Mth.square(Math.max(edgeX, 0.0F)) + Mth.square(Math.max(edgeY, 0.0F)))
                    + Math.min(Math.max(edgeX, edgeY), 0.0F)
                    - this.radius;
            return ease(-2.0F, 10.0F, outside);
        }
    }

    /** Camera angles in radians: nose up, right bank and clockwise from north are positive. */
    // The array only carries per-frame regions, and this record is never compared or used as a key.
    @SuppressWarnings("ArrayRecordComponent")
    private record View(
            float centreX,
            float centreY,
            float halfW,
            float halfH,
            float focal,
            float pitch,
            float roll,
            float heading,
            float markerX,
            float markerY,
            KeepOut[] keepOuts) {
        float horizonY() {
            return this.focal * (float) Math.tan(this.pitch);
        }

        float tilt() {
            return Math.max(Math.abs(this.pitch), Math.abs(this.roll)) * Mth.RAD_TO_DEG;
        }

        /** Signed so the arrow points towards the horizon, 0 while the horizon is on screen. */
        float arrow() {
            float reach = Math.abs(this.halfW * Mth.sin(this.roll)) + Math.abs(this.halfH * Mth.cos(this.roll));
            float y = this.horizonY();
            return Math.signum(y) * ease(0.8F, 1.0F, Math.abs(y) / reach);
        }

        float visibility(float x, float y) {
            float cos = Mth.cos(this.roll);
            float sin = Mth.sin(this.roll);
            float px = x * cos + y * sin;
            float py = y * cos - x * sin;
            float shown = 1.0F - Math.clamp((Math.abs(x) - 145.0F) / 185.0F, 0.0F, 1.0F);
            for (KeepOut area : this.keepOuts) {
                shown *= area.visibility(px, py);
            }
            float distance = Mth.sqrt(Mth.square(px - this.markerX) + Mth.square((py - this.markerY) * 1.6F));
            return shown * Math.max(MARKER_LABEL_FADE, ease(11.0F, MARKER_CLEAR, distance));
        }

        /** Marker position along and below the horizon frame, matching the label coordinates. */
        float markerAlong() {
            return this.markerX * Mth.cos(this.roll) - this.markerY * Mth.sin(this.roll);
        }

        float markerDown() {
            return this.markerX * Mth.sin(this.roll) + this.markerY * Mth.cos(this.roll);
        }

        /** The marker is wider than it is tall, so a banked label needs more room to clear it. */
        float markerClearance() {
            return MARKER_CLEAR * Mth.sqrt(Mth.square(Mth.sin(this.roll)) + Mth.square(Mth.cos(this.roll) / 1.6F));
        }
    }

    /** Stage position of the flight marker. The guide is drawn first, so it uses the position from the previous frame. */
    public static void placeMarker(float x, float y) {
        markerX = x;
        markerY = y;
    }

    public static void render(GuiGraphicsExtractor graphics, int guiWidth, int guiHeight, float opacity) {
        HudSettings.HorizonGuide guide = HudSettings.HORIZON_GUIDE.get();
        if (guide == HudSettings.HorizonGuide.OFF
                || opacity <= 0.002F
                || FreeLook.isFreeLooking()
                || CameraController.isFlybyActive()) {
            return;
        }

        View view = view(guiWidth, guiHeight);
        placeMarker(OFF_SCREEN, OFF_SCREEN);
        float tilt = view.tilt();
        float strength = Math.min(1.0F, (0.36F + 0.28F * ease(15.0F, 55.0F, tilt)) * guide.strength()) * opacity;
        float ladder = HudSettings.HORIZON_PITCH_LINES.get() ? strength * ease(18.0F, 36.0F, tilt) : 0.0F;
        drawLines(graphics, view, strength, ladder);

        graphics.pose().pushMatrix();
        graphics.pose().translate(view.centreX(), view.centreY());
        graphics.pose().rotate(-view.roll());
        if (HudSettings.HORIZON_COMPASS.get()) {
            drawCompass(graphics, view, strength);
        }
        drawPitchNumbers(graphics, view, ladder);
        graphics.pose().popMatrix();
    }

    private static View view(int guiWidth, int guiHeight) {
        MachRender.CameraBasis basis = MachRender.stageCameraBasis(Minecraft.getInstance());
        float scale = UiScale.hud(guiWidth, guiHeight);
        float halfW = guiWidth * 0.5F / scale;
        float halfH = guiHeight * 0.5F / scale;
        float pitch = Math.clamp((float) Math.asin(Math.clamp(basis.forward().y, -1.0F, 1.0F)), -MAX_PITCH, MAX_PITCH);
        float roll = (float) Math.atan2(-basis.right().y, basis.up().y);
        float heading = (float) Math.atan2(basis.forward().x, -basis.forward().z);
        float centreX = UiScale.HUD_STAGE_W * 0.5F;
        float centreY = UiScale.HUD_STAGE_H - halfH;
        return new View(
                centreX,
                centreY,
                halfW,
                halfH,
                halfH / basis.tanHalfFov(),
                pitch,
                roll,
                heading,
                markerX - centreX,
                markerY - centreY,
                keepOuts(guiWidth, guiHeight, scale));
    }

    private static KeepOut[] keepOuts(int guiWidth, int guiHeight, float scale) {
        float readoutsY = (UiSkin.vanilla() ? 397.0F : 389.0F) - (UiScale.HUD_STAGE_H - guiHeight * 0.5F / scale);
        KeepOut readouts = new KeepOut(4.0F, readoutsY, 176.0F, 31.0F, 18.0F);
        KeepOut hotbar = new KeepOut(0.0F, (guiHeight * 0.5F - 11.0F) / scale, 91.0F / scale, 11.0F / scale, 0.0F);
        if (!RadarSettings.ENABLE_RADAR.get()) {
            KeepOut none = new KeepOut(OFF_SCREEN, OFF_SCREEN, 0.0F, 0.0F, 0.0F);
            return new KeepOut[] {readouts, hotbar, none, none};
        }

        float radius = RadarSettings.RADAR_SIZE.get() * 0.5F;
        float x = (RadarHudRenderer.centreX(guiWidth, radius) - guiWidth * 0.5F) / scale;
        float y = RadarHudRenderer.centreY(guiHeight, radius) - guiHeight * 0.5F;
        KeepOut radar = new KeepOut(x, y / scale, radius / scale, radius / scale, radius / scale);
        KeepOut labels = new KeepOut(x, (y + radius + 15.25F) / scale, 58.0F / scale, 9.5F / scale, 0.0F);
        return new KeepOut[] {readouts, hotbar, radar, labels};
    }

    private static void drawLines(GuiGraphicsExtractor graphics, View view, float strength, float ladder) {
        int color = UiSkin.vanilla() ? UiSkin.mainRgb() : Theme.remap(LINE_COLOR);
        KeepOut[] areas = view.keepOuts();
        float[] params = new float[40];
        params[0] = UiScale.poseX(graphics, view.centreX(), view.centreY());
        params[1] = UiScale.poseY(graphics, view.centreX(), view.centreY());
        params[2] = UiScale.poseScale(graphics);
        params[3] = view.focal();
        params[4] = (color >>> 16 & 0xFF) / 255.0F;
        params[5] = (color >>> 8 & 0xFF) / 255.0F;
        params[6] = (color & 0xFF) / 255.0F;
        params[7] = HudSettings.HORIZON_COMPASS.get() ? strength : 0.0F;
        params[8] = Mth.cos(view.roll());
        params[9] = Mth.sin(view.roll());
        params[10] = view.pitch();
        params[11] = view.heading();
        params[12] = strength;
        params[13] = ladder;
        params[14] = HudSettings.HORIZON_ARROW.get() ? view.arrow() * strength : 0.0F;
        params[15] = HudFx.offline();
        params[36] = view.markerX();
        params[37] = view.markerY();
        params[38] = HudSettings.HORIZON_LINE_WIDTH.get().floatValue();
        params[39] = HudSettings.HUD_OUTLINE.get().floatValue();
        for (int i = 0; i < areas.length; i++) {
            params[16 + i * 4] = areas[i].x();
            params[17 + i * 4] = areas[i].y();
            params[18 + i * 4] = areas[i].halfW();
            params[19 + i * 4] = areas[i].halfH();
            params[32 + i] = areas[i].radius();
        }

        HudQuads.submitHudQuad(
                graphics,
                PIPELINE,
                view.centreX() - view.halfW(),
                view.centreY() - view.halfH(),
                view.centreX() + view.halfW(),
                view.centreY() + view.halfH(),
                -1,
                GpuUploads.packFloats(params));
    }

    private static void drawCompass(GuiGraphicsExtractor graphics, View view, float alpha) {
        float y = view.horizonY();
        float scale = HudSettings.HORIZON_LABEL_SIZE.get().floatValue();
        boolean axes = HudSettings.HORIZON_AXES.get();
        long now = System.nanoTime();
        float step = (now - lastFrameNanos) * 1.0E-9F / HOP_SECONDS;
        lastFrameNanos = now;
        for (int i = 0; i < COMPASS.length; i++) {
            float offset = Mth.wrapDegrees(i * 45.0F - view.heading() * Mth.RAD_TO_DEG);
            if (Math.abs(offset) > 62.0F) {
                continue;
            }

            float x = view.focal() * (float) Math.tan(offset * Mth.DEG_TO_RAD) / Mth.cos(view.pitch());
            float centre = y - 8.0F - 2.5F * scale;
            centre -= hop(view, i, x, centre, step, scale);
            String text = axes ? COMPASS[i] + AXES[i] : COMPASS[i];
            float size = (i % 2 == 0 ? 7.0F : 5.5F) * scale;
            drawLabel(graphics, text, x, centre + 2.5F * scale, size, alpha * view.visibility(x, centre));
        }
    }

    /** Distance to raise a label so it sits above the flight marker instead of on it. */
    private static float hop(View view, int label, float x, float centre, float step, float scale) {
        float clearance = view.markerClearance() + 2.5F * (scale - 1.0F);
        float reach = MARKER_CLEAR + 8.0F * (scale - 1.0F);
        float overlap = centre - (view.markerDown() - clearance);
        // A raised label needs to move further away before it drops, so it does not flicker at the edge.
        float slack = HOPS[label] > 0.0F ? HOP_SLACK : 0.0F;
        boolean blocked = Math.abs(x - view.markerAlong()) < reach + slack
                && overlap > 0.0F
                && overlap < clearance * 2.0F + slack;
        HOPS[label] = Math.clamp(HOPS[label] + (blocked ? step : -step), 0.0F, 1.0F);
        return ease(0.0F, 1.0F, HOPS[label]) * Math.clamp(overlap, 0.0F, clearance * 2.0F + HOP_SLACK);
    }

    private static void drawPitchNumbers(GuiGraphicsExtractor graphics, View view, float alpha) {
        float scale = HudSettings.HORIZON_LABEL_SIZE.get().floatValue();
        float x = 76.0F + 4.0F * scale;
        for (int angle = -80; angle <= 80; angle += 10) {
            float offset = angle - view.pitch() * Mth.RAD_TO_DEG;
            if (angle == 0 || Math.abs(offset) > 17.0F) {
                continue;
            }

            float y = -view.focal() * (float) Math.tan(offset * Mth.DEG_TO_RAD);
            float shown = alpha * (1.0F - ease(8.0F, 17.0F, Math.abs(offset))) * view.visibility(x, y);
            drawLabel(graphics, Integer.toString(Math.abs(angle)), x, y + 2.0F * scale, 5.5F * scale, shown);
        }
    }

    private static void drawLabel(
            GuiGraphicsExtractor graphics, String text, float x, float baseline, float size, float alpha) {
        int color = Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | UiSkin.textRgb() & 0xFFFFFF;
        if (color >>> 24 < 4) {
            return;
        }

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, baseline);
        if (UiSkin.vanilla()
                || !MsdfFont.supports(text, size)
                || !MsdfFont.drawPlain(graphics, text, -MsdfFont.width(text, size) * 0.5F, 0.0F, size, color)) {
            Font font = Minecraft.getInstance().font;
            graphics.pose().scale(size / 8.0F, size / 8.0F);
            graphics.text(font, text, -font.width(text) / 2, -7, HudFx.fill(color), true);
        }
        graphics.pose().popMatrix();
    }

    private static float ease(float from, float to, float value) {
        float t = Math.clamp((value - from) / (to - from), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
