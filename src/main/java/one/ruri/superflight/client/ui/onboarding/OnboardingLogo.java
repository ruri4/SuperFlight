package one.ruri.superflight.client.ui.onboarding;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

/** Renders the onboarding logo, reticle, and shockwave rings. */
final class OnboardingLogo {
    private static final Identifier LOGO =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/onboarding/logo.png");

    private OnboardingLogo() {}

    static void drawLogo(GuiGraphicsExtractor g, float zoom, float alpha, float bobY, float centerY) {
        float a = Math.max(0.0F, Math.min(1.0F, alpha));
        if (!(a <= 0.01F)) {
            float maxW = Math.min(518.4F, 430.0F);
            float maxH = 183.6F;
            float fit = Math.min(maxW / 1024.0F, maxH / 591.0F) * zoom;
            int dw = Math.max(1, (int) (1024.0F * fit));
            int dh = Math.max(1, (int) (591.0F * fit));
            int cx = 480;
            int cy = (int) (centerY + bobY);
            long now = Util.getMillis();
            float breath = (float) Math.sin(now / 620.0);
            drawLogoReticle(g, cx, cy, (int) (dw * 0.62F), (int) (dh * 0.92F), now, a * 0.32F);
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate((float) cx, (float) cy);
            float glow = 0.5F + 0.5F * (float) Math.sin(now / 1050.0);
            g.blit(
                    GuiPipeline.TEXTURED,
                    LOGO,
                    (int) (-dw * 0.515F),
                    (int) (-dh * 0.515F),
                    0.0F,
                    0.0F,
                    (int) (dw * 1.03F),
                    (int) (dh * 1.03F),
                    dw,
                    dh,
                    OnboardingEase.tint(0.5F, 0.82F, 1.15F, a * (0.13F + 0.07F * glow)));
            g.blit(
                    GuiPipeline.TEXTURED,
                    LOGO,
                    (int) (-dw * 0.545F),
                    (int) (-dh * 0.545F),
                    0.0F,
                    0.0F,
                    (int) (dw * 1.09F),
                    (int) (dh * 1.09F),
                    dw,
                    dh,
                    OnboardingEase.tint(0.35F, 0.62F, 1.0F, a * (0.07F + 0.04F * glow)));
            float sheen = 1.0F + 0.13F * (0.5F + 0.5F * (float) Math.sin(now / 780.0)) + 0.02F * breath;
            g.blit(
                    GuiPipeline.TEXTURED,
                    LOGO,
                    -dw / 2,
                    -dh / 2,
                    0.0F,
                    0.0F,
                    dw,
                    dh,
                    dw,
                    dh,
                    OnboardingEase.tint(sheen, sheen, sheen + 0.05F, a));
            if (a > 0.35F) {
                g.blit(
                        GuiPipeline.TEXTURED,
                        LOGO,
                        -dw / 2 - 2,
                        -dh / 2,
                        0.0F,
                        0.0F,
                        dw,
                        dh,
                        dw,
                        dh,
                        OnboardingEase.tint(0.35F, 0.85F, 1.3F, a * 0.09F));
                g.blit(
                        GuiPipeline.TEXTURED,
                        LOGO,
                        -dw / 2 + 2,
                        -dh / 2,
                        0.0F,
                        0.0F,
                        dw,
                        dh,
                        dw,
                        dh,
                        OnboardingEase.tint(1.3F, 0.62F, 0.35F, a * 0.06F));
            }

            long scan = now % 2800L;
            if (scan < 900L && a > 0.5F) {
                float p = (float) scan / 900.0F;
                int ly = (int) (-dh / 2.0F + p * dh);
                g.fill(
                        -dw / 2,
                        ly,
                        dw / 2,
                        ly + 2,
                        OnboardingEase.tint(0.6F, 0.9F, 1.2F, a * 0.3F * (float) Math.sin(3.141592653589793 * p)));
            }

            long glitch = now % 5500L;
            if (glitch < 110L && a > 0.4F) {
                int jitter = glitch < 55L ? 3 : -2;
                g.blit(
                        GuiPipeline.TEXTURED,
                        LOGO,
                        -dw / 2 + jitter,
                        -dh / 2,
                        0.0F,
                        0.0F,
                        dw,
                        dh,
                        dw,
                        dh,
                        OnboardingEase.tint(0.45F, 0.85F, 1.35F, a * 0.35F));
            }

            pose.popMatrix();

            for (int i = 0; i < 10; i++) {
                double ang = now / (2400.0 + i * 310.0) + i * 2.399;
                double rad = 0.62 + 0.16 * Math.sin(now / (1700.0 + i * 220.0) + i);
                int sx = cx + (int) (Math.cos(ang) * dw * rad);
                int sy = cy + (int) (Math.sin(ang) * dh * rad * 0.9);
                float tw = 0.4F + 0.6F * (float) Math.abs(Math.sin(now / 700.0 + i * 1.3));
                g.fill(
                        sx,
                        sy,
                        sx + 2,
                        sy + 2,
                        OnboardingEase.withAlpha(i % 3 == 0 ? 10217471 : 16777215, a * tw * 0.55F));
            }
        }
    }

    private static void drawLogoReticle(GuiGraphicsExtractor g, int cx, int cy, int rx, int ry, long now, float alpha) {
        int color = OnboardingEase.withAlpha(-13058568, alpha);
        int segments = 64;
        double rot = now / 11000.0 * 3.141592653589793 * 2.0;

        for (int i = 0; i < segments; i++) {
            if ((i / 4 & 1) != 0) {
                double ang = rot + i * (6.283185307179586 / segments);
                int x = (int) (cx + Math.cos(ang) * rx);
                int y = (int) (cy + Math.sin(ang) * ry);
                g.fill(x, y, x + 2, y + 2, color);
            }
        }

        int bracket = 12;
        int[] xs = new int[] {cx - rx, cx + rx};
        int[] ys = new int[] {cy - ry, cy + ry};

        for (int bx : xs) {
            for (int by : ys) {
                int dx = bx < cx ? 1 : -1;
                int dy = by < cy ? 1 : -1;
                g.fill(Math.min(bx, bx + dx * bracket), by, Math.max(bx, bx + dx * bracket), by + 1, color);
                g.fill(bx, Math.min(by, by + dy * bracket), bx + 1, Math.max(by, by + dy * bracket), color);
            }
        }
    }

    static void drawRing(GuiGraphicsExtractor g, int cx, int cy, double rx, double ry, int alpha, int rgb) {
        if (alpha > 3) {
            int steps = 150;
            int color = alpha << 24 | rgb & 16777215;

            for (int i = 0; i < steps; i++) {
                double ang = 6.283185307179586 * i / steps;
                int x = (int) (cx + Math.cos(ang) * rx);
                int y = (int) (cy + Math.sin(ang) * ry);
                g.fill(x, y, x + 2, y + 2, color);
            }
        }
    }
}
