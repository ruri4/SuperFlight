package one.ruri.superflight.client.theme;

/** Conversions between packed RGB colours and hue, saturation and brightness. */
public final class Hsv {
    private Hsv() {}

    public static float hue(int rgb) {
        float rr = (rgb >> 16 & 0xFF) / 255.0F;
        float gg = (rgb >> 8 & 0xFF) / 255.0F;
        float bb = (rgb & 0xFF) / 255.0F;
        float max = Math.max(rr, Math.max(gg, bb));
        float min = Math.min(rr, Math.min(gg, bb));
        float d = max - min;
        if (d <= 1.0E-6F) {
            return 0.0F;
        }

        float h;
        if (max == rr) {
            h = (gg - bb) / d;
        } else if (max == gg) {
            h = 2.0F + (bb - rr) / d;
        } else {
            h = 4.0F + (rr - gg) / d;
        }

        h *= 60.0F;
        return (h % 360.0F + 360.0F) % 360.0F;
    }

    public static float saturation(int rgb) {
        float rr = (rgb >> 16 & 0xFF) / 255.0F;
        float gg = (rgb >> 8 & 0xFF) / 255.0F;
        float bb = (rgb & 0xFF) / 255.0F;
        float max = Math.max(rr, Math.max(gg, bb));
        return max <= 1.0E-6F ? 0.0F : (max - Math.min(rr, Math.min(gg, bb))) / max;
    }

    public static float brightness(int rgb) {
        return Math.max(rgb >> 16 & 0xFF, Math.max(rgb >> 8 & 0xFF, rgb & 0xFF)) / 255.0F;
    }

    public static int rgb(float hueDegrees, float saturation, float value) {
        float h = (hueDegrees % 360.0F + 360.0F) % 360.0F / 60.0F;
        float s = clamp01(saturation);
        float v = clamp01(value);
        int i = (int) Math.floor(h) % 6;
        float f = h - (float) Math.floor(h);
        float p = v * (1.0F - s);
        float q = v * (1.0F - s * f);
        float t = v * (1.0F - s * (1.0F - f));

        return switch (i) {
            case 0 -> packed(v, t, p);
            case 1 -> packed(q, v, p);
            case 2 -> packed(p, v, t);
            case 3 -> packed(p, q, v);
            case 4 -> packed(t, p, v);
            default -> packed(v, p, q);
        };
    }

    private static int packed(float rr, float gg, float bb) {
        int ri = Math.round(clamp01(rr) * 255.0F);
        int gi = Math.round(clamp01(gg) * 255.0F);
        int bi = Math.round(clamp01(bb) * 255.0F);
        return ri << 16 | gi << 8 | bi;
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }
}
