package one.ruri.superflight.client.ui.onboarding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.text.MsdfFont;
import org.joml.Matrix3x2fStack;

/** Renders MSDF and fallback vanilla text for the onboarding screen. */
final class OnboardingText {
    private final Font font;

    OnboardingText(Font font) {
        this.font = font;
    }

    void text(GuiGraphicsExtractor g, String value, float x, float baselineY, float size, int color) {
        if (!MsdfFont.available()
                || !MsdfFont.supports(value, size)
                || !MsdfFont.draw(g, value, x, baselineY, size, color)) {
            this.drawVanilla(g, value, x, baselineY - size * 0.82F, size, color, false);
        }
    }

    void textCentered(GuiGraphicsExtractor g, String value, float centerX, float baselineY, float size, int color) {
        float width = msdfWidth(value, size, 0.0F);
        this.text(g, value, centerX - width * 0.5F, baselineY, size, color);
    }

    void textCenteredTracked(
            GuiGraphicsExtractor g,
            String value,
            float centerX,
            float baselineY,
            float size,
            int color,
            float trackingEm) {
        float width = msdfWidth(value, size, trackingEm);
        float x = centerX - width * 0.5F;
        if (!MsdfFont.available()
                || !MsdfFont.supports(value, size)
                || !MsdfFont.drawTracked(g, value, x, baselineY, size, color, trackingEm)) {
            this.text(g, value, x, baselineY, size, color);
        }
    }

    static float msdfWidth(String value, float size, float trackingEm) {
        if (MsdfFont.available()) {
            float width = MsdfFont.width(value, size);
            if (trackingEm != 0.0F && value.length() > 1) {
                width += trackingEm * size * (value.length() - 1);
            }

            return width;
        } else {
            Minecraft mc = Minecraft.getInstance();
            return mc.font.width(value) * size / 9.0F;
        }
    }

    private void drawVanilla(
            GuiGraphicsExtractor g, String value, float x, float y, float size, int color, boolean centered) {
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        float scale = size / 9.0F;
        pose.scale(scale, scale);
        int width = this.font.width(value);
        g.text(this.font, value, centered ? -width / 2 : 0, 0, color, false);
        pose.popMatrix();
    }
}
