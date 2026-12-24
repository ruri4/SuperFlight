package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.flight.FlightState;

/** Draws the overdrive charge, cooldown, and overheat status pill. */
final class HudStatusPill {
    private static final float TAG_SCALE = 0.62F;
    private static float statusOpen;
    private static long statusFrameNanos;
    private static float chargeVis;
    private static boolean wasCharging;
    private static final float PILL_OPEN = 0.07F;

    private HudStatusPill() {}

    static void drawOverheatStatus(GuiGraphicsExtractor graphics, Font font, int cx, int y, double time) {
        FlightState flight = FlightState.current();
        boolean charging = flight.overdrive().charging();
        boolean alarm = HeatAlarm.active();
        boolean overdrive = flight.overdriveBurning();
        int cooldown = Math.max(0, flight.overdrive().cooldownTicks());
        int tagColour;
        String tag;
        if (alarm) {
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 2.2));
            int alpha = (int) (255.0 * (0.45 + 0.55 * pulse));
            tag = "OVERHEAT";
            tagColour = alpha << 24 | 16726830;
        } else if (overdrive) {
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 1.4));
            int alpha = (int) (255.0 * (0.55 + 0.45 * pulse));
            tag = "OVERDRIVE";
            tagColour = alpha << 24 | 15398655;
        } else if (charging) {
            tag = "CHARGING";
            tagColour = -6498049;
        } else if (cooldown > 0) {
            tag = "COOLDOWN";
            tagColour = -9531488;
        } else {
            tag = "READY";
            tagColour = -8405025;
        }

        HudText.drawScaled(graphics, font, tag, cx - HudText.measure(font, tag, 0.62F) / 2, y - 10, 0.62F, tagColour);
        int halfMax = 85;
        if (!charging) {
            wasCharging = false;
        }

        boolean resting = !charging && !overdrive && cooldown <= 0;
        float targetOpen = resting ? 0.07F : 1.0F;
        long nowNanos = System.nanoTime();
        float statusDt =
                statusFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float) (nowNanos - statusFrameNanos) / 1.0E9F);
        statusFrameNanos = nowNanos;
        statusOpen = statusOpen + (targetOpen - statusOpen) * Math.min(1.0F, statusDt * 9.0F);
        int openHalf = Math.max(5, Math.round(halfMax * statusOpen));
        if (resting) {
            float blink = 0.45F + 0.55F * (0.5F + 0.5F * (float) Math.sin(time * 0.25));
            drawPill(graphics, cx, y, 6, (int) (255.0F * blink) << 24 | 16777215);
        } else if (alarm) {
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, 1142956064);
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 2.2));
            int alpha = (int) (255.0 * (0.45 + 0.55 * pulse));
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, alpha << 24 | 16726830);
        } else if (overdrive) {
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, 1142956064);
            double pulse = 0.5 + 0.5 * Math.abs(Math.sin(time * 1.4));
            int alpha = (int) (255.0 * (0.55 + 0.45 * pulse));
            graphics.fill(cx - halfMax, y, cx + halfMax, y + 2, alpha << 24 | 15398655);
        } else if (charging) {
            int total = FlightState.Overdrive.COUNTDOWN_TICKS;
            float targetCharge =
                    1.0F - Math.min(1.0F, (float) flight.overdrive().countdownTicksLeft() / total);
            if (!wasCharging) {
                chargeVis = 0.0F;
                wasCharging = true;
            }

            chargeVis = chargeVis + (targetCharge - chargeVis) * Math.min(1.0F, statusDt * 14.0F);
            graphics.fill(cx - openHalf, y - 1, cx + openHalf, y, -2002200321);
            graphics.fill(cx - openHalf, y + 2, cx + openHalf, y + 3, -2002200321);
            int half = Math.round(openHalf * chargeVis);
            if (half > 0) {
                graphics.fill(cx - half, y, cx + half, y + 2, -4200449);
            }
        } else {
            int total = (int) Math.max(1L, cooldownTotalTicks());
            graphics.fill(cx - openHalf, y - 1, cx + openHalf, y, -2002200321);
            graphics.fill(cx - openHalf, y + 2, cx + openHalf, y + 3, -2002200321);
            int half = Math.round(openHalf * Math.min(1.0F, (float) cooldown / total));
            if (half > 0) {
                float pulseCooldown = 0.55F + 0.45F * Math.abs((float) Math.sin(time * 0.22));
                int alphaCooldown = (int) (255.0F * pulseCooldown);
                graphics.fill(cx - half, y, cx + half, y + 2, alphaCooldown << 24 | 8368383);
            }

            if (openHalf <= 7) {
                float blink = 0.45F + 0.55F * (0.5F + 0.5F * (float) Math.sin(time * 0.25));
                drawPill(graphics, cx, y, 6, (int) (255.0F * blink) << 24 | 16777215);
            }
        }
    }

    private static void drawPill(GuiGraphicsExtractor graphics, int cx, int y, int halfWidth, int colour) {
        graphics.fill(cx - halfWidth, y, cx + halfWidth, y + 2, colour);
        graphics.fill(cx - halfWidth + 1, y - 1, cx + halfWidth - 1, y + 3, colour);
    }

    private static long cooldownTotalTicks() {
        return FxConfig.SPEC.isLoaded() ? Math.max(1, FxConfig.STAGE3_COOLDOWN.get()) : 400L;
    }
}
