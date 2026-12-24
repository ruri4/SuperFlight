package one.ruri.superflight.client.hud;

import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.theme.Theme;

/** Color, tinting, blending, and pulse helpers for HUD elements. */
final class HudColors {
    private static final int OD_READY_RGB = 15398655;
    private static final int OD_CHARGE_RGB = 10279167;
    private static final int OD_COOLDOWN_RGB = 16747068;
    private static final int OD_HEAT_RGB = 16734490;

    private HudColors() {}

    static int heatRgb(int color) {
        if (HudFrame.frameHeat <= 0.001F) {
            return color;
        }

        float k = HudFrame.frameHeat;
        int r = Math.round((color >>> 16 & 0xFF) * (1.0F - k) + 255.0F * k);
        int g = Math.round((color >>> 8 & 0xFF) * (1.0F - k) + 140.0F * k);
        int b = Math.round((color & 0xFF) * (1.0F - k) + 15.0F * k);
        return color & 0xFF000000 | r << 16 | g << 8 | b;
    }

    static int odRgb() {
        int rgb = switch (HudFrame.odState) {
            case 2 -> 10279167;
            case 3 -> 16777215;
            case 4 -> 16734490;
            case 5 -> 16747068;
            default -> 15398655;
        };
        return themed(rgb);
    }

    static int withAlpha(int rgb, float alpha) {
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        return a << 24 | rgb & 16777215;
    }

    static int sheenColor(float px, float py, float gx0, float gy0, float gx1, float gy1, float shift) {
        float dx = gx1 - gx0;
        float dy = gy1 - gy0;
        float t = ((px - gx0) * dx + (py - gy0) * dy) / (dx * dx + dy * dy);
        t = Math.max(0.0F, Math.min(1.0F, t));
        float f = t * 6.0F;
        int index = Math.max(0, Math.min(5, (int) f));
        float local = Math.max(0.0F, Math.min(1.0F, f - index));
        int from = hslArgb((shift + index * 60.0F) % 360.0F, 0.98F, 0.62F, 0.62F);
        int to = hslArgb((shift + (index + 1) * 60.0F) % 360.0F, 0.98F, 0.62F, 0.62F);
        return lerpArgb(from, to, local);
    }

