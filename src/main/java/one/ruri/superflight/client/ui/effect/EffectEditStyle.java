package one.ruri.superflight.client.ui.effect;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.UiSkin;

/** Style colors and vanilla box drawing helpers for the effect editor. */
final class EffectEditStyle {
    private EffectEditStyle() {}

    static boolean vanilla() {
        return UiSkin.vanilla();
    }

    static void outline(GuiGraphicsExtractor graphics, float x, float y, float w, float h, int color) {
        graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, color);
        graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), color);
        graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), color);
        graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), color);
    }

    static int titleColor() {
        return vanilla() ? -1513240 : -1379073;
    }

    static int subColor() {
        return vanilla() ? -5197648 : -7358768;
    }

    static int accentColor() {
        return vanilla() ? 0xFF000000 | UiSkin.mainRgb() & 16777215 : -13058568;
    }

    static int buttonTextColor() {
        return vanilla() ? -1 : -8530948;
    }

    static void vanillaButton(
            GuiGraphicsExtractor graphics, float x, float y, float w, float h, boolean hover, boolean active) {
        int fill = active ? -7631989 : (hover ? -6250336 : -9539986);
        graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), fill);
        int light = !hover && !active ? -4144960 : -1;
        graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, light);
        graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), light);
        graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), -11908534);
        graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), -11908534);
        outline(graphics, x, y, w, h, -16777216);
        if (active) {
            outline(graphics, x, y, w, h, -1);
        }
    }
}
