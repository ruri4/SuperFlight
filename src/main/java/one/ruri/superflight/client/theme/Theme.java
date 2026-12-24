package one.ruri.superflight.client.theme;

import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.TrailSettings;

/** The colours the player picked, and the shades derived from them. */
public final class Theme {
    private Theme() {}

    public static int rgb() {
        return TrailSettings.THEME_COLOR.get();
    }

    public static float r() {
        return (rgb() >> 16 & 0xFF) / 255.0F;
    }

    public static float g() {
        return (rgb() >> 8 & 0xFF) / 255.0F;
    }

    public static float b() {
        return (rgb() & 0xFF) / 255.0F;
    }

    public static int textRgb() {
        return TrailSettings.THEME_TEXT_COLOR.get();
    }

    public static int textBright() {
        return textRgb();
    }

    public static int text() {
        return scale(textRgb(), 0.88F);
    }

    public static int textDim() {
        return scale(textRgb(), 0.72F);
    }

    public static int accentBright() {
        return liftPacked(rgb(), 0.3F);
    }

    public static int accent() {
        return rgb();
    }

    public static int accentDim() {
        return scale(rgb(), 0.75F);
    }

    private static int accentDeep() {
        return scale(rgb(), 0.5F);
    }

    private static int scale(int rgb, float k) {
        int ri = Math.round((rgb >> 16 & 0xFF) * k);
        int gi = Math.round((rgb >> 8 & 0xFF) * k);
        int bi = Math.round((rgb & 0xFF) * k);
        return clamp255(ri) << 16 | clamp255(gi) << 8 | clamp255(bi);
    }

    private static int liftPacked(int rgb, float amount) {
        float k = clamp01(amount);
        int ri = Math.round((rgb >> 16 & 0xFF) + (255 - (rgb >> 16 & 0xFF)) * k);
        int gi = Math.round((rgb >> 8 & 0xFF) + (255 - (rgb >> 8 & 0xFF)) * k);
        int bi = Math.round((rgb & 0xFF) + (255 - (rgb & 0xFF)) * k);
        return clamp255(ri) << 16 | clamp255(gi) << 8 | clamp255(bi);
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    public static void setHsv(boolean textTarget, float hueDegrees, float saturation, float value) {
        int packedRgb = Hsv.rgb(hueDegrees, saturation, value);
        if (textTarget) {
            ConfigStore.set(TrailSettings.THEME_TEXT_COLOR, packedRgb);
        } else {
            ConfigStore.set(TrailSettings.THEME_COLOR, packedRgb);
        }
    }

    public static int remap(int argb) {
        int alpha = argb >>> 24 & 0xFF;
        if (alpha == 0) {
            return argb;
        }

        float rr = (argb >> 16 & 0xFF) / 255.0F;
        float gg = (argb >> 8 & 0xFF) / 255.0F;
        float bb = (argb & 0xFF) / 255.0F;
        float luma = 0.299F * rr + 0.587F * gg + 0.114F * bb;
        boolean neutral = Hsv.saturation(argb) < 0.14F;
        if (!neutral) {
            float h = Hsv.hue(argb);
            if (h < 185.0F || h > 245.0F) {
                return argb;
            }
        }

        int role;
        if (neutral) {
            if (luma < 0.4F) {
                return argb;
            }

            if (luma >= 0.9F) {
                role = textBright();
            } else if (luma >= 0.68F) {
                role = text();
            } else {
                role = textDim();
            }
        } else if (luma >= 0.74F) {
            role = accentBright();
        } else if (luma >= 0.6F) {
            role = accent();
        } else if (luma >= 0.4F) {
            role = accentDim();
        } else {
            role = accentDeep();
        }

        return alpha << 24 | role & 16777215;
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }
}
