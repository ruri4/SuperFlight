package one.ruri.superflight.client.ui;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.HudFx;
import one.ruri.superflight.client.hud.MsdfEffects;
import one.ruri.superflight.client.hud.MsdfFont;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.hud.UiSkin;

public final class PanelDraw {
    public static final float PANEL_W = 720.0F;
    public static final float PANEL_H = 393.0F;
    public static final float STAGE_W = 960.0F;
    public static final float STAGE_H = 540.0F;
    static GuiGraphicsExtractor graphics;
    private static Font font;
    static float scale = 1.0F;
    private static float originX;
    private static float originY;
    private static float mouseX;
    private static float mouseY;
    private static long timeMillis;
    private static long openedAtMillis;
    static float alphaMul = 1.0F;
    private static final ArrayDeque<Float> ALPHA_STACK = new ArrayDeque<>();
    private static long pageBaseMillis;

    private PanelDraw() {}

    public static void begin(
            GuiGraphicsExtractor guiGraphics,
            int screenWidth,
            int screenHeight,
            double mouseScreenX,
            double mouseScreenY,
            long openedAt) {
        graphics = guiGraphics;
        openedAtMillis = openedAt;
        pageBaseMillis = openedAt;
        alphaMul = 1.0F;
        font = Minecraft.getInstance().font;
        PanelPalette.applyStyle(UiSkin.style());
        scale = UiScale.panel(screenWidth, screenHeight);
        originX = (screenWidth - 720.0F * scale) * 0.5F;
        originY = (screenHeight - 393.0F * scale) * 0.5F;
        mouseX = (float) ((mouseScreenX - originX) / scale);
        mouseY = (float) ((mouseScreenY - originY) / scale);
        timeMillis = System.currentTimeMillis();
        MsdfEffects.setFrameFx(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, (float) (timeMillis % 1000000L) / 1000.0F);
        MsdfEffects.setHeat(0.0F, 1.0F);
        MsdfEffects.setOffline(0.0F);
        HudFx.setOffline(0.0F);
        MsdfEffects.setWarp(0.0F);
        MsdfEffects.resetWipe();
    }

    public static void end() {
        graphics = null;
        font = null;
    }

    public static float scale() {
        return scale;
    }

    public static float animSeconds() {
        return (float) (System.currentTimeMillis() - openedAtMillis) / 1000.0F;
    }

    public static float block(float delay, float duration) {
        return PanelPalette.vanilla
                ? progressSince(openedAtMillis, delay * 0.25F, duration * 0.4F)
                : progressSince(openedAtMillis, delay, duration);
    }

    public static void resetPageAnim() {
        pageBaseMillis = System.currentTimeMillis();
    }

    public static float pageBlock(float delay, float duration) {
        long base = pageBaseMillis == 0L ? openedAtMillis : pageBaseMillis;
        return PanelPalette.vanilla
                ? progressSince(base, delay * 0.25F, duration * 0.4F)
                : progressSince(base, delay, duration);
    }

    private static float progressSince(long baseMillis, float delay, float duration) {
        float seconds = (float) (System.currentTimeMillis() - baseMillis) / 1000.0F;
        float raw = (seconds - delay) / Math.max(0.001F, duration);
        return easeOut(Math.max(0.0F, Math.min(1.0F, raw)));
    }

    private static float easeOut(float value) {
        float inverse = 1.0F - value;
        return 1.0F - inverse * inverse * inverse;
    }

    public static void pushPanel(float progress) {
        graphics.pose().pushMatrix();
        if (!PanelPalette.vanilla) {
            graphics.pose().translate(0.0F, sl((1.0F - progress) * 12.0F));
        }
    }

    public static void popPanel() {
        graphics.pose().popMatrix();
    }

