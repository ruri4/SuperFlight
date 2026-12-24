package one.ruri.superflight.client.hud;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.render.CountdownOverlay;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.render.RawMeteorRenderer;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import org.joml.Vector3f;

public final class VanillaHudRenderer {
    private static final int YELLOW = -11702;
    private static final int ORANGE = -25027;
    private static final int RED = -42422;
    static int WHITE = -1;
    static int GREY = -5592406;
    private static int DIM = -7697782;
    static int GREEN = -8586116;
    private static final int FULL_W = 352;
    private static final int FULL_H = 62;
    private static final int IDLE_W = 330;
    private static final int IDLE_H = 34;
    private static final int BLOCK_MARGIN_BOTTOM = 52;
    private static final float POP_CENTRE_Y = 400.0F;

    public static void onRenderHotbarPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (UiSkin.vanilla()) {
            if (!UiSpecRenderer.suspended) {
                {
                    if (!ControlPanelScreen.isOpen()
                            && !EffectEditMode.isActive()
                            && !CountdownOverlay.impactActive()) {
                        if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_HUD.get()) {
                            Minecraft mc = Minecraft.getInstance();
                            LocalPlayer player = mc.player;
                            if (player != null && !mc.gui.hud.isHidden() && !player.isSpectator()) {
                                if (ElytraPhysics.wearingUnit(player)) {
                                    int stage = FlightState.current().stage();
                                    float hudPresence = HudPresence.now();
                                    if (hudPresence > 0.0F
                                            && (stage != 0
                                                    || !FxConfig.SPEC.isLoaded()
                                                    || !FxConfig.HUD_ONLY_IN_OVERDRIVE.get())) {
                                        UiSpec.ensureLoaded();
                                        UiSpec.tickReload();
                                        refreshPalette();
                                        int guiWidth = Minecraft.getInstance()
                                                .getWindow()
                                                .getGuiScaledWidth();
                                        int guiHeight = Minecraft.getInstance()
                                                .getWindow()
                                                .getGuiScaledHeight();
                                        double time = (mc.level == null ? 0.0 : mc.level.getGameTime())
                                                + deltaTracker.getGameTimeDeltaPartialTick(false);
                                        Map<String, UiSpec.Element> spec = new HashMap<>();

                                        for (UiSpec.Element element : UiSpec.elements()) {
                                            if (element.name != null) {
                                                spec.put(element.name, element);
                                            }
                                        }

                                        boolean flying = player.isFallFlying();
                                        UiScale.pushHud(graphics, guiWidth, guiHeight);
                                        int width = 854;
                                        int height = 480;
                                        HudPop.begin(graphics, hudPresence, width / 2.0F, POP_CENTRE_Y);

                                        try {
                                            if (flying) {
                                                HudHorizon.render(graphics, guiWidth, guiHeight, 1.0F);
                                                renderFlight(graphics, mc.font, player, width, height, time, spec);
                                                renderFpm(graphics, width, height);
                                            } else {
                                                renderIdle(graphics, mc.font, player, width, height, time, spec);
                                            }
                                        } finally {
                                            HudPop.end(graphics);
                                            UiScale.popHud(graphics);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void renderFlight(
            GuiGraphicsExtractor graphics,
            Font font,
            LocalPlayer player,
            int width,
            int height,
            double time,
            Map<String, UiSpec.Element> spec) {
        FlightState flight = FlightState.current();
        int left = width / 2 - 176;
        int top = height - 52 - 62;
        backdrop(graphics, left, top, 352, 62);
        float pen = left + 8.0F;
        float row = top + 12.0F;
        pen = seg(graphics, font, VanillaHudText.value(spec, "speed", player, ""), pen, row, 1.55F, WHITE);
        pen = seg(graphics, font, " " + VanillaHudText.speedUnit(spec), pen, row, 0.85F, GREY);
        pen = seg(graphics, font, "   MACH ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, VanillaHudText.value(spec, "mach", player, "0.00"), pen, row, 1.15F, WHITE);
        pen = seg(graphics, font, "   ALT ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, VanillaHudText.value(spec, "altitude", player, "0"), pen, row, 1.55F, WHITE);
        pen = seg(graphics, font, " M   RALT ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, VanillaHudText.value(spec, "altitude_real", player, "0"), pen, row, 1.15F, WHITE);
        seg(graphics, font, " M", pen, row, 0.85F, GREY);
        pen = left + 8.0F;
        row = top + 27.0F;
        pen = seg(graphics, font, "STG ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, VanillaHudText.value(spec, "stage", player, ""), pen, row, 1.0F, WHITE);
        pen = seg(graphics, font, "   ", pen, row, 1.0F, GREY);
        pen = seg(graphics, font, VanillaHudText.value(spec, "attitude_heading", player, ""), pen, row, 0.85F, GREY);
        pen = seg(graphics, font, "  ", pen, row, 1.0F, GREY);
        pen = seg(graphics, font, VanillaHudText.value(spec, "attitude_slip", player, ""), pen, row, 0.85F, GREY);
        pen = seg(graphics, font, "  ", pen, row, 1.0F, GREY);
        seg(graphics, font, VanillaHudText.value(spec, "vertical", player, ""), pen, row, 0.85F, DIM);
        row = top + 39.0F;
        double fuel = Math.max(0.0, Math.min(100.0, flight.tank().percent()));
        int fuelColour = fuel < 10.0
                ? VanillaHudText.blink(-42422, time, 2.0, 0.3F)
                : (fuel < 25.0 ? -25027 : (fuel < 50.0 ? -11702 : GREEN));
        pen = left + 8.0F;
        pen = seg(graphics, font, "FUEL", pen, row, 0.85F, GREY);
        drawBar(graphics, pen, row + 1.0F, 56.0F, 6.0F, (float) (fuel / 100.0), fuelColour);
        pen += 60.0F;
        pen = seg(graphics, font, VanillaHudText.fuelPercentText(spec, player), pen, row, 0.85F, WHITE);
        pen += 14.0F;
        double heat = Math.max(0.0, Math.min(100.0, flight.tank().heatPercent()));
        int heatColour = flight.tank().heatCritical()
                ? VanillaHudText.blink(-42422, time, 2.0, 0.35F)
                : (flight.tank().heatWarn() ? -25027 : -2528708);
        pen = seg(graphics, font, "HEAT", pen, row, 0.85F, GREY);
        drawBar(graphics, pen, row + 1.0F, 56.0F, 6.0F, (float) (heat / 100.0), heatColour);
        pen += 60.0F;
        pen = seg(graphics, font, String.format("%.0f%%", heat), pen, row, 0.85F, WHITE);
        pen += 14.0F;
        pen = seg(graphics, font, "OD", pen, row, 0.85F, GREY);
        float odProgress = VanillaHudText.odProgress();
        int odColour = VanillaHudText.odColour(time);
        drawBar(graphics, pen, row + 1.0F, 42.0F, 6.0F, odProgress, odColour);
        pen += 46.0F;
        seg(graphics, font, VanillaHudText.odLabel(), pen, row, 0.78F, VanillaHudText.odTextColour(time));
        row = top + 52.0F;
        String warning = VanillaHudText.warningLine(player, spec, time);
        int warningColour = VanillaHudText.warningColour(time);
        pen = left + 8.0F;
        if (!warning.isEmpty()) {
            pen = seg(graphics, font, warning, pen, row, 0.85F, warningColour) + 12.0F;
        }

        String extra = VanillaHudText.extraTags(player, spec);
        if (!extra.isEmpty() && pen + font.width(extra) * 0.85F < left + 352 - 8.0F) {
            seg(graphics, font, extra, pen, row, 0.85F, GREEN);
        }
    }

    private static void renderIdle(
            GuiGraphicsExtractor graphics,
            Font font,
            LocalPlayer player,
            int width,
            int height,
            double time,
            Map<String, UiSpec.Element> spec) {
        FlightState flight = FlightState.current();
        String stage = VanillaHudText.value(spec, "stage", player, "");
        String alt = VanillaHudText.value(spec, "altitude", player, "0");
        String ralt = VanillaHudText.value(spec, "altitude_real", player, "0");
        String fuelPercent = VanillaHudText.fuelPercentText(spec, player);
        String heatPercent = String.format("%.0f%%", flight.tank().heatPercent());
        float row1Width = 8.0F
                + textWidth(font, "STG ", 0.85F)
                + textWidth(font, stage, 1.0F)
                + textWidth(font, "   ALT ", 0.85F)
                + textWidth(font, alt, 1.15F)
                + textWidth(font, " M   RALT ", 0.85F)
                + textWidth(font, ralt, 1.0F)
                + textWidth(font, " M", 0.85F)
                + 8.0F;
        float row2Width = 8.0F
                + textWidth(font, "FUEL", 0.85F)
                + 48.0F
                + textWidth(font, fuelPercent, 0.85F)
                + 12.0F
                + textWidth(font, "HEAT", 0.85F)
                + 48.0F
                + textWidth(font, heatPercent, 0.85F)
                + 8.0F;
        int blockW = Math.max(150, Math.round(Math.max(row1Width, row2Width)));
        int left = width / 2 - blockW / 2;
        int top = height - 52 - 34;
        backdrop(graphics, left, top, blockW, 34);
        float pen = left + 8.0F;
        float row = top + 9.0F;
        pen = seg(graphics, font, "STG ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, stage, pen, row, 1.0F, WHITE);
        pen = seg(graphics, font, "   ALT ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, alt, pen, row, 1.15F, WHITE);
        pen = seg(graphics, font, " M   RALT ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, ralt, pen, row, 1.0F, WHITE);
        seg(graphics, font, " M", pen, row, 0.85F, GREY);
        row = top + 21.0F;
        pen = left + 8.0F;
        double fuel = Math.max(0.0, Math.min(100.0, flight.tank().percent()));
        int fuelColour = fuel < 10.0
                ? VanillaHudText.blink(-42422, time, 2.0, 0.3F)
                : (fuel < 25.0 ? -25027 : (fuel < 50.0 ? -11702 : GREEN));
        pen = seg(graphics, font, "FUEL", pen, row, 0.85F, GREY);
        drawBar(graphics, pen, row + 1.0F, 44.0F, 6.0F, (float) (fuel / 100.0), fuelColour);
        pen += 48.0F;
        pen = seg(graphics, font, fuelPercent, pen, row, 0.85F, WHITE);
        pen += 12.0F;
        double heat = Math.max(0.0, Math.min(100.0, flight.tank().heatPercent()));
        int heatColour = flight.tank().heatCritical()
                ? VanillaHudText.blink(-42422, time, 2.0, 0.35F)
                : (flight.tank().heatWarn() ? -25027 : -2528708);
        pen = seg(graphics, font, "HEAT", pen, row, 0.85F, GREY);
        drawBar(graphics, pen, row + 1.0F, 44.0F, 6.0F, (float) (heat / 100.0), heatColour);
        pen += 48.0F;
        seg(graphics, font, heatPercent, pen, row, 0.85F, WHITE);
    }

    private static float textWidth(Font font, String text, float scale) {
        return text == null ? 0.0F : font.width(text) * scale;
    }

    private static void refreshPalette() {
        int text = UiSkin.textRgb() & 16777215;
        int accent = UiSkin.mainRgb() & 16777215;
        WHITE = 0xFF000000 | text;
        GREY = 0xFF000000 | scaleRgb(text, 0.62F);
        DIM = 0xFF000000 | scaleRgb(text, 0.42F);
        GREEN = 0xFF000000 | accent;
    }

    private static int scaleRgb(int rgb, float k) {
        int r = Math.round((rgb >> 16 & 0xFF) * k);
        int g = Math.round((rgb >> 8 & 0xFF) * k);
        int b = Math.round((rgb & 0xFF) * k);
        return Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    private static void fill(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int colour) {
        graphics.fill(left, top, right, bottom, HudFx.fade(colour));
    }

    private static void backdrop(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
        fill(graphics, left, top, left + width, top + height, -1879048192);
        fill(graphics, left, top, left + width, top + 1, 1358954495);
        fill(graphics, left, top + height - 1, left + width, top + height, 1342177280);
        fill(graphics, left, top, left + 1, top + height, 1358954495);
        fill(graphics, left + width - 1, top, left + width, top + height, 1342177280);
    }

    private static void renderFpm(GuiGraphicsExtractor graphics, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && (player.isFallFlying() || FlightState.current().hovering())) {
            if (!FreeLook.isFreeLooking() && !CameraController.isFlybyActive()) {
                Vec3 motion = player.getDeltaMovement();
                double speed = motion.length();
                if (!(speed < 0.08)) {
                    Vector3f look = new Vector3f();
                    Vector3f up = new Vector3f();
                    Vector3f right = new Vector3f();
                    RawMeteorRenderer.stageCameraBasis(look, up, right);
                    double dx = motion.x / speed;
                    double dy = motion.y / speed;
                    double dz = motion.z / speed;
                    double forward = dx * look.x + dy * look.y + dz * look.z;
                    if (!(forward < 0.15)) {
                        double rightDot = dx * right.x + dy * right.y + dz * right.z;
                        double upDot = dx * up.x + dy * up.y + dz * up.z;
                        double angleX = Math.toDegrees(Math.atan2(rightDot, forward));
                        double angleY = Math.toDegrees(Math.atan2(-upDot, forward));
                        double deadX = Math.signum(angleX) * Math.max(0.0, Math.abs(angleX) - 0.35);
                        double deadY = Math.signum(angleY) * Math.max(0.0, Math.abs(angleY) - 0.35);
                        float gain = 1.04F;
                        float limit = 32.0F;
                        float offsetX = (float) Math.max(-limit, Math.min(limit, deadX * gain));
                        float offsetY = (float) Math.max(-limit, Math.min(limit, deadY * gain));
                        float cx = width / 2.0F + offsetX;
                        float cy = height / 2.0F + offsetY;
                        HudHorizon.placeMarker(cx, cy);
                        int ix = Math.round(cx);
                        int iy = Math.round(cy);
                        int arm = 4;
                        fill(graphics, ix - 2 - arm, iy, ix - 2, iy + 1, WHITE);
                        fill(graphics, ix + 3, iy, ix + 3 + arm, iy + 1, WHITE);
                        fill(graphics, ix, iy - 2 - arm, ix + 1, iy - 2, WHITE);
                        fill(graphics, ix, iy + 3, ix + 1, iy + 3 + arm, WHITE);
                        fill(graphics, ix - 1, iy - 1, ix + 2, iy + 2, GREEN);
                    }
                }
            }
        }
    }

    private static float seg(
            GuiGraphicsExtractor graphics, Font font, String text, float x, float rowTop, float scale, int colour) {
        if (text != null && !text.isEmpty()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, rowTop - (scale - 1.0F) * 8.0F);
            graphics.pose().scale(scale, scale);
            graphics.text(font, text, 0, 0, HudFx.fade(colour), true);
            graphics.pose().popMatrix();
            return x + font.width(text) * scale;
        } else {
            return x;
        }
    }

    private static void drawBar(
            GuiGraphicsExtractor graphics, float x, float y, float width, float height, float progress, int colour) {
        int left = Math.round(x);
        int top = Math.round(y);
        int right = Math.round(x + width);
        int bottom = Math.round(y + height);
        if (right > left && bottom > top) {
            fill(graphics, left - 1, top - 1, right + 1, bottom + 1, -16777216);
            fill(graphics, left, top, right, bottom, -12961222);
            float clamped = Math.max(0.0F, Math.min(1.0F, progress));
            int filled = Math.round((right - left) * clamped);
            if (filled > 0) {
                fill(graphics, left, top, left + filled, bottom, colour);
                fill(graphics, left, top, left + filled, top + 1, 1442840575);
            }
        }
    }
}
