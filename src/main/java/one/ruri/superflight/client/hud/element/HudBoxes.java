package one.ruri.superflight.client.hud.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import one.ruri.superflight.client.hud.frame.HudColors;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.theme.Theme;

/** Decorative HUD rectangles, perimeter chase segments, and soft glow blits. */
public final class HudBoxes {
    private static final Identifier SOFT_GLOW =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/soft_glow.png");
    private static final float[] PERIMETER_A = new float[2];
    private static final float[] PERIMETER_B = new float[2];

    private HudBoxes() {}

    public static void renderRect(GuiGraphicsExtractor g, UiSpec.Element e, int screenW, int screenH) {
        int anchorX = switch (e.anchor) {
            case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
            case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> screenW;
            default -> screenW / 2;
        };

        int anchorY = switch (e.anchor) {
            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> screenH;
            default -> screenH / 2;
        };
        int rx = Math.round(anchorX + e.marginX - e.width / 2.0F);
        int ry = Math.round(anchorY + e.marginY - e.size / 2.0F);
        int rw = Math.round(e.width);
        int rh = Math.round(e.size);
        float tsec = (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
        float pulse = e.pulse ? 0.55F + 0.45F * (0.5F + 0.5F * (float) Math.sin(tsec * e.pulseSpeed)) : 1.0F;
        if (e.glowColor != 0 && e.glowRadius > 0.0F) {
            float blur = e.glowRadius * (0.6F + 0.4F * pulse);
            float glowAlpha = (e.glowColor >>> 24 & 0xFF) / 255.0F * 0.9F * pulse;
            drawSoftGlowRect(
                    g,
                    Math.round(rx - blur),
                    Math.round(ry - blur),
                    Math.round(rw + blur * 2.0F),
                    Math.round(rh + blur * 2.0F),
                    Theme.remap(e.glowColor) & 16777215,
                    glowAlpha);
        }

        if (e.gradientTop != 0 || e.gradientBottom != 0) {
            float perimeter = 2.0F * (rw + rh);
            float head = tsec * 1.9F % 1.0F * perimeter;
            float tailLength = Math.min(perimeter * 0.18F, 120.0F);

            for (int s = 0; s < 14; s++) {
                float a0 = (head - tailLength * s / 14.0F + perimeter) % perimeter;
                float a1 = (a0 + tailLength / 14.0F) % perimeter;
                int alpha = Math.round(229.5F * (1.0F - s / 14.0F));
                drawPerimeterSegment(g, a0, a1, rx, ry, rw, rh, alpha << 24 | 16777215);
            }
        }

        int plateAlpha = Math.round(255.0F * pulse);
        if (e.gradientTop == 0 && e.gradientBottom == 0) {
            g.fill(rx, ry, rx + rw, ry + rh, plateAlpha << 24 | Theme.remap(e.color) & 16777215);
        } else {
            int top = plateAlpha << 24 | Theme.remap(e.gradientTop) & 16777215;
            int bottom = plateAlpha << 24 | Theme.remap(e.gradientBottom) & 16777215;
            if (e.gradientMid != 0) {
                int mid = plateAlpha << 24 | e.gradientMid & 16777215;
                int midY = ry + rh / 2;
                g.fillGradient(rx, ry, rx + rw, midY, top, mid);
                g.fillGradient(rx, midY, rx + rw, ry + rh, mid, bottom);
            } else {
                g.fillGradient(rx, ry, rx + rw, ry + rh, top, bottom);
            }
        }

        g.enableScissor(rx, ry, rx + rw, ry + rh);
        int baseTop = HudColors.withAlpha(16777215, 0.86F);
        int baseMid = HudColors.withAlpha(16448255, 0.84F);
        int baseBottom = HudColors.withAlpha(16776447, 0.86F);
        int midY = ry + Math.round(rh * 0.55F);
        g.fillGradient(rx, ry, rx + rw, midY, baseTop, baseMid);
        g.fillGradient(rx, midY, rx + rw, ry + rh, baseMid, baseBottom);
        float shift = tsec * 90.0F % 360.0F;
        float slide = (float) Math.sin(tsec * 0.9F) * rw * 0.6F;
        float gx0 = rx - rw * 0.2F;
        float gy0 = ry;
        float gx1 = rx + rw * 1.2F;
        float gy1 = ry + rh;
        int strips = Math.max(
                16,
                Math.min(
                        512,
                        Math.round(rw
                                * Math.max(
                                        1, Minecraft.getInstance().getWindow().getGuiScale())
                                / 2.0F)));

        for (int i = 0; i < strips; i++) {
            float sx0 = rx + (float) rw * i / strips;
            float sx1 = rx + (float) rw * (i + 1) / strips;
            float px = (sx0 + sx1) * 0.5F - slide;
            int top = HudColors.sheenColor(px, ry, gx0, gy0, gx1, gy1, shift);
            int bottom = HudColors.sheenColor(px, ry + rh, gx0, gy0, gx1, gy1, shift);
            g.fillGradient(Math.round(sx0), ry, Math.round(sx1) + 1, ry + rh, top, bottom);
        }

        for (int i = 0; i < 4; i++) {
            float phase = tsec * (0.65F + i * 0.12F) + i * 1.9F;
            float cx = rx + rw * (0.5F + 0.35F * (float) Math.sin(phase));
            float cy = ry + rh * (0.5F + 0.32F * (float) Math.cos(phase * 1.1F + i));
            float radius = Math.max(rw, rh) * (0.6F + 0.15F * i);
            float hue = (shift + i * 85.0F) % 360.0F;
            drawSoftGlow(g, cx, cy, radius, HudColors.hslRgb(hue, 1.0F, 0.78F), 0.1F * pulse);
        }

        g.disableScissor();
        if (e.borderColor != 0 && e.borderWidth > 0.0F) {
            int b = Math.max(1, Math.round(e.borderWidth));
            int bc = Theme.remap(e.borderColor);
            g.fill(rx, ry, rx + rw, ry + b, bc);
            g.fill(rx, ry + rh - b, rx + rw, ry + rh, bc);
            g.fill(rx, ry, rx + b, ry + rh, bc);
            g.fill(rx + rw - b, ry, rx + rw, ry + rh, bc);
        }
    }

    static void drawPerimeterSegment(
            GuiGraphicsExtractor g, float from, float to, int rx, int ry, int rw, int rh, int argb) {
        perimeterPoint(from, rx, ry, rw, rh, PERIMETER_A);
        perimeterPoint(to, rx, ry, rw, rh, PERIMETER_B);
        float dx = PERIMETER_B[0] - PERIMETER_A[0];
        float dy = PERIMETER_B[1] - PERIMETER_A[1];
        int steps = Math.max(2, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy) / 1.5));
        int soft = (argb >>> 24 & 0xFF) / 3 << 24 | argb & 16777215;

