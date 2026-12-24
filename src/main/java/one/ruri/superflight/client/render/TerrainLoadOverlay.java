package one.ruri.superflight.client.render;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.hud.HudLayout;
import one.ruri.superflight.config.client.EffectSettings;

public class TerrainLoadOverlay {
    private static float visStickRoll;
    private static float visStickPitch;
    private static long stickFrameNanos;

    private static int pulse(float r, float g, float b) {
        float pulse = 0.75F + 0.25F * (float) Math.sin(System.nanoTime() / 1.0E8);
        return 0xFF000000 | (int) (r * pulse) << 16 | (int) (g * pulse) << 8 | (int) (b * pulse);
    }

    public static boolean hideVanillaCrosshair() {
        Minecraft mc = Minecraft.getInstance();
        if (CameraController.isActive()) {
            return true;
        }

        boolean hideInFlight = EffectSettings.HIDE_CROSSHAIR_IN_FLIGHT.get();
        return hideInFlight && RealisticFlight.isRealisticFlying(mc.player);
    }

    public static void onRenderCrosshairPre(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {}

    private static void drawStick(GuiGraphicsExtractor hud, Minecraft mc) {
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        if (HudLayout.visible(HudLayout.Element.STICK)) {
            float[] stickCentre = HudLayout.centre(HudLayout.Element.STICK, sw, sh);
            int cx = Math.round(stickCentre[0]);
            int cy = Math.round(stickCentre[1]);
            float stickScale = HudLayout.scale(HudLayout.Element.STICK);
            int radius = Math.max(10, Math.round(24.0F * stickScale));
            long now = System.nanoTime();
            float dt = stickFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float) (now - stickFrameNanos) / 1.0E9F);
            stickFrameNanos = now;
            float k = 1.0F - (float) Math.exp(-dt / 0.028F);
            visStickRoll = visStickRoll + (RealisticFlight.getStickRoll() - visStickRoll) * k;
            visStickPitch = visStickPitch + (RealisticFlight.getStickPitch() - visStickPitch) * k;
            drawDiamondOutline(hud, cx, cy, radius, 1726543103);
            drawDisc(hud, cx, cy, 1, -1996488705);
            float roll = visStickRoll;
            float pitch = visStickPitch;
            float sum = Math.abs(roll) + Math.abs(pitch);
            if (sum > 1.0F) {
                roll /= sum;
                pitch /= sum;
            }

            int bx = cx + Math.round(roll * radius);
            int by = cy + Math.round(pitch * radius);
            drawDisc(hud, bx, by, 4, -8398593);
            drawDisc(hud, bx, by, 2, -1);
        }
    }

    private static void drawDiamondOutline(GuiGraphicsExtractor hud, int cx, int cy, int radius, int color) {
        for (int t = 0; t <= radius; t++) {
            hud.fill(cx + t, cy - radius + t, cx + t + 1, cy - radius + t + 1, color);
            hud.fill(cx + radius - t, cy + t, cx + radius - t + 1, cy + t + 1, color);
            hud.fill(cx - t, cy + radius - t, cx - t + 1, cy + radius - t + 1, color);
            hud.fill(cx - radius + t, cy - t, cx - radius + t + 1, cy - t + 1, color);
        }
    }

    private static void drawRingSmooth(GuiGraphicsExtractor hud, int cx, int cy, int radius, int color) {
        int inner = radius - 1;

        for (int dy = -radius; dy <= radius; dy++) {
            int outerX = (int) Math.sqrt(radius * radius - dy * dy);
            if (outerX > 0) {
                int innerX = Math.abs(dy) < inner ? (int) Math.sqrt(inner * inner - dy * dy) : -1;
                if (innerX < 0) {
                    hud.fill(cx - outerX, cy + dy, cx + outerX + 1, cy + dy + 1, color);
                } else {
                    hud.fill(cx - outerX, cy + dy, cx - innerX + 1, cy + dy + 1, color);
                    hud.fill(cx + innerX, cy + dy, cx + outerX + 1, cy + dy + 1, color);
                }
            }
        }
    }

    private static void drawDisc(GuiGraphicsExtractor hud, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.sqrt(radius * radius - dy * dy);
            hud.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }
}
