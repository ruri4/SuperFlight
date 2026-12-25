package one.ruri.superflight.client.hud.vanilla;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.*;
import one.ruri.superflight.client.hud.element.HudHorizon;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.client.render.meteor.RawMeteorRenderer;
import one.ruri.superflight.client.render.overlay.CountdownOverlay;
import one.ruri.superflight.client.ui.panel.ControlPanelScreen;
import one.ruri.superflight.config.client.HudSettings;
import org.joml.Vector3f;

public final class VanillaHudRenderer {

    static int WHITE = -1;
    static int GREY = -5592406;
    static int DIM = -7697782;
    static int GREEN = -8586116;

    private static final float POP_CENTRE_Y = 400.0F;

    public static void onRenderHotbarPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (UiSkin.vanilla()) {
            if (!UiSpecRenderer.suspended) {
                {
                    if (!ControlPanelScreen.isOpen()
                            && !EffectEditMode.isActive()
                            && !CountdownOverlay.impactActive()) {
                        if (HudSettings.ENABLE_HUD.get()) {
                            Minecraft mc = Minecraft.getInstance();
                            LocalPlayer player = mc.player;
                            if (player != null && !mc.gui.hud.isHidden() && !player.isSpectator()) {
                                if (ElytraPhysics.wearingUnit(player)) {
                                    int stage = FlightState.current().stage();
                                    float hudPresence = HudPresence.now();
                                    if (hudPresence > 0.0F
                                            && (stage != 0 || !HudSettings.HUD_ONLY_IN_OVERDRIVE.get())) {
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
                                                VanillaHudPanels.renderFlight(
                                                        graphics, mc.font, player, width, height, time, spec);
                                                renderFpm(graphics, width, height);
                                            } else {
                                                VanillaHudPanels.renderIdle(
                                                        graphics, mc.font, player, width, height, time, spec);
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

    static void backdrop(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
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

    static float seg(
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

    static void drawBar(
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