        for (int s = 0; s <= steps; s++) {
            float t = (float) s / steps;
            int x = Math.round(PERIMETER_A[0] + dx * t);
            int y = Math.round(PERIMETER_A[1] + dy * t);
            g.fill(x - 2, y - 2, x + 2, y + 2, soft);
            g.fill(x - 1, y - 1, x + 1, y + 1, argb);
        }
    }

    static void perimeterPoint(float distance, int rx, int ry, int rw, int rh, float[] out) {
        float perimeter = 2.0F * (rw + rh);
        float p = (distance % perimeter + perimeter) % perimeter;
        if (p < rw) {
            out[0] = rx + p;
            out[1] = ry;
        } else {
            p -= rw;
            if (p < rh) {
                out[0] = rx + rw;
                out[1] = ry + p;
            } else {
                p -= rh;
                if (p < rw) {
                    out[0] = rx + rw - p;
                    out[1] = ry + rh;
                } else {
                    p -= rw;
                    out[0] = rx;
                    out[1] = ry + rh - p;
                }
            }
        }
    }

    static void drawSoftGlow(GuiGraphicsExtractor g, float cx, float cy, float radius, int rgb, float alpha) {
        int size = Math.round(radius * 2.0F);
        if (size >= 2) {
            int tint = net.minecraft.util.ARGB.colorFromFloat(
                    Math.clamp(alpha * 2.4F, 0.0F, 1.0F),
                    (rgb >> 16 & 0xFF) / 255.0F,
                    (rgb >> 8 & 0xFF) / 255.0F,
                    (rgb & 0xFF) / 255.0F);
            g.blit(
                    GuiPipeline.TEXTURED,
                    SOFT_GLOW,
                    Math.round(cx - radius),
                    Math.round(cy - radius),
                    0.0F,
                    0.0F,
                    size,
                    size,
                    64,
                    64,
                    64,
                    64,
                    tint);
        }
    }

    static void drawSoftGlowRect(GuiGraphicsExtractor g, int x, int y, int width, int height, int rgb, float alpha) {
        if (width > 0 && height > 0 && !(alpha <= 0.0F)) {
            int tint = net.minecraft.util.ARGB.colorFromFloat(
                    Math.clamp(alpha, 0.0F, 1.0F),
                    (rgb >> 16 & 0xFF) / 255.0F,
                    (rgb >> 8 & 0xFF) / 255.0F,
                    (rgb & 0xFF) / 255.0F);
            g.blit(GuiPipeline.TEXTURED, SOFT_GLOW, x, y, 0.0F, 0.0F, width, height, 64, 64, 64, 64, tint);
        }
    }
}
