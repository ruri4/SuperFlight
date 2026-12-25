package one.ruri.superflight.client.ui.draw;

import one.ruri.superflight.client.hud.shape.HudShape;

/** Geometric shape, border, bar, and colour mixing helpers for panel drawing. */
public final class PanelShapes {
    private PanelShapes() {}

    public static void gradientV(float x, float y, float width, float height, int topColor, int bottomColor) {
        if (PanelPalette.vanilla) {
            PanelDraw.fill(x, y, width, height, topColor);
        } else {
            int bands = Math.max(6, Math.min(48, Math.round(height)));

            for (int i = 0; i < bands; i++) {
                float t = (float) i / (bands - 1);
                PanelDraw.fill(x, y + height * i / bands, width, height / bands + 0.5F, mix(topColor, bottomColor, t));
            }
        }
    }

    public static void hline(float x, float y, float width, int color) {
        float thickness = Math.max(1.0F, PanelDraw.scale) / PanelDraw.scale;
        PanelDraw.fill(x, y, width, thickness, color);
    }

    public static void vline(float x, float y, float height, int color) {
        float thickness = Math.max(1.0F, PanelDraw.scale) / PanelDraw.scale;
        PanelDraw.fill(x, y, thickness, height, color);
    }

    public static void stroke(float x, float y, float width, float height, int color) {
        hline(x, y, width, color);
        float thickness = Math.max(1.0F, PanelDraw.scale) / PanelDraw.scale;
        hline(x, y + height - thickness, width, color);
        vline(x, y, height, color);
        vline(x + width - thickness, y, height, color);
    }

    public static void box(
            float x,
            float y,
            float width,
            float height,
            float radius,
            int fillColor,
            int strokeColor,
            float strokeWidth) {
        if (!PanelPalette.vanilla) {
            if (HudShape.available()) {
                HudShape.roundedBox(
                        PanelDraw.graphics,
                        PanelDraw.sx(x),
                        PanelDraw.sy(y),
                        PanelDraw.sl(width),
                        PanelDraw.sl(height),
                        PanelDraw.sl(radius),
                        PanelDraw.tint(fillColor),
                        PanelDraw.tint(strokeColor),
                        PanelDraw.sl(strokeWidth),
                        0,
                        0.0F,
                        1.0F,
                        0.0F,
                        0.0F,
                        0.02F,
                        0.0F);
            } else {
                if (fillColor >>> 24 != 0) {
                    PanelDraw.fill(x, y, width, height, fillColor);
                }

                if (strokeColor >>> 24 != 0) {
                    stroke(x, y, width, height, strokeColor);
                }
            }
        } else {
            if (fillColor >>> 24 != 0) {
                PanelDraw.fill(x, y, width, height, fillColor);
                if (fillColor == PanelPalette.CARD) {
                    stroke(x, y, width, height, -11908534);
                } else {
                    bevel(x, y, width, height);
                }

                if (strokeColor == PanelPalette.BLUE || strokeColor == PanelPalette.BLUE_BRIGHT) {
                    stroke(x, y, width, height, -1);
                }
            }

            if (strokeColor >>> 24 != 0 && fillColor >>> 24 == 0) {
                stroke(x, y, width, height, strokeColor);
            }
        }
    }

    public static void bevel(float x, float y, float width, float height) {
        float t = Math.max(1.0F, PanelDraw.scale) / PanelDraw.scale;
        stroke(x, y, width, height, -16777216);
        hline(x + t, y + t, width - 2.0F * t, -4934476);
        vline(x + t, y + t, height - 2.0F * t, -4934476);
        hline(x + t, y + height - 2.0F * t, width - 2.0F * t, -12105913);
        vline(x + width - 2.0F * t, y + t, height - 2.0F * t, -12105913);
    }

    public static void inset(float x, float y, float width, float height) {
        float t = Math.max(1.0F, PanelDraw.scale) / PanelDraw.scale;
        stroke(x, y, width, height, -16777216);
        hline(x + t, y + t, width - 2.0F * t, -12961222);
        vline(x + t, y + t, height - 2.0F * t, -12961222);
        hline(x + t, y + height - 2.0F * t, width - 2.0F * t, -9539986);
        vline(x + width - 2.0F * t, y + t, height - 2.0F * t, -9539986);
    }

    public static void vanillaButton(float x, float y, float width, float height, boolean hover, boolean enabled) {
        PanelDraw.fill(x, y, width, height, enabled ? (hover ? -3158065 : PanelPalette.SURFACE) : PanelPalette.PALE2);
        bevel(x, y, width, height);
        if (hover && enabled) {
            stroke(x, y, width, height, -1);
        }
    }

    public static void bar(
            float x, float y, float width, float height, float progress, int trackColor, int startColor, int endColor) {
        PanelDraw.fill(x, y, width, height, trackColor);
        float clamped = Math.max(0.0F, Math.min(1.0F, progress));
        if (!(clamped <= 0.002F)) {
            if (PanelPalette.vanilla) {
                PanelDraw.fill(x, y, width * clamped, height, startColor);
                hline(x, y, width * clamped, mix(startColor, -1, 0.35F));
            } else {
                int segments = Math.max(2, Math.round(width * 0.12F));

                for (int i = 0; i < segments; i++) {
                    float from = (float) i / segments;
                    if (from >= clamped) {
                        break;
                    }

                    float to = Math.min((float) (i + 1) / segments, clamped);
                    float t = (from + to) * 0.5F;
                    PanelDraw.fill(
                            x + width * from, y, width * (to - from) + 0.4F, height, mix(startColor, endColor, t));
                }
            }
        }
    }

    public static int mix(int from, int to, float t) {
        float clamped = Math.max(0.0F, Math.min(1.0F, t));
        int a = Math.round((from >>> 24 & 0xFF) + ((to >>> 24 & 0xFF) - (from >>> 24 & 0xFF)) * clamped);
        int r = Math.round((from >>> 16 & 0xFF) + ((to >>> 16 & 0xFF) - (from >>> 16 & 0xFF)) * clamped);
        int g = Math.round((from >>> 8 & 0xFF) + ((to >>> 8 & 0xFF) - (from >>> 8 & 0xFF)) * clamped);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * clamped);
        return a << 24 | r << 16 | g << 8 | b;
    }
}
