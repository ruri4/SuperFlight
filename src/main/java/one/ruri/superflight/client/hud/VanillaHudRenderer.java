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
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.HeatAlarm;
import one.ruri.superflight.client.render.CountdownOverlay;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.render.RawMeteorRenderer;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.client.world.ChunkSkip;
import org.joml.Vector3f;

public final class VanillaHudRenderer {
    private static final int YELLOW = -11702;
    private static final int ORANGE = -25027;
    private static final int RED = -42422;
    private static int WHITE = -1;
    private static int GREY = -5592406;
    private static int DIM = -7697782;
    private static int GREEN = -8586116;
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
        pen = seg(graphics, font, value(spec, "speed", player, ""), pen, row, 1.55F, WHITE);
        pen = seg(graphics, font, " " + speedUnit(spec), pen, row, 0.85F, GREY);
        pen = seg(graphics, font, "   MACH ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, value(spec, "mach", player, "0.00"), pen, row, 1.15F, WHITE);
        pen = seg(graphics, font, "   ALT ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, value(spec, "altitude", player, "0"), pen, row, 1.55F, WHITE);
        pen = seg(graphics, font, " M   RALT ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, value(spec, "altitude_real", player, "0"), pen, row, 1.15F, WHITE);
        seg(graphics, font, " M", pen, row, 0.85F, GREY);
        pen = left + 8.0F;
        row = top + 27.0F;
        pen = seg(graphics, font, "STG ", pen, row, 0.85F, GREY);
        pen = seg(graphics, font, value(spec, "stage", player, ""), pen, row, 1.0F, WHITE);
        pen = seg(graphics, font, "   ", pen, row, 1.0F, GREY);
        pen = seg(graphics, font, value(spec, "attitude_heading", player, ""), pen, row, 0.85F, GREY);
        pen = seg(graphics, font, "  ", pen, row, 1.0F, GREY);
        pen = seg(graphics, font, value(spec, "attitude_slip", player, ""), pen, row, 0.85F, GREY);
        pen = seg(graphics, font, "  ", pen, row, 1.0F, GREY);
        seg(graphics, font, value(spec, "vertical", player, ""), pen, row, 0.85F, DIM);
        row = top + 39.0F;
        double fuel = Math.max(0.0, Math.min(100.0, flight.tank().percent()));
        int fuelColour =
                fuel < 10.0 ? blink(-42422, time, 2.0, 0.3F) : (fuel < 25.0 ? -25027 : (fuel < 50.0 ? -11702 : GREEN));
        pen = left + 8.0F;
        pen = seg(graphics, font, "FUEL", pen, row, 0.85F, GREY);
        drawBar(graphics, pen, row + 1.0F, 56.0F, 6.0F, (float) (fuel / 100.0), fuelColour);
        pen += 60.0F;
        pen = seg(graphics, font, fuelPercentText(spec, player), pen, row, 0.85F, WHITE);
        pen += 14.0F;
        double heat = Math.max(0.0, Math.min(100.0, flight.tank().heatPercent()));
        int heatColour = flight.tank().heatCritical()
                ? blink(-42422, time, 2.0, 0.35F)
                : (flight.tank().heatWarn() ? -25027 : -2528708);
        pen = seg(graphics, font, "HEAT", pen, row, 0.85F, GREY);
        drawBar(graphics, pen, row + 1.0F, 56.0F, 6.0F, (float) (heat / 100.0), heatColour);
        pen += 60.0F;
        pen = seg(graphics, font, String.format("%.0f%%", heat), pen, row, 0.85F, WHITE);
        pen += 14.0F;
        pen = seg(graphics, font, "OD", pen, row, 0.85F, GREY);
        float odProgress = odProgress();
        int odColour = odColour(time);
        drawBar(graphics, pen, row + 1.0F, 42.0F, 6.0F, odProgress, odColour);
        pen += 46.0F;
        seg(graphics, font, odLabel(), pen, row, 0.78F, odTextColour(time));
        row = top + 52.0F;
        String warning = warningLine(player, spec, time);
        int warningColour = warningColour(time);
        pen = left + 8.0F;
        if (!warning.isEmpty()) {
            pen = seg(graphics, font, warning, pen, row, 0.85F, warningColour) + 12.0F;
        }

        String extra = extraTags(player, spec);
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
        String stage = value(spec, "stage", player, "");
        String alt = value(spec, "altitude", player, "0");
        String ralt = value(spec, "altitude_real", player, "0");
        String fuelPercent = fuelPercentText(spec, player);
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
        int fuelColour =
                fuel < 10.0 ? blink(-42422, time, 2.0, 0.3F) : (fuel < 25.0 ? -25027 : (fuel < 50.0 ? -11702 : GREEN));
        pen = seg(graphics, font, "FUEL", pen, row, 0.85F, GREY);
        drawBar(graphics, pen, row + 1.0F, 44.0F, 6.0F, (float) (fuel / 100.0), fuelColour);
        pen += 48.0F;
        pen = seg(graphics, font, fuelPercent, pen, row, 0.85F, WHITE);
        pen += 12.0F;
        double heat = Math.max(0.0, Math.min(100.0, flight.tank().heatPercent()));
        int heatColour = flight.tank().heatCritical()
                ? blink(-42422, time, 2.0, 0.35F)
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

    private static String value(Map<String, UiSpec.Element> spec, String name, LocalPlayer player, String fallback) {
        UiSpec.Element element = spec.get(name);
        if (element != null && element.visible) {
            String value = UiSpecRenderer.resolve(element, player);
            return value == null ? fallback : value;
        } else {
            return fallback;
        }
    }

    private static String speedUnit(Map<String, UiSpec.Element> spec) {
        UiSpec.Element element = spec.get("speed");
        String suffix =
                element != null && element.suffix != null && !element.suffix.isEmpty() ? element.suffix.trim() : "km/h";
        if (FxConfig.usingMps() && suffix.contains("km/h")) {
            suffix = suffix.replace("km/h", "m/s");
        }

        if (FxConfig.usingMph() && suffix.contains("km/h")) {
            suffix = suffix.replace("km/h", "mph");
        }

        return suffix;
    }

    private static String fuelPercentText(Map<String, UiSpec.Element> spec, LocalPlayer player) {
        String value = value(spec, "fuel_pct", player, "");
        return value.isEmpty()
                ? String.format("%.0f%%", FlightState.current().tank().percent())
                : value;
    }

    private static String warningLine(LocalPlayer player, Map<String, UiSpec.Element> spec, double time) {
        StringBuilder out = new StringBuilder();
        appendWarning(out, terrainWarning(spec, player));
        appendWarning(out, heatWarning());
        if (ChunkSkip.isSkipping()) {
            appendWarning(out, "CHUNK SKIP  HOVER TO LOAD");
        } else if (ChunkSkip.isFallbackLoading()) {
            appendWarning(out, "GROUND CONTACT  LOADING CHUNKS");
        } else if (ChunkSkip.isLandingCountdownActive() || ChunkSkip.isTerrainLoading()) {
            appendWarning(out, "CHUNK LOADING");
        }

        appendWarning(out, fuelWarning(spec, player));
        return out.toString();
    }

    private static void appendWarning(StringBuilder out, String text) {
        if (text != null && !text.isEmpty()) {
            if (out.length() > 0) {
                out.append("   ");
            }

            out.append(text);
        }
    }

    private static int warningColour(double time) {
        if (!terrainWarningText(player()).isEmpty()) {
            return blink(-42422, time, 2.6, 0.2F);
        } else if (HeatAlarm.active()) {
            return blink(-42422, time, 2.2, 0.35F);
        } else if (ChunkSkip.isSkipping()) {
            return blink(-11702, time, 2.0, 0.35F);
        } else {
            return !ChunkSkip.isFallbackLoading()
                            && !ChunkSkip.isLandingCountdownActive()
                            && !ChunkSkip.isTerrainLoading()
                    ? -25027
                    : -11702;
        }
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private static String terrainWarning(Map<String, UiSpec.Element> spec, LocalPlayer player) {
        return value(spec, "terrain_warning", player, terrainWarningText(player));
    }

    private static String terrainWarningText(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return "";
        }

        UiSpec.Element element = null;

        for (UiSpec.Element candidate : UiSpec.elements()) {
            if ("terrain_warning".equals(candidate.name)) {
                element = candidate;
                break;
            }
        }

        if (element == null) {
            return "";
        }

        String text = UiSpecRenderer.resolve(element, mc.player);
        return text == null ? "" : text;
    }

    private static String heatWarning() {
        if (HeatAlarm.active()) {
            return "OVERHEAT";
        } else {
            return FlightState.current().overdrive().charging() ? "CHARGING" : "";
        }
    }

    private static String fuelWarning(Map<String, UiSpec.Element> spec, LocalPlayer player) {
        return value(spec, "fuel_warning", player, "");
    }

    private static String extraTags(LocalPlayer player, Map<String, UiSpec.Element> spec) {
        FlightState flight = FlightState.current();
        StringBuilder out = new StringBuilder();
        if (flight.speedHold().locked()) {
            out.append("S-LOCK ")
                    .append(Math.round(FxConfig.displaySpeed(flight.speedHold().kmh())));
        }

        if (flight.autopilot().active()) {
            if (out.length() > 0) {
                out.append("   ");
            }

            out.append("AP ")
                    .append(Math.round(flight.autopilot().targetAltitude()))
                    .append(" M");
        }

        if (flight.borderDash().active()) {
            if (out.length() > 0) {
                out.append("   ");
            }

            String dash = value(spec, "dash_readout", player, "");
            out.append(dash.isEmpty() ? "WARP" : dash);
        }

        return out.toString();
    }

    private static void renderFpm(GuiGraphicsExtractor graphics, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && (player.isFallFlying() || FlightState.current().hovering())) {
            if (!CameraController.isFreeLooking() && !CameraController.isFlybyActive()) {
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

    private static int blink(int colour, double time, double hz, float low) {
        float phase = (float) (time * hz % 1.0);
        float k = phase < 0.5F ? 1.0F : low;
        int alpha = Math.round(255.0F * k);
        return alpha << 24 | colour & 16777215;
    }

    private static boolean overdriveBurning() {
        return FlightState.current().overdriveBurning();
    }

    private static float odProgress() {
        FlightState flight = FlightState.current();
        if (flight.overdrive().charging()) {
            int total = FlightState.Overdrive.COUNTDOWN_TICKS;
            return 1.0F - Math.min(1.0F, (float) flight.overdrive().countdownTicksLeft() / total);
        } else if (overdriveBurning()) {
            return 1.0F;
        } else if (flight.overdrive().cooldownTicks() > 0) {
            int total = FxConfig.SPEC.isLoaded() ? Math.max(1, FxConfig.STAGE3_COOLDOWN.get()) : 600;
            return Math.min(1.0F, (float) flight.overdrive().cooldownTicks() / total);
        } else {
            return 0.0F;
        }
    }

    private static int odColour(double time) {
        FlightState flight = FlightState.current();
        if (HeatAlarm.active()) {
            return -42422;
        } else if (overdriveBurning()) {
            return blink(WHITE, time, 1.4, 0.6F);
        } else if (flight.overdrive().charging()) {
            return WHITE;
        } else {
            return flight.overdrive().cooldownTicks() > 0 ? -6503192 : GREEN;
        }
    }

    private static String odLabel() {
        FlightState flight = FlightState.current();
        if (HeatAlarm.active()) {
            return "OVERHEAT";
        }

        if (overdriveBurning()) {
            return "OVERDRIVE";
        }

        if (flight.overdrive().charging()) {
            return "CHARGING";
        }

        int cooldown = flight.overdrive().cooldownTicks();
        return cooldown > 0 ? "COOLDOWN " + Math.max(0, (cooldown + 19) / 20) + "s" : "READY";
    }

    private static int odTextColour(double time) {
        if (HeatAlarm.active()) {
            return blink(-42422, time, 2.2, 0.35F);
        } else if (overdriveBurning()) {
            return blink(WHITE, time, 1.4, 0.55F);
        } else {
            return FlightState.current().overdrive().charging() ? WHITE : GREY;
        }
    }
}
