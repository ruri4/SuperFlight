package one.ruri.superflight.client.camera;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.hud.MsdfFont;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.hud.UiSkin;

/** Manages camera distance zoom state, smoothing, persistence, and HUD chip. */
public final class CameraZoom {
    static double distanceZoom = 1.0;
    private static double distanceZoomTarget = 1.0;
    private static long zoomSmoothLastNanos;
    private static long zoomHudLastChangeMs;
    private static final long ZOOM_HUD_LINGER_MS = 3000L;
    private static boolean zoomLevelLoaded;
    private static boolean zoomLevelDirty;
    private static int zoomLevelIdleTicks;
    private static final double ZOOM_DEFAULT = 1.0;
    private static final double ZOOM_HARD_MAX = 12.0;

    private CameraZoom() {}

    public static double distanceZoom() {
        return distanceZoom;
    }

    public static double zoomTarget() {
        return distanceZoomTarget;
    }

    public static boolean zoomIsDefault() {
        return Math.abs(distanceZoomTarget - 1.0) <= 0.001;
    }

    public static boolean zoomHudVisible() {
        return System.currentTimeMillis() - zoomHudLastChangeMs < 3000L;
    }

    private static double zoomStep() {
        return Math.max(0.1, CameraController.config(FxConfig.CAMERA_ZOOM_STEP, 0.5));
    }

    private static double zoomMax() {
        return Math.min(12.0, Math.max(1.0, CameraController.config(FxConfig.CAMERA_ZOOM_MAX, 6.0)));
    }

    private static double clampZoom(double value) {
        return Math.max(1.0, Math.min(zoomMax(), value));
    }

    private static void ensureZoomLevel() {
        if (!zoomLevelLoaded) {
            zoomLevelLoaded = true;
            if (FxConfig.SPEC.isLoaded() && Math.abs(zoomStep() - 1.12) < 0.001) {
                FxConfig.setValue(FxConfig.CAMERA_ZOOM_STEP, 0.5);
                FxConfig.saveClient();
            }

            distanceZoomTarget = clampZoom(FxConfig.SPEC.isLoaded() ? FxConfig.camZoomLevel() : 1.0);
            distanceZoom = distanceZoomTarget;
        }
    }

    static void cycleDistance() {
        ensureZoomLevel();
        double next = distanceZoomTarget + zoomStep();
        if (next > zoomMax() + 1.0E-4) {
            next = 1.0;
        }

        distanceZoomTarget = clampZoom(next);
        zoomHudLastChangeMs = System.currentTimeMillis();
        zoomLevelDirty = true;
        zoomLevelIdleTicks = 0;
    }

    private static void resetZoom() {
        ensureZoomLevel();
        distanceZoomTarget = 1.0;
        zoomHudLastChangeMs = System.currentTimeMillis();
        zoomLevelDirty = true;
        zoomLevelIdleTicks = 0;
        CameraNotice.showNotice("CAMERA ×1.00 DEFAULT");
    }

    static void flushZoomLevelIfIdle(boolean anyHeld) {
        if (zoomLevelDirty) {
            if (anyHeld) {
                zoomLevelIdleTicks = 0;
            } else {
                zoomLevelIdleTicks++;
                if (zoomLevelIdleTicks >= 20) {
                    zoomLevelDirty = false;
                    zoomLevelIdleTicks = 0;
                    if (FxConfig.SPEC.isLoaded()) {
                        FxConfig.setValue(FxConfig.CAMERA_ZOOM_LEVEL, distanceZoomTarget);
                        FxConfig.saveClient();
                    }
                }
            }
        }
    }

    static void tickZoomSmoothing() {
        ensureZoomLevel();
        long now = System.nanoTime();
        double dt = zoomSmoothLastNanos == 0L ? 0.016 : (now - zoomSmoothLastNanos) / 1.0E9;
        zoomSmoothLastNanos = now;
        dt = Math.max(0.001, Math.min(0.25, dt));
        double seconds = CameraController.config(FxConfig.CAMERA_ZOOM_SMOOTH_SECONDS, 0.22);
        if (seconds <= 0.001) {
            distanceZoom = distanceZoomTarget;
        } else {
            double alpha = 1.0 - Math.exp(-dt / (seconds / 3.0));
            distanceZoom = distanceZoom + (distanceZoomTarget - distanceZoom) * alpha;
            if (Math.abs(distanceZoomTarget - distanceZoom) < 5.0E-4) {
                distanceZoom = distanceZoomTarget;
            }
        }
    }

    static void drawZoomChip(GuiGraphicsExtractor hud) {
        Minecraft mc = Minecraft.getInstance();
        if (CameraController.mode == 1 || CameraController.mode == 2) {
            if (mc.gui != null && mc.player != null && mc.gui.screen() == null && !mc.gui.hud.isHidden()) {
                if (zoomHudVisible() && !zoomIsDefault()) {
                    boolean vanilla = UiSkin.vanilla();
                    String value = String.format(Locale.ROOT, "×%.2f", distanceZoomTarget);
                    String label = "CAMERA " + value;
                    int guiWidth = mc.getWindow().getGuiScaledWidth();
                    int guiHeight = mc.getWindow().getGuiScaledHeight();
                    UiScale.pushHud(hud, guiWidth, guiHeight);
                    float size = 8.0F;
                    float textWidth = vanilla ? mc.font.width(label) * 0.9F : MsdfFont.width(label, size);
                    int x = (int) ((854.0F - textWidth) / 2.0F);
                    int y = 251;
                    int color = -1;
                    hud.fill(x - 4, y - 2, (int) (x + textWidth + 4.0F), y + 10, -1879048192);
                    if (vanilla) {
                        hud.pose().pushMatrix();
                        hud.pose().translate(x, y);
                        hud.pose().scale(0.9F, 0.9F);
                        hud.text(mc.font, label, 0, 0, color, true);
                        hud.pose().popMatrix();
                    } else {
                        MsdfFont.drawPlain(hud, label, x, y + 7.0F, size, color);
                    }

                    UiScale.popHud(hud);
                }
            }
        }
    }
}
