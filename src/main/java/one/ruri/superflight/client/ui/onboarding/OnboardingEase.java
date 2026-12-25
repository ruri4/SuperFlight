package one.ruri.superflight.client.ui.onboarding;

import net.minecraft.util.ARGB;
import net.minecraft.util.Util;

/** Easing and color helpers for the onboarding screen. */
final class OnboardingEase {
    private OnboardingEase() {}

    static float breathe() {
        return (float) Math.sin(Util.getMillis() / 620.0);
    }

    static float progress(long start, long durationMs) {
        return start < 0L
                ? 0.0F
                : Math.max(0.0F, Math.min(1.0F, (float) (Util.getMillis() - start) / (float) durationMs));
    }

    static float smooth(float t) {
        float x = Math.max(0.0F, Math.min(1.0F, t));
        return x * x * (3.0F - 2.0F * x);
    }

    static float easeOut(float t) {
        float x = Math.max(0.0F, Math.min(1.0F, t));
        return 1.0F - (1.0F - x) * (1.0F - x);
    }

    static float easeIn(float t) {
        float x = Math.max(0.0F, Math.min(1.0F, t));
        return x * x;
    }

    static int withAlpha(int color, float alpha) {
        int a = (int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        return a << 24 | color & 16777215;
    }

    static int tint(float red, float green, float blue, float alpha) {
        return ARGB.colorFromFloat(
                Math.clamp(alpha, 0.0F, 1.0F),
                Math.clamp(red, 0.0F, 1.0F),
                Math.clamp(green, 0.0F, 1.0F),
                Math.clamp(blue, 0.0F, 1.0F));
    }

    static int lerpColor(int a, int b, float t) {
        float x = Math.max(0.0F, Math.min(1.0F, t));
        int aa = a >>> 24 & 0xFF;
        int ar = a >>> 16 & 0xFF;
        int ag = a >>> 8 & 0xFF;
        int ab = a & 0xFF;
        int ba = b >>> 24 & 0xFF;
        int br = b >>> 16 & 0xFF;
        int bg = b >>> 8 & 0xFF;
        int bb = b & 0xFF;
        return (int) (aa + (ba - aa) * x) << 24
                | (int) (ar + (br - ar) * x) << 16
                | (int) (ag + (bg - ag) * x) << 8
                | (int) (ab + (bb - ab) * x);
    }
}