    static int lerpArgb(int from, int to, float t) {
        int a = Math.round((from >>> 24) + ((to >>> 24) - (from >>> 24)) * t);
        int r = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * t);
        int g = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * t);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    static int hslArgb(float hueDegrees, float saturation, float lightness, float alpha) {
        return withAlpha(hslRgb(hueDegrees, saturation, lightness), alpha);
    }

    static int hslRgb(float hueDegrees, float saturation, float lightness) {
        float hue = (hueDegrees % 360.0F + 360.0F) % 360.0F / 360.0F;
        float q = lightness < 0.5F ? lightness * (1.0F + saturation) : lightness + saturation - lightness * saturation;
        float p = 2.0F * lightness - q;
        float r = hueToChannel(p, q, hue + 0.33333334F);
        float g = hueToChannel(p, q, hue);
        float b = hueToChannel(p, q, hue - 0.33333334F);
        return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
    }

    static float hueToChannel(float p, float q, float t) {
        float value = t;
        if (value < 0.0F) {
            value++;
        }

        if (value > 1.0F) {
            value--;
        }

        if (value < 0.16666667F) {
            return p + (q - p) * 6.0F * value;
        } else if (value < 0.5F) {
            return q;
        } else {
            return value < 0.6666667F ? p + (q - p) * (0.6666667F - value) * 6.0F : p;
        }
    }

    static int fuelLevelRgb() {
        double pct = FlightState.current().tank().percent();
        if (pct < 10.0) {
            return 16726830;
        } else if (pct < 25.0) {
            return 16747068;
        } else {
            return pct < 50.0 ? 16765514 : 0;
        }
    }

    static int withAlphaFraction(int color, float alpha) {
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        return a << 24 | color & 16777215;
    }

    static int brakeStageColor() {
        float on = HudEase.seconds() * 5.0F % 1.0F < 0.55F ? 1.0F : 0.22F;
        return Math.round(255.0F * on) << 24 | 16747068;
    }

    static int ringColor(float alphaFraction) {
        int alpha = Math.max(0, Math.min(255, Math.round(alphaFraction * 255.0F)));
        return alpha << 24 | 16777215;
    }

    static int chargeColor() {
        String state = HudReadouts.chargeLabel();

        float pulse = switch (state) {
            case "OVERHEAT" -> 0.45F + 0.55F * Math.abs((float) Math.sin(HudEase.seconds() * 2.2F));
            case "OVERDRIVE" -> 0.55F + 0.45F * Math.abs((float) Math.sin(HudEase.seconds() * 1.4F));
            default -> 1.0F;
        };

        int rgb = switch (state) {
            case "OVERHEAT" -> 16726830;
            case "OVERDRIVE" -> 15398655;
            case "CHARGING" -> 10279167;
            case "COOLDOWN" -> 7245728;
            default -> 8372191;
        };
        rgb = themed(rgb);
        int alpha = Math.round(255.0F * pulse);
        return alpha << 24 | rgb;
    }

    static int chunkColor() {
        if (HudReadouts.chunkLabel().startsWith("CHUNK LOADING")) {
            float pulse =
                    0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(HudEase.seconds() * 2.0F * 3.1415927F * 3.0F));
            return Math.round(255.0F * pulse) << 24 | themed(16765514);
        } else {
            return "CHUNK SKIP".equals(HudReadouts.chunkLabel())
                    ? 0xFF000000 | themed(8374783)
                    : 0xFF000000 | themed(15398655);
        }
    }

    static int lockColor() {
        float pulse = 0.55F + 0.45F * (0.5F + 0.5F * (float) Math.sin(HudEase.seconds() * 2.0F * 3.1415927F * 0.8F));
        int alpha = FlightState.current().speedHold().ignitePulseTicks() > 0 ? 255 : Math.round(255.0F * pulse);
        return alpha << 24 | 11069126;
    }

    static int themed(int rgb) {
        return Theme.remap(0xFF000000 | rgb & 16777215) & 16777215;
    }

    static int warnTint(int color) {
        if (HudFrame.frameRed <= 0.001F) {
            return color;
        }

        float warm = Math.min(1.0F, HudFrame.frameRed);
        float beat = warningBeatCpu(HudEase.seconds()) * warm;
        float toRed = warm * (1.0F - beat * 0.85F);
        int r = Math.round((color >>> 16 & 0xFF) * (1.0F - toRed) + 255.0F * toRed);
        int g = Math.round((color >>> 8 & 0xFF) * (1.0F - toRed) + 59.0F * toRed);
        int b = Math.round((color & 0xFF) * (1.0F - toRed) + 46.0F * toRed);
        float white = beat * 0.9F;
        if (white > 0.001F) {
            r = Math.round(r * (1.0F - white) + 255.0F * white);
            g = Math.round(g * (1.0F - white) + 255.0F * white);
            b = Math.round(b * (1.0F - white) + 255.0F * white);
        }

        return color & 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    static float warningBeatCpu(float time) {
        float p = time * 0.8F % 1.0F;
        float first = smoothCpu(0.0F, 0.018F, p) * (1.0F - smoothCpu(0.12F, 0.165F, p));
        float second = smoothCpu(0.22F, 0.238F, p) * (1.0F - smoothCpu(0.33F, 0.395F, p));
        return Math.max(first, second);
    }

    static float smoothCpu(float edge0, float edge1, float x) {
        float t = Math.max(0.0F, Math.min(1.0F, (x - edge0) / Math.max(1.0E-6F, edge1 - edge0)));
        return t * t * (3.0F - 2.0F * t);
    }

    static int autopilotColor(boolean dry) {
        if (dry) {
            return -11702;
        }

        if (!FlightState.current().autopilot().inputWarning()) {
            return lockColor();
        }

        float pulse = 0.3F + 0.7F * (0.5F + 0.5F * (float) Math.sin(HudEase.seconds() * 2.0F * 3.1415927F * 5.5F));
        return Math.round(255.0F * pulse) << 24 | 16726830;
    }

    static int odColor() {
        float secs = HudEase.seconds();
        if (HudFrame.odState == 1) {
            float pulse = 0.45F + 0.55F * (0.5F + 0.5F * (float) Math.sin(secs * 2.0F * 3.1415927F * 2.0F));
            return Math.round(255.0F * pulse) << 24 | themed(15398655);
        } else if (HudFrame.odState == 5) {
            float pulse =
                    0.4F + 0.6F * (0.5F + 0.5F * (float) Math.sin(HudFrame.odPhaseTime * 2.0F * 3.1415927F * 1.2F));
            return Math.round(255.0F * pulse) << 24 | 16747068;
        } else {
            return HudFrame.odState == 4 ? -42726 : 0xFF000000 | odRgb();
        }
    }

    static int verticalColor() {
        double vertical = Math.abs(FlightReadings.verticalSpeed());
        float blinkHz = 0.6F + (float) Math.min(0.9, vertical * 0.03);
        float pulse = 0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(HudEase.seconds() * 2.0F * 3.1415927F * blinkHz));
        int rgb = FlightReadings.verticalSpeed() > 0.0 ? 5563291 : 16735050;
        int alpha = Math.round(255.0F * pulse);
        return alpha << 24 | rgb;
    }

    static int terrainWarningColor() {
        float pulse = 0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(HudEase.seconds() * 2.0F * 3.1415927F * 5.0F));
        return Math.round(255.0F * pulse) << 24 | 16735050;
    }

    static int fuelWarningColor() {
        boolean dry = FlightState.current().tank().empty();
        if (HeatAlarm.critical()) {
            return -29681;
        }

        if (HeatAlarm.warm()) {
            return -29681;
        }

        float rate = dry ? 6.0F : 3.0F;
        float on = HudEase.seconds() * rate % 1.0F < 0.55F ? 1.0F : 0.22F;
        int rgb = 16726830;
        return Math.round(255.0F * on) << 24 | rgb;
    }
}
