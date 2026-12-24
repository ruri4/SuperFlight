package one.ruri.superflight.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/** Measures and draws scaled HUD text using font size buckets and MSDF text. */
public final class HudText {
    private static final int[] FONT_SIZES = new int[] {12, 20, 30, 40, 60};
    private static final Identifier[] FONTS = new Identifier[FONT_SIZES.length];
    private static final int[] SPEC_SIZES;
    private static final Identifier[][] SPEC_FONTS;

    private HudText() {}

    private static int fontIndexFor(float targetScreenPx) {
        int best = 0;
        float bestDiff = 3.4028235E38F;

        for (int i = 0; i < FONT_SIZES.length; i++) {
            float diff = Math.abs(FONT_SIZES[i] - targetScreenPx);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = i;
            }
        }

        return best;
    }

    public static int drawScaled(
            GuiGraphicsExtractor graphics, Font font, String text, int x, int y, float scale, int color) {
        int guiScale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        int index = fontIndexFor(Math.max(4.0F, 8.0F * scale * guiScale));
        float runScale = 8.0F * scale / FONT_SIZES[index];
        Component component =
                Component.literal(text).withStyle(style -> style.withFont(new FontDescription.Resource(FONTS[index])));
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) (x), (float) (y));
        graphics.pose().pushMatrix();
        graphics.pose().scale(runScale, runScale);
        graphics.text(font, component, 0, 0, HudFx.fade(color), false);
        graphics.pose().popMatrix();
        graphics.pose().popMatrix();
        return Math.round(font.width(component) * runScale);
    }

    public static int measure(Font font, String text, float scale) {
        int guiScale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        int index = fontIndexFor(Math.max(4.0F, 8.0F * scale * guiScale));
        float runScale = 8.0F * scale / FONT_SIZES[index];
        Component component =
                Component.literal(text).withStyle(style -> style.withFont(new FontDescription.Resource(FONTS[index])));
        return Math.round(font.width(component) * runScale);
    }

    private static int familyIndex(String family) {
        if ("rajdhani".equalsIgnoreCase(family)) {
            return 1;
        } else {
            return "ibmplexmono".equalsIgnoreCase(family) ? 2 : 0;
        }
    }

    private static int specFontIndexFor(float target) {
        int best = 0;
        float diff = 3.4028235E38F;

        for (int i = 0; i < SPEC_SIZES.length; i++) {
            float d = Math.abs(SPEC_SIZES[i] - target);
            if (d < diff) {
                diff = d;
                best = i;
            }
        }

        return best;
    }

    public static int drawScaledFont(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int x,
            int y,
            float scale,
            int color,
            String family) {
        float size = 8.0F * scale;
        MsdfFont.draw(graphics, text, x, y + size * 0.84F, size, color);
        return Math.round(MsdfFont.width(text, size));
    }

    public static void drawHudString(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        float size = 8.0F;
        MsdfFont.draw(graphics, text, x, y + size * 0.84F, size, color);
    }

    public static int measureFont(Font font, String text, float scale, String family) {
        return Math.round(MsdfFont.width(text, 8.0F * scale));
    }

    static {
        for (int i = 0; i < FONT_SIZES.length; i++) {
            FONTS[i] = Identifier.fromNamespaceAndPath("superflight", "hud_michroma_" + FONT_SIZES[i]);
        }

        SPEC_SIZES = new int[] {12, 20, 30, 40, 60};
        SPEC_FONTS = new Identifier[3][5];

        for (int i = 0; i < SPEC_SIZES.length; i++) {
            SPEC_FONTS[0][i] = Identifier.fromNamespaceAndPath("superflight", "hud_michroma_" + SPEC_SIZES[i]);
            SPEC_FONTS[1][i] = Identifier.fromNamespaceAndPath("superflight", "f_rajdhani_" + SPEC_SIZES[i]);
            SPEC_FONTS[2][i] = Identifier.fromNamespaceAndPath("superflight", "f_ibmplexmono_" + SPEC_SIZES[i]);
        }
    }
}
