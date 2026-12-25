package one.ruri.superflight.client.ui.onboarding;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import one.ruri.superflight.config.client.HudSettings;

/** Renders the chunk skip and interface style choice cards for onboarding. */
final class OnboardingCards {
    private static final Identifier ART_SKIP_ON =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/onboarding/art_skip_on.png");
    private static final Identifier ART_SKIP_OFF =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/onboarding/art_skip_off.png");
    private final OnboardingScreen screen;

    OnboardingCards(OnboardingScreen screen) {
        this.screen = screen;
    }

    void drawStyleCard(GuiGraphicsExtractor g, int index, int x, int y, float alpha, float hoverAmount, long now) {
        // Card index matches the UiStyle declaration order.
        @SuppressWarnings("EnumOrdinal")
        HudSettings.UiStyle style = HudSettings.UiStyle.values()[index];
        boolean selected = this.screen.styleChoice == style;
        float lift = hoverAmount * 3.0F;
        y -= (int) lift;
        int panelColor = selected ? -233691873 : -234154976;
        if (hoverAmount > 0.01F) {
            panelColor = OnboardingEase.lerpColor(panelColor, -233166016, hoverAmount * 0.85F);
        }

        int a = (int) (alpha * 255.0F);
        g.fill(x, y, x + this.screen.setup.cardW, y + this.screen.setup.cardH, a << 24 | panelColor & 16777215);
        int bracket = selected ? -11020636 : (hoverAmount > 0.4F ? -13058568 : -13877412);
        int bAlpha = (int) (alpha * (selected ? 240.0F : 150.0F + 105.0F * hoverAmount));
        int bc = bAlpha << 24 | bracket & 16777215;
        int bl = 10;
        g.fill(x, y, x + bl, y + 1, bc);
        g.fill(x, y, x + 1, y + bl, bc);
        g.fill(x + this.screen.setup.cardW - bl, y, x + this.screen.setup.cardW, y + 1, bc);
        g.fill(x + this.screen.setup.cardW - 1, y, x + this.screen.setup.cardW, y + bl, bc);
        g.fill(x, y + this.screen.setup.cardH - 1, x + bl, y + this.screen.setup.cardH, bc);
        g.fill(x, y + this.screen.setup.cardH - bl, x + 1, y + this.screen.setup.cardH, bc);
        g.fill(
                x + this.screen.setup.cardW - bl,
                y + this.screen.setup.cardH - 1,
                x + this.screen.setup.cardW,
                y + this.screen.setup.cardH,
                bc);
        g.fill(
                x + this.screen.setup.cardW - 1,
                y + this.screen.setup.cardH - bl,
                x + this.screen.setup.cardW,
                y + this.screen.setup.cardH,
                bc);
        int previewH = (int) (this.screen.setup.cardH * 0.4F);
        drawStylePreview(g, x + 14, y + 14, this.screen.setup.cardW - 28, previewH, alpha, style);
        int textY = y + 14 + previewH + 16;
        String title = switch (style) {
            case MACH -> "MACH STYLE";
            case MACH_DARK -> "MACH DARK STYLE";
            case VANILLA -> "VANILLA STYLE";
        };
        String subtitle = switch (style) {
            case MACH -> "ORIGINAL UI";
            case MACH_DARK -> "ORIGINAL UI, DARK";
            case VANILLA -> "MINECRAFT UI";
        };
        this.screen.texts.textCenteredTracked(
                g,
                title,
                x + this.screen.setup.cardW / 2,
                textY,
                10.0F,
                OnboardingEase.withAlpha(selected ? -11020636 : -1510657, alpha),
                0.06F);
        this.screen.texts.textCentered(
                g,
                subtitle,
                x + this.screen.setup.cardW / 2,
                textY + 12.0F,
                6.0F,
                OnboardingEase.withAlpha(-7362876, alpha * 0.8F));
        String[] lines = switch (style) {
            case MACH ->
                new String[] {
                    "White panel · Blue accents", "Glow and slide-in animations", "Original panel & HUD design"
                };
            case MACH_DARK ->
                new String[] {
                    "Navy panel · Bright blue accents", "Glow and slide-in animations", "Same layout and HUD as MACH"
                };
            case VANILLA ->
                new String[] {
                    "Dark menu backing · Bevelled gray",
                    "Vanilla pixel font · No glow",
                    "Compact layout, crisp readouts"
                };
        };
        int lineY = textY + 28;

        for (String line : lines) {
            this.screen.texts.textCentered(
                    g,
                    line,
                    x + this.screen.setup.cardW / 2,
                    lineY,
                    6.8F,
                    OnboardingEase.withAlpha(-7362876, alpha * 0.92F));
            lineY += 12;
        }

        if (selected) {
            float check = OnboardingEase.smooth(Math.min(1.0F, OnboardingEase.progress(this.screen.choiceAt, 260L)));
            this.screen.texts.text(
                    g,
                    "✓",
                    x + this.screen.setup.cardW - 30 + (1.0F - check) * 4.0F,
                    y + 26.0F,
                    16.0F * (0.7F + 0.3F * check),
                    OnboardingEase.withAlpha(-11020636, alpha * check));
        }

        if (hoverAmount > 0.6F && !selected) {
            g.outline(
                    x,
                    y,
                    this.screen.setup.cardW,
                    this.screen.setup.cardH,
                    OnboardingEase.withAlpha(-13058568, alpha * 0.4F));
        }
    }

