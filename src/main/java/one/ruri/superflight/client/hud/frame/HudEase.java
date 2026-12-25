package one.ruri.superflight.client.hud.frame;

import one.ruri.superflight.client.hud.FlightSpeed;
import one.ruri.superflight.client.hud.spec.UiSpec;

/** Shared easing, wrapping, and timing helpers for HUD animations. */
public final class HudEase {
    private HudEase() {}

    public static float flowAmount(UiSpec.Element element) {
        float threshold = element.effectThreshold;
        return smoothstep(threshold - 50.0F, threshold + 50.0F, (float) FlightSpeed.measuredKmh());
    }

    static float flowSpeed(UiSpec.Element element) {
        return 0.55F
                + Math.min(2.2F, (float) FlightSpeed.measuredKmh() / 900.0F) * Math.max(0.1F, element.effectSpeedScale);
    }

    public static float seconds() {
        return (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
    }

    static float fract(float value) {
        return value - (float) Math.floor(value);
    }

    static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    static float smoothstep(float edge0, float edge1, float value) {
        float t = Math.max(0.0F, Math.min(1.0F, (value - edge0) / (edge1 - edge0)));
        return t * t * (3.0F - 2.0F * t);
    }

    static float odEaseOut(float t) {
        float x = clamp01(t);
        float inv = 1.0F - x;
        return 1.0F - inv * inv * inv;
    }

    static float odEaseInOut(float t) {
        float x = clamp01(t);
        return x * x * (3.0F - 2.0F * x);
    }
}
