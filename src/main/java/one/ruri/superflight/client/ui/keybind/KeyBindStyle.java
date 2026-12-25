package one.ruri.superflight.client.ui.keybind;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.hud.text.MsdfFont;

final class KeyBindStyle {
    private KeyBindStyle() {}

    static boolean inside(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    static boolean vanilla() {
        return UiSkin.vanilla();
    }

    static int pick(int mach, int dark, int vanilla) {
        return switch (UiSkin.style()) {
            case MACH -> mach;
            case MACH_DARK -> dark;
            case VANILLA -> vanilla;
        };
    }

    static float textWidth(Font font, String text, float size) {
        return vanilla() ? font.width(text) * size / 8.0F : MsdfFont.width(text, size);
    }

    static void drawText(
            GuiGraphicsExtractor graphics, Font font, String text, float x, float baseline, float size, int color) {
        if (text != null && !text.isEmpty()) {
            if (vanilla()) {
                float glyphScale = size / 8.0F;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x, baseline - size * 0.82F);
                graphics.pose().scale(glyphScale, glyphScale);
                graphics.text(font, text, 0, 0, color, true);
                graphics.pose().popMatrix();
            } else {
                MsdfFont.draw(graphics, text, x, baseline, size, color);
            }
        }
    }

    static void drawButton(
            GuiGraphicsExtractor graphics,
            Font font,
            float x,
            float y,
            float w,
            float h,
            String label,
            boolean primary,
            int mouseX,
            int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        if (vanilla()) {
            int fill = primary ? (hover ? -10575030 : -11630020) : (hover ? -6250336 : -7631989);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), fill);
            int light = !primary && !hover ? -4144960 : -1;
            int dark = -11908534;
            graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, light);
            graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), light);
            graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), dark);
            graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), dark);
            outline(graphics, x, y, w, h, -16777216);
            if (hover && !primary) {
                outline(graphics, x, y, w, h, -1);
            }

            float textWidth = textWidth(font, label, 6.0F);
            drawText(graphics, font, label, x + w / 2.0F - textWidth / 2.0F, y + h / 2.0F + 5.0F, 6.0F, -1);
        } else {
            boolean lit = primary || hover;
            int fill = UiSkin.dark() ? (lit ? 0xFF1B3044 : 0xFF172636) : (lit ? -1379329 : -1);
            int border = UiSkin.dark() ? 0xFF35587A : -6307616;
            int labelColor = lit ? accentColor() : (UiSkin.dark() ? 0xFFC3D3E0 : -14732473);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), fill);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, border);
            graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), border);
            graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), border);
            graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), border);
            drawText(
                    graphics,
                    font,
                    label,
                    x + w / 2.0F - textWidth(font, label, 6.0F) / 2.0F,
                    y + h / 2.0F + 5.0F,
                    6.0F,
                    labelColor);
        }
    }

    static void outline(GuiGraphicsExtractor graphics, float x, float y, float w, float h, int color) {
        graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, color);
        graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), color);
        graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), color);
        graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), color);
    }

    static void drawCard(GuiGraphicsExtractor graphics, float cx, float cy) {
        graphics.fill((int) cx, (int) cy, (int) cx + 380, (int) cy + 192, cardBackground());
        if (vanilla()) {
            graphics.fill((int) cx, (int) cy, (int) cx + 380, (int) cy + 1, -6645094);
            graphics.fill((int) cx, (int) cy, (int) cx + 1, (int) cy + 192, -6645094);
            graphics.fill((int) cx, (int) cy + 191, (int) cx + 380, (int) cy + 192, -12961222);
            graphics.fill((int) cx + 379, (int) cy, (int) cx + 380, (int) cy + 192, -12961222);
            outline(graphics, cx, cy, 380.0F, 192.0F, -16777216);
        } else {
            graphics.fill((int) cx, (int) cy, (int) cx + 380, (int) cy + 1, cardBorder());
            graphics.fill((int) cx, (int) cy + 191, (int) cx + 380, (int) cy + 192, cardBorder());
            graphics.fill((int) cx, (int) cy, (int) cx + 1, (int) cy + 192, cardBorder());
            graphics.fill((int) cx + 379, (int) cy, (int) cx + 380, (int) cy + 192, cardBorder());
        }
    }

    static int cardBackground() {
        return pick(-525314, 0xFF111C28, -535818224);
    }

    static int cardBorder() {
        return pick(-8476984, 0xFF35587A, -16777216);
    }

    static int titleColor() {
        return pick(-15322550, 0xFFEAF2F9, -1513240);
    }

    static int subColor() {
        return pick(-10848880, 0xFF8CA3B7, -5197648);
    }

    static int accentColor() {
        return pick(-14395720, 0xFF5BA8E5, 0xFF000000 | UiSkin.mainRgb() & 16777215);
    }

    static int hintColor() {
        return pick(-8744022, 0xFF6F879D, -7434610);
    }

    static int scrimColor() {
        return pick(1711276032, 0x8C000000, -1341124592);
    }
}