    private static void drawStylePreview(
            GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha, HudSettings.UiStyle style) {
        g.fill(x, y, x + w, y + h, (int) (alpha * 70.0F) << 24 | 329741);
        g.outline(x, y, w, h, OnboardingEase.withAlpha(-13877412, alpha * 0.9F));
        int px = x + (int) (w * 0.16F);
        int py = y + (int) (h * 0.18F);
        int pw = (int) (w * 0.68F);
        int ph = (int) (h * 0.64F);
        if (style != HudSettings.UiStyle.VANILLA) {
            boolean dark = style == HudSettings.UiStyle.MACH_DARK;
            int panel = dark ? 0x0F1924 : 16251902;
            int accent = dark ? 0x5BA8E5 : 2781096;
            g.fill(px, py, px + pw, py + ph, (int) (alpha * 235.0F) << 24 | panel);
            g.outline(px, py, pw, ph, OnboardingEase.withAlpha(accent, alpha * 0.55F));
            g.fill(px + 6, py + 6, px + pw - 6, py + 8, OnboardingEase.withAlpha(accent, alpha * 0.85F));
            g.fill(
                    px + 6,
                    py + 12,
                    px + 6 + (int) (pw * 0.42F),
                    py + 14,
                    OnboardingEase.withAlpha(accent, alpha * 0.55F));
            g.fill(
                    px + 6,
                    py + 17,
                    px + 6 + (int) (pw * 0.58F),
                    py + 19,
                    OnboardingEase.withAlpha(accent, alpha * 0.35F));
            g.fill(
                    px + 6,
                    py + 23,
                    px + 6 + (int) (pw * 0.3F),
                    py + 27,
                    OnboardingEase.withAlpha(accent, alpha * 0.75F));
        } else {
            g.fill(px, py, px + pw, py + ph, (int) (alpha * 235.0F) << 24 | 1052688);
            g.outline(px, py, pw, ph, OnboardingEase.withAlpha(10132122, alpha * 0.6F));
            int bh = Math.max(5, ph / 5);

            for (int i = 0; i < 2; i++) {
                int by = py + 6 + i * (bh + 4);
                g.fill(px + 6, by, px + pw - 6, by + bh, OnboardingEase.withAlpha(9145227, alpha));
                g.fill(px + 6, by, px + pw - 6, by + 1, OnboardingEase.withAlpha(12632256, alpha));
                g.fill(px + 6, by + bh - 1, px + pw - 6, by + bh, OnboardingEase.withAlpha(4868682, alpha));
            }

            g.fill(
                    px + 6,
                    py + ph - 9,
                    px + 6 + (int) (pw * 0.5F),
                    py + ph - 7,
                    OnboardingEase.withAlpha(8191100, alpha * 0.85F));
        }
    }

