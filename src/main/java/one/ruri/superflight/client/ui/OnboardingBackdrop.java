package one.ruri.superflight.client.ui;

import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Renders the animated starfield, nebula, and horizon grid backdrop. */
final class OnboardingBackdrop {
    private static final Identifier NEBULA =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/onboarding/nebula.png");
    private final double[] starAngle = new double[190];
    private final double[] starRadius = new double[190];
    private final double[] starSpeed = new double[190];
    private long lastStarUpdate;
    private double starTravel;

    OnboardingBackdrop() {
        Random random = new Random(1296122696L);

        for (int i = 0; i < 190; i++) {
            this.starAngle[i] = random.nextDouble() * 3.141592653589793 * 2.0;
            this.starRadius[i] = random.nextDouble();
            this.starSpeed[i] = 0.35 + random.nextDouble() * 0.9;
        }
    }

    void renderBackdrop(GuiGraphicsExtractor g, float warp, float darkness) {
        g.fill(0, 0, 960, 540, -16579061);
        this.drawNebula(g, darkness);
        long now = Util.getMillis();
        if (this.lastStarUpdate <= 0L) {
            this.lastStarUpdate = now;
        }

        double dt = Math.min(0.1, (now - this.lastStarUpdate) / 1000.0);
        this.lastStarUpdate = now;
        this.starTravel += dt * (0.05 + 0.22 * warp);
        int cx = 480;
        int cy = 270;
        double maxR = Math.sqrt(cx * cx + cy * cy);
        double warpAbs = Math.min(2.0, Math.abs(warp));
        double time = now / 1000.0;

        for (int i = 0; i < 190; i++) {
            double rNorm = (this.starRadius[i] + this.starTravel * this.starSpeed[i]) % 1.0;
            if (rNorm < 0.0) {
                rNorm++;
            }

            double r = rNorm * maxR;
            double trail = (5.0 + 40.0 * warpAbs) * this.starSpeed[i];
            double prev = warp >= 0.0F ? Math.max(0.0, r - trail) : Math.min(maxR, r + trail);
            double x1 = cx + Math.cos(this.starAngle[i]) * prev;
            double y1 = cy + Math.sin(this.starAngle[i]) * prev * 0.62;
            double x2 = cx + Math.cos(this.starAngle[i]) * r;
            double y2 = cy + Math.sin(this.starAngle[i]) * r * 0.62;
            double twinkle = 0.65 + 0.35 * Math.sin(time * 2.1 + i * 1.7);
            double brightness = 0.35 + 0.65 * Math.min(1.0, warpAbs);
            int alpha = (int) (235.0 * Math.pow(1.0 - rNorm, 1.35) * twinkle * brightness * darkness);
            if (alpha >= 4) {
                int color = alpha << 24 | (i % 7 == 0 ? 8898815 : 16777215);
                int dot = rNorm < 0.3 ? 2 : 1;

                for (int s = 0; s < 3; s++) {
                    float k = s / 3.0F;
                    int px = (int) (x1 + (x2 - x1) * k);
                    int py = (int) (y1 + (y2 - y1) * k);
                    int sa = s == 2 ? alpha : Math.max(0, alpha - 100 * (2 - s));
                    if (sa >= 4) {
                        int c = sa << 24 | color & 16777215;
                        int size = s == 2 ? dot : 1;
                        g.fill(px, py, px + size, py + size, c);
                    }
                }
            }
        }

        this.renderGrid(g, warp, (float) warpAbs * darkness * 0.55F + darkness * 0.18F);
        g.fillGradient(0, 0, 960, Math.max(60, 135), -1275068416, 0);
        g.fillGradient(0, 540 - Math.max(80, 135), 960, 540, 0, -1073741824);
    }

    private void renderGrid(GuiGraphicsExtractor g, float warp, float alpha) {
        if (!(alpha <= 0.01F)) {
            int cx = 480;
            int horizon = 334;
            int bottom = 580;
            int color = (int) (alpha * 255.0F) << 24 | 1192526;

            for (int i = -9; i <= 9; i++) {
                if (i != 0) {
                    int xTop = cx + i * 14;
                    int xBottom = cx + i * 150;
                    int steps = 26;

                    for (int s = 0; s < steps; s++) {
                        float t0 = (float) s / steps;
                        float t1 = (float) (s + 1) / steps;
                        int xa = (int) (xTop + (xBottom - xTop) * t0);
                        int xb = (int) (xTop + (xBottom - xTop) * t1);
                        int ya = (int) (horizon + (bottom - horizon) * t0 * t0);
                        int yb = (int) (horizon + (bottom - horizon) * t1 * t1);
                        if (Math.abs(xb - xa) <= 1) {
                            g.fill(xb, ya, xb + 1, yb + 1, color);
                        }
                    }
                }
            }

            double phase = (Util.getMillis() / 2600.0 + this.starTravel * 0.35) % 1.0;
            int rows = 16;

            for (int row = 0; row < rows; row++) {
                double t = (row + phase) / rows;
                double depth = t * t;
                int y = (int) (horizon + (bottom - horizon) * depth);
                int a = (int) (alpha * 255.0 * (0.2 + 0.8 * t));
                if (a >= 3) {
                    g.fill(0, y, 960, y + 1, a << 24 | 1788786);
                }
            }

            g.fill(0, horizon, 960, horizon + 1, (int) (alpha * 200.0F) << 24 | 2849973);
        }
    }

    private void drawNebula(GuiGraphicsExtractor g, float darkness) {
        long now = Util.getMillis();
        float drift = (float) Math.sin(now / 9000.0);
        float breathe = 1.03F + 0.02F * (float) Math.sin(now / 5200.0);
        float fit = Math.max(0.75F, 0.75F) * breathe;
        int dw = Math.max(1, (int) (1280.0F * fit));
        int dh = Math.max(1, (int) (720.0F * fit));
        int x = (960 - dw) / 2 + (int) (drift * 9.0F);
        int y = (540 - dh) / 2 + (int) (drift * 4.0F);
        g.blit(
                GuiPipeline.TEXTURED,
                NEBULA,
                x,
                y,
                0.0F,
                0.0F,
                dw,
                dh,
                dw,
                dh,
                OnboardingEase.tint(1.0F, 1.0F, 1.0F, 0.88F * darkness));
    }
}
