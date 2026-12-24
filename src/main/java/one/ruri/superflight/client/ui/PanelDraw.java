package one.ruri.superflight.client.ui;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.hud.HudFx;
import one.ruri.superflight.client.hud.HudShape;
import one.ruri.superflight.client.hud.MsdfFont;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.hud.UiSkin;

public final class PanelDraw {
    public static int INK = -16049623;
    public static int INK2 = -12822933;
    public static int MUTED = -9336934;
    public static int FAINT = -6311231;
    public static int BLUE = -13996120;
    public static int BLUE_STRONG = -14721904;
    public static int BLUE_BRIGHT = -11625512;
    public static int PALE = -1182213;
    public static int PALE2 = -656642;
    public static int LINE = 520821289;
    public static int LINE_BLUE = 1110077352;
    public static int PAPER = -1;
    public static int PAPER_BOTTOM = -525314;
    public static int CARD = -525314;
    public static int BAR_TRACK = -1839627;
    public static int HEAT = -2531536;
    public static int HEAT_SOFT = -1002646;
    public static int HEAT_TRACK = -924198;
    public static int OK = -13730462;
    public static int WARN = -4954069;
    public static int BAD = -4950161;
    public static int RED = -6079942;
    public static int SURFACE = -1;
    public static int TRACK_SOFT = -2234127;
    private static final int V_INK = -1513240;
    private static final int V_INK2 = -657931;
    private static final int V_MUTED = -5197648;
    private static final int V_FAINT = -7434610;
    private static final int V_BLUE = -9454006;
    private static final int V_BLUE_STRONG = -11757004;
    private static final int V_BLUE_BRIGHT = -7348118;
    private static final int V_PALE = -12698050;
    private static final int V_PALE2 = -14013910;
    private static final int V_LINE = 1090519039;
    private static final int V_LINE_BLUE = -2130706433;
    private static final int V_PAPER = -535818224;
    private static final int V_PAPER_BOTTOM = -535818224;
    private static final int V_CARD = -2147483648;
    private static final int V_BAR_TRACK = -12961222;
    private static final int V_HEAT = -34235;
    private static final int V_HEAT_SOFT = -19846;
    private static final int V_HEAT_TRACK = -11908534;
    private static final int V_OK = -9449617;
    private static final int V_WARN = -16310;
    private static final int V_BAD = -38037;
    private static final int V_RED = -43691;
    private static final int V_SURFACE = -7631989;
    private static final int V_TRACK_SOFT = -11908534;
    private static boolean vanilla;
    private static boolean dark;
    private static PanelTone tone = PanelTone.MACH;
    public static final float PANEL_W = 720.0F;
    public static final float PANEL_H = 393.0F;
    public static final float STAGE_W = 960.0F;
    public static final float STAGE_H = 540.0F;
    private static GuiGraphicsExtractor graphics;
    private static Font font;
    private static float scale = 1.0F;
    private static float originX;
    private static float originY;
    private static float mouseX;
    private static float mouseY;
    private static long timeMillis;
    private static long openedAtMillis;
    private static float alphaMul = 1.0F;
    private static final ArrayDeque<Float> ALPHA_STACK = new ArrayDeque<>();
    private static long pageBaseMillis;
    public static final Identifier LOGO = Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_logo.png");
    private static final Identifier LOGO_DARK =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_logo_dark.png");
    public static final Identifier WATERMARK =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_watermark.png");
    public static final Identifier SHADOW =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_shadow.png");
    public static final int LOGO_TEX_W = 512;
    public static final int LOGO_TEX_H = 256;
    public static final float LOGO_W = 69.3F;
    public static final float LOGO_H = 40.0F;
    public static final int LOGO_PX_W = 277;
    public static final int LOGO_PX_H = 160;
    public static final int WATERMARK_TEX_W = 2048;
    public static final int WATERMARK_TEX_H = 1024;
    public static final int WATERMARK_PX_W = 1440;
    public static final int WATERMARK_PX_H = 786;
    public static final int SHADOW_TEX_W = 1024;
    public static final int SHADOW_TEX_H = 1024;
    public static final int SHADOW_PX_W = 800;
    public static final int SHADOW_PX_H = 473;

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
        applyStyle(UiSkin.style());
        scale = UiScale.panel(screenWidth, screenHeight);
        originX = (screenWidth - 720.0F * scale) * 0.5F;
        originY = (screenHeight - 393.0F * scale) * 0.5F;
        mouseX = (float) ((mouseScreenX - originX) / scale);
        mouseY = (float) ((mouseScreenY - originY) / scale);
        timeMillis = System.currentTimeMillis();
        MsdfFont.setFrameFx(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, (float) (timeMillis % 1000000L) / 1000.0F);
        MsdfFont.setHeat(0.0F, 1.0F);
        MsdfFont.setOffline(0.0F);
        HudFx.setOffline(0.0F);
        MsdfFont.setWarp(0.0F);
        MsdfFont.resetWipe();
    }

    public static void end() {
        graphics = null;
        font = null;
    }

    public static boolean vanilla() {
        return vanilla;
    }

    static PanelTone tone() {
        return tone;
    }

    private static void applyStyle(FxConfig.UiStyle style) {
        vanilla = style == FxConfig.UiStyle.VANILLA;
        dark = style == FxConfig.UiStyle.MACH_DARK;
        tone = PanelTone.of(style);
        switch (style) {
            case MACH -> machPalette();
            case MACH_DARK -> darkPalette();
            case VANILLA -> vanillaPalette();
        }
    }

    private static void vanillaPalette() {
        int text = UiSkin.textRgb() & 16777215;
        int accent = UiSkin.mainRgb() & 16777215;
        INK = 0xFF000000 | text;
        INK2 = 0xFF000000 | liftRgb(text, 0.1F);
        MUTED = 0xFF000000 | scaleRgb(text, 0.62F);
        FAINT = 0xFF000000 | scaleRgb(text, 0.45F);
        BLUE = 0xFF000000 | accent;
        BLUE_STRONG = 0xFF000000 | scaleRgb(accent, 0.78F);
        BLUE_BRIGHT = 0xFF000000 | liftRgb(accent, 0.22F);
        PALE = -12698050;
        PALE2 = -14013910;
        LINE = 1090519039;
        LINE_BLUE = -2130706433;
        PAPER = -535818224;
        PAPER_BOTTOM = -535818224;
        CARD = -2147483648;
        BAR_TRACK = -12961222;
        HEAT = -34235;
        HEAT_SOFT = -19846;
        HEAT_TRACK = -11908534;
        OK = -9449617;
        WARN = -16310;
        BAD = -38037;
        RED = -43691;
        SURFACE = -7631989;
        TRACK_SOFT = -11908534;
    }

    private static void machPalette() {
        INK = -16049623;
        INK2 = -12822933;
        MUTED = -9336934;
        FAINT = -6311231;
        BLUE = -13996120;
        BLUE_STRONG = -14721904;
        BLUE_BRIGHT = -11625512;
        PALE = -1182213;
        PALE2 = -656642;
        LINE = 520821289;
        LINE_BLUE = 1110077352;
        PAPER = -1;
        PAPER_BOTTOM = -525314;
        CARD = -525314;
        BAR_TRACK = -1839627;
        HEAT = -2531536;
        HEAT_SOFT = -1002646;
        HEAT_TRACK = -924198;
        OK = -13730462;
        WARN = -4954069;
        BAD = -4950161;
        RED = -6079942;
        SURFACE = -1;
        TRACK_SOFT = -2234127;
    }

    private static void darkPalette() {
        INK = 0xFFEAF2F9;
        INK2 = 0xFFC3D3E0;
        MUTED = 0xFF8CA3B7;
        FAINT = 0xFF6F879D;
        BLUE = 0xFF5BA8E5;
        BLUE_STRONG = 0xFF3F8CCB;
        BLUE_BRIGHT = 0xFF8CCBFA;
        PALE = 0xFF1B3044;
        PALE2 = 0xFF111C27;
        LINE = 0x24A9CBE8;
        LINE_BLUE = 0x595BA8E5;
        PAPER = 0xFF0F1924;
        PAPER_BOTTOM = 0xFF0B131C;
        CARD = 0xFF13202D;
        BAR_TRACK = 0xFF22364A;
        HEAT = 0xFFF0784A;
        HEAT_SOFT = 0xFFF5BE7C;
        HEAT_TRACK = 0xFF3A2A20;
        OK = 0xFF5CC79C;
        WARN = 0xFFF2A65A;
        BAD = 0xFFEE8F86;
        RED = 0xFFFF7A74;
        SURFACE = 0xFF172636;
        TRACK_SOFT = 0xFF26394C;
    }

    public static float scale() {
        return scale;
    }

    public static float animSeconds() {
        return (float) (System.currentTimeMillis() - openedAtMillis) / 1000.0F;
    }

    public static float block(float delay, float duration) {
        return vanilla
                ? progressSince(openedAtMillis, delay * 0.25F, duration * 0.4F)
                : progressSince(openedAtMillis, delay, duration);
    }

    public static void resetPageAnim() {
        pageBaseMillis = System.currentTimeMillis();
    }

    public static float pageBlock(float delay, float duration) {
        long base = pageBaseMillis == 0L ? openedAtMillis : pageBaseMillis;
        return vanilla ? progressSince(base, delay * 0.25F, duration * 0.4F) : progressSince(base, delay, duration);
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
        if (!vanilla) {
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
        if (!vanilla) {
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

    public static void gradientV(float x, float y, float width, float height, int topColor, int bottomColor) {
        if (vanilla) {
            fill(x, y, width, height, topColor);
        } else {
            int bands = Math.max(6, Math.min(48, Math.round(height)));

            for (int i = 0; i < bands; i++) {
                float t = (float) i / (bands - 1);
                fill(x, y + height * i / bands, width, height / bands + 0.5F, mix(topColor, bottomColor, t));
            }
        }
    }

    public static void hline(float x, float y, float width, int color) {
        float thickness = Math.max(1.0F, scale) / scale;
        fill(x, y, width, thickness, color);
    }

    public static void vline(float x, float y, float height, int color) {
        float thickness = Math.max(1.0F, scale) / scale;
        fill(x, y, thickness, height, color);
    }

    public static void stroke(float x, float y, float width, float height, int color) {
        hline(x, y, width, color);
        float thickness = Math.max(1.0F, scale) / scale;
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
        if (!vanilla) {
            if (HudShape.available()) {
                HudShape.roundedBox(
                        graphics,
                        sx(x),
                        sy(y),
                        sl(width),
                        sl(height),
                        sl(radius),
                        tint(fillColor),
                        tint(strokeColor),
                        sl(strokeWidth),
                        0,
                        0.0F,
                        1.0F,
                        0.0F,
                        0.0F,
                        0.02F,
                        0.0F);
            } else {
                if (fillColor >>> 24 != 0) {
                    fill(x, y, width, height, fillColor);
                }

                if (strokeColor >>> 24 != 0) {
                    stroke(x, y, width, height, strokeColor);
                }
            }
        } else {
            if (fillColor >>> 24 != 0) {
                fill(x, y, width, height, fillColor);
                if (fillColor == CARD) {
                    stroke(x, y, width, height, -11908534);
                } else {
                    bevel(x, y, width, height);
                }

                if (strokeColor == BLUE || strokeColor == BLUE_BRIGHT) {
                    stroke(x, y, width, height, -1);
                }
            }

            if (strokeColor >>> 24 != 0 && fillColor >>> 24 == 0) {
                stroke(x, y, width, height, strokeColor);
            }
        }
    }

    public static void bevel(float x, float y, float width, float height) {
        float t = Math.max(1.0F, scale) / scale;
        stroke(x, y, width, height, -16777216);
        hline(x + t, y + t, width - 2.0F * t, -4934476);
        vline(x + t, y + t, height - 2.0F * t, -4934476);
        hline(x + t, y + height - 2.0F * t, width - 2.0F * t, -12105913);
        vline(x + width - 2.0F * t, y + t, height - 2.0F * t, -12105913);
    }

    public static void inset(float x, float y, float width, float height) {
        float t = Math.max(1.0F, scale) / scale;
        stroke(x, y, width, height, -16777216);
        hline(x + t, y + t, width - 2.0F * t, -12961222);
        vline(x + t, y + t, height - 2.0F * t, -12961222);
        hline(x + t, y + height - 2.0F * t, width - 2.0F * t, -9539986);
        vline(x + width - 2.0F * t, y + t, height - 2.0F * t, -9539986);
    }

    public static void vanillaButton(float x, float y, float width, float height, boolean hover, boolean enabled) {
        fill(x, y, width, height, enabled ? (hover ? -3158065 : SURFACE) : PALE2);
        bevel(x, y, width, height);
        if (hover && enabled) {
            stroke(x, y, width, height, -1);
        }
    }

    public static void bar(
            float x, float y, float width, float height, float progress, int trackColor, int startColor, int endColor) {
        fill(x, y, width, height, trackColor);
        float clamped = Math.max(0.0F, Math.min(1.0F, progress));
        if (!(clamped <= 0.002F)) {
            if (vanilla) {
                fill(x, y, width * clamped, height, startColor);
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
                    fill(x + width * from, y, width * (to - from) + 0.4F, height, mix(startColor, endColor, t));
                }
            }
        }
    }

    private static boolean bitmapText(String text, float size) {
        return vanilla || !MsdfFont.available() || !MsdfFont.supports(text, size);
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
                graphics.text(font, text, 0, 0, tinted, vanilla);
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

    public static void blit(
            Identifier texture,
            float x,
            float y,
            float width,
            float height,
            int pixelsWide,
            int pixelsHigh,
            int textureWidth,
            int textureHeight) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(sx(x), sy(y));
        graphics.pose().scale(sl(width) / pixelsWide, sl(height) / pixelsHigh);
        int tint = net.minecraft.util.ARGB.colorFromFloat(Math.clamp(alphaMul, 0.0F, 1.0F), 1.0F, 1.0F, 1.0F);
        graphics.blit(
                GuiPipeline.TEXTURED,
                texture,
                0,
                0,
                0.0F,
                0.0F,
                pixelsWide,
                pixelsHigh,
                textureWidth,
                textureHeight,
                tint);
        graphics.pose().popMatrix();
    }

    public static void panelShadow() {
        if (!vanilla) {
            blit(SHADOW, -40.0F, -40.0F, 800.0F, 473.0F, 800, 473, 1024, 1024);
        }
    }

    public static void logo() {
        if (!vanilla) {
            blit(dark ? LOGO_DARK : LOGO, 12.0F, 3.0F, 69.3F, 40.0F, 277, 160, 512, 256);
        }
    }

    public static void watermark() {
        if (!vanilla) {
            blit(WATERMARK, 0.0F, 0.0F, 720.0F, 393.0F, 1440, 786, 2048, 1024);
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

    private static int scaleRgb(int rgb, float k) {
        int r = Math.round((rgb >> 16 & 0xFF) * k);
        int g = Math.round((rgb >> 8 & 0xFF) * k);
        int b = Math.round((rgb & 0xFF) * k);
        return Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    private static int liftRgb(int rgb, float amount) {
        float k = Math.max(0.0F, Math.min(1.0F, amount));
        int r = Math.round((rgb >> 16 & 0xFF) + (255 - (rgb >> 16 & 0xFF)) * k);
        int g = Math.round((rgb >> 8 & 0xFF) + (255 - (rgb >> 8 & 0xFF)) * k);
        int b = Math.round((rgb & 0xFF) + (255 - (rgb & 0xFF)) * k);
        return r << 16 | g << 8 | b;
    }
}