    public static boolean pushBlock(float progress, float slidePx) {
        if (progress <= 0.001F) {
            return false;
        }

        ALPHA_STACK.push(alphaMul);
        alphaMul *= progress;
        graphics.pose().pushMatrix();
        if (!PanelPalette.vanilla) {
            graphics.pose().translate(0.0F, sl((1.0F - progress) * slidePx));
        }

        return true;
    }

    public static void popBlock() {
        alphaMul = ALPHA_STACK.isEmpty() ? 1.0F : ALPHA_STACK.pop();
        graphics.pose().popMatrix();
    }

    public static int tint(int color) {
        if (alphaMul >= 0.999F) {
            return color;
        }

        int alpha = Math.round((color >>> 24 & 0xFF) * alphaMul);
        return alpha << 24 | color & 16777215;
    }

    public static int withAlpha(int color, float multiplier) {
        int alpha = Math.round((color >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, multiplier)));
        return alpha << 24 | color & 16777215;
    }

    public static float mouseX() {
        return mouseX;
    }

    public static float mouseY() {
        return mouseY;
    }

    public static long time() {
        return timeMillis;
    }

    public static float sx(float logicalX) {
        return originX + logicalX * scale;
    }

    public static float sy(float logicalY) {
        return originY + logicalY * scale;
    }

    public static float sl(float length) {
        return length * scale;
    }

    public static boolean inside(float logicalX, float logicalY, float width, float height) {
        return mouseX >= logicalX && mouseX < logicalX + width && mouseY >= logicalY && mouseY < logicalY + height;
    }

    public static float logicalX(double screenX) {
        return (float) ((screenX - originX) / scale);
    }

    public static float logicalY(double screenY) {
        return (float) ((screenY - originY) / scale);
    }

    public static void fill(float x, float y, float width, float height, int color) {
        int x0 = Math.round(sx(x));
        int y0 = Math.round(sy(y));
        int x1 = Math.round(sx(x + width));
        int y1 = Math.round(sy(y + height));
        if (x1 > x0 && y1 > y0) {
            graphics.fill(x0, y0, x1, y1, tint(color));
        }
    }

    private static boolean bitmapText(String text, float size) {
        return PanelPalette.vanilla || !MsdfFont.available() || !MsdfFont.supports(text, size);
    }

    public static float textWidth(String text, float pixelSize, float trackingEm) {
        if (text != null && !text.isEmpty()) {
            float size = pixelSize * scale;
            return bitmapText(text, size)
                    ? font.width(text) * pixelSize / 8.0F
                    : (MsdfFont.width(text, size) + trackingEm * size * text.length()) / scale;
        } else {
            return 0.0F;
        }
    }

    public static void text(String text, float x, float baselineY, float pixelSize, int color, float trackingEm) {
        if (text != null && !text.isEmpty()) {
            float size = pixelSize * scale;
            int tinted = tint(color);
            if (bitmapText(text, size)) {
                float glyphScale = pixelSize / 8.0F;
                float top = baselineY - pixelSize * 0.82F;
                graphics.pose().pushMatrix();
                graphics.pose().translate(sx(x), sy(top));
                graphics.pose().scale(glyphScale * scale, glyphScale * scale);
                graphics.text(font, text, 0, 0, tinted, PanelPalette.vanilla);
                graphics.pose().popMatrix();
            } else {
                MsdfFont.drawTracked(graphics, text, sx(x), sy(baselineY), size, tinted, trackingEm);
            }
        }
    }

    public static void textRight(
            String text, float rightX, float baselineY, float pixelSize, int color, float trackingEm) {
        text(text, rightX - textWidth(text, pixelSize, trackingEm), baselineY, pixelSize, color, trackingEm);
    }

    public static void textCenter(
            String text, float centerX, float baselineY, float pixelSize, int color, float trackingEm) {
        text(text, centerX - textWidth(text, pixelSize, trackingEm) * 0.5F, baselineY, pixelSize, color, trackingEm);
    }

    public static float centeredBaseline(float top, float height, float pixelSize) {
        return top + height * 0.5F + pixelSize * 0.35F;
    }
}