    void drawCard(GuiGraphicsExtractor g, int index, int x, int y, float alpha, float hoverAmount, long now) {
        boolean selected = this.pageSelected(index);
        float lift = hoverAmount * 3.0F;
        y -= (int) lift;
        int panelColor = selected ? -233691873 : -234154976;
        if (hoverAmount > 0.01F) {
            panelColor = OnboardingEase.lerpColor(panelColor, -233166016, hoverAmount * 0.85F);
        }

        int a = (int) (alpha * 255.0F);
        g.fill(x, y, x + this.screen.setup.cardW, y + this.screen.setup.cardH, a << 24 | panelColor & 16777215);
        int bracket = selected ? -11020636 : (hoverAmount > 0.4F ? -13058568 : -13877412);
        int bAlpha = (int) (alpha * (selected ? 240.0F : 150.0F + 105.0F * hoverAmount));
        int bc = bAlpha << 24 | bracket & 16777215;
        int bl = 10;
        g.fill(x, y, x + bl, y + 1, bc);
        g.fill(x, y, x + 1, y + bl, bc);
        g.fill(x + this.screen.setup.cardW - bl, y, x + this.screen.setup.cardW, y + 1, bc);
        g.fill(x + this.screen.setup.cardW - 1, y, x + this.screen.setup.cardW, y + bl, bc);
        g.fill(x, y + this.screen.setup.cardH - 1, x + bl, y + this.screen.setup.cardH, bc);
        g.fill(x, y + this.screen.setup.cardH - bl, x + 1, y + this.screen.setup.cardH, bc);
        g.fill(
                x + this.screen.setup.cardW - bl,
                y + this.screen.setup.cardH - 1,
                x + this.screen.setup.cardW,
                y + this.screen.setup.cardH,
                bc);
        g.fill(
                x + this.screen.setup.cardW - 1,
                y + this.screen.setup.cardH - bl,
                x + this.screen.setup.cardW,
                y + this.screen.setup.cardH,
                bc);
        int imageW = this.screen.setup.cardW - 20;
        int imageH = (int) (imageW * 0.62F);
        int imgX = x + 10;
        int imgY = y + 10;
        g.blit(GuiPipeline.TEXTURED, artFor(index), imgX, imgY, 0.0F, 0.0F, imageW, imageH, imageW, imageH, -1);
        g.fill(imgX, imgY, imgX + imageW, imgY + imageH, (int) (alpha * 90.0F) << 24 | 329741);
        int scanY = imgY + (int) ((now / 26.0 + index * 37.0) % Math.max(1, imageH));
        g.fill(imgX, scanY, imgX + imageW, scanY + 1, OnboardingEase.withAlpha(-13058568, alpha * 0.35F));
        g.outline(imgX, imgY, imageW, imageH, OnboardingEase.withAlpha(-13877412, alpha * 0.9F));
        int textY = imgY + imageH + 16;
        String title = index == 0 ? "ENABLE CHUNK SKIP" : "DISABLE CHUNK SKIP";
        String subtitle = index == 0 ? "SKIP CHUNKS" : "STREAM CHUNKS";
        this.screen.texts.textCenteredTracked(
                g,
                title,
                x + this.screen.setup.cardW / 2,
                textY,
                11.0F,
                OnboardingEase.withAlpha(selected ? -11020636 : -1510657, alpha),
                0.06F);
        this.screen.texts.textCentered(
                g,
                subtitle,
                x + this.screen.setup.cardW / 2,
                textY + 14.0F,
                6.2F,
                OnboardingEase.withAlpha(-7362876, alpha * 0.8F));
        List<String> lines = index == 0
                ? List.of(
                        "Skip chunk loading at high speed",
                        "Best FPS for exploration & long range",
                        "Distant terrain needs Distant Horizons or Voxy")
                : List.of(
                        "Load real chunks one by one",
                        "May stutter at supersonic speeds",
                        "Best for slower flight in explored areas");
        int lineY = textY + 34;

        for (String line : lines) {
            this.screen.texts.textCentered(
                    g,
                    line,
                    x + this.screen.setup.cardW / 2,
                    lineY,
                    7.0F,
                    OnboardingEase.withAlpha(-7362876, alpha * 0.92F));
            lineY += 12;
        }

        if (selected) {
            float check = OnboardingEase.smooth(Math.min(1.0F, OnboardingEase.progress(this.screen.choiceAt, 260L)));
            int checkSize = 16;
            int checkX = x + this.screen.setup.cardW - 30;
            int checkY = y + 14;
            this.screen.texts.text(
                    g,
                    "✓",
                    checkX + (1.0F - check) * 4.0F,
                    checkY + 12.0F,
                    checkSize * (0.7F + 0.3F * check),
                    OnboardingEase.withAlpha(-11020636, alpha * check));
        }
    }

    private boolean pageSelected(int index) {
        return this.screen.skipChoice != null && this.screen.skipChoice == (index == 0);
    }

    private static Identifier artFor(int index) {
        return index == 0 ? ART_SKIP_ON : ART_SKIP_OFF;
    }
}
