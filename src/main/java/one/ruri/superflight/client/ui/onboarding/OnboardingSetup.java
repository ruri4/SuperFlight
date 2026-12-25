package one.ruri.superflight.client.ui.onboarding;

import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import one.ruri.superflight.config.client.HudSettings;

/** Setup pages of the onboarding screen: card layout, hover state and drawing. */
final class OnboardingSetup {

    private final OnboardingBackdrop backdrop;
    private final OnboardingCards cards;
    private final float[] hover = new float[3];
    private int page;
    private long pageAt = -1L;
    int cardW;
    int cardH;
    private int cardY;
    private int gap;

    OnboardingSetup(OnboardingBackdrop backdrop, OnboardingCards cards) {
        this.backdrop = backdrop;
        this.cards = cards;
    }

    void init() {
        this.gap = Math.max(14, 18);
        this.cardW = Math.min(236, (960 - this.gap * 3) / 2);
        this.cardH = Math.min(310, (int) (this.cardW * 0.62F) + 128);
        this.cardY = 270 - this.cardH / 2 + 26;
        this.page = 0;
        this.pageAt = -1L;
    }

    int page() {
        return this.page;
    }

    void showPage(int page) {
        this.page = page;
        this.pageAt = Util.getMillis();
        Arrays.fill(this.hover, 0.0F);
    }

    void render(
            GuiGraphicsExtractor g,
            OnboardingText texts,
            float mouseX,
            float mouseY,
            float open,
            float close,
            long boomAt) {
        float alpha = open * (1.0F - close);
        float warp = -0.35F;
        if (boomAt > 0L) {
            float blend = OnboardingEase.smooth(Math.min(1.0F, (float) (Util.getMillis() - boomAt) / 700.0F));
            warp = 1.6F + -1.95F * blend;
        }

        this.backdrop.renderBackdrop(g, warp, 0.85F);
        g.fill(0, 0, 960, 540, 1711276032);
        if (boomAt > 0L) {
            renderBoom(g, boomAt);
        }

        this.renderHeader(g, texts, alpha);
        this.renderCards(g, mouseX, mouseY, open, close, alpha);
        this.renderFooter(g, texts, alpha);
    }

    private static void renderBoom(GuiGraphicsExtractor g, long boomAt) {
        long elapsed = Util.getMillis() - boomAt;
        if (elapsed < 800L) {
            float p = (float) elapsed / 800.0F;
            int cx = 480;
            int cy = 270;
            double maxR = Math.sqrt(cx * cx + cy * cy) * 1.45;

            for (int ring = 0; ring < 2; ring++) {
                double rr = maxR * (0.3 + 0.7 * p) * (ring == 0 ? 1.0 : 0.68);
                int a = (int) (230.0F * (1.0F - p) * (ring == 0 ? 1.0F : 0.55F));
                OnboardingLogo.drawRing(g, cx, cy, rr, rr * 0.62, a, 16777215);
            }

            int fa = (int) (200.0F * (1.0F - p));
            g.fill(0, 0, 960, 540, fa << 24 | 16777215);
        }
    }

    private void renderHeader(GuiGraphicsExtractor g, OnboardingText texts, float alpha) {
        float headY = 62.100002F;
        int centerX = 480;
        texts.textCenteredTracked(
                g, "FIRST-TIME SETUP", centerX, headY, 17.0F, OnboardingEase.withAlpha(-1510657, alpha), 0.1F);
        texts.textCentered(
                g,
                "SYSTEM ONBOARDING",
                centerX,
                headY + 15.0F,
                7.5F,
                OnboardingEase.withAlpha(-7362876, alpha * 0.85F));
        g.fill(
                centerX - 74,
                (int) headY + 23,
                centerX + 74,
                (int) headY + 24,
                OnboardingEase.withAlpha(-13877412, alpha));
        if (this.page == 0) {
            texts.textCentered(
                    g,
                    "Choose Chunk Skip Mode",
                    centerX,
                    headY + 42.0F,
                    11.0F,
                    OnboardingEase.withAlpha(-1510657, alpha * 0.95F));
            texts.textCentered(
                    g,
                    "Skip chunk loading at high speed for higher FPS; turn off to load real chunks one by one",
                    centerX,
                    headY + 58.0F,
                    7.0F,
                    OnboardingEase.withAlpha(-7362876, alpha * 0.9F));
        } else {
            texts.textCentered(
                    g,
                    "Choose Interface Style",
                    centerX,
                    headY + 42.0F,
                    11.0F,
                    OnboardingEase.withAlpha(-1510657, alpha * 0.95F));
            texts.textCentered(
                    g,
                    "Control panel and HUD look with identical features; switch anytime in the top right of the panel",
                    centerX,
                    headY + 58.0F,
                    7.0F,
                    OnboardingEase.withAlpha(-7362876, alpha * 0.9F));
        }
    }

    private void renderCards(GuiGraphicsExtractor g, float mouseX, float mouseY, float open, float close, float alpha) {
        long now = Util.getMillis();
        float openPage = this.page == 0 ? open : OnboardingEase.easeOut(OnboardingEase.progress(this.pageAt, 320L));
        float cardAlphaBase = 1.0F - close;
        int indexHover = this.cardAt(mouseX, mouseY);

        for (int i = 0; i < this.cardCount(); i++) {
            float stagger = OnboardingEase.smooth((openPage - i * 0.12F) / 0.55F);
            if (!(stagger <= 0.0F)) {
                int x = this.cardX(i);
                int y = this.cardY + (int) ((1.0F - stagger) * 26.0F) + (int) (close * 18.0F);
                float hovTarget = indexHover == i ? 1.0F : 0.0F;
                this.hover[i] = this.hover[i] + (hovTarget - this.hover[i]) * 0.18F;
                if (this.page == 0) {
                    this.cards.drawCard(g, i, x, y, alpha * stagger * cardAlphaBase, this.hover[i], now);
                } else {
                    this.cards.drawStyleCard(g, i, x, y, alpha * stagger * cardAlphaBase, this.hover[i], now);
                }
            }
        }
    }

    private void renderFooter(GuiGraphicsExtractor g, OnboardingText texts, float alpha) {
        int centerX = 480;
        float footerY = this.cardY + this.cardH + 44.0F;
        String hint = this.page == 0 ? "Click a card to continue" : "Click a card to finish setup";
        texts.textCentered(g, hint, centerX, footerY, 8.2F, OnboardingEase.withAlpha(-1510657, alpha * 0.75F));
        String pageLine = this.page + 1 + " / 2" + (this.page > 0 ? "    ·    ESC to go back" : "");
        texts.textCentered(
                g, pageLine, centerX, footerY + 14.0F, 6.4F, OnboardingEase.withAlpha(-7362876, alpha * 0.7F));
    }

    int cardAt(double mouseX, double mouseY) {
        for (int i = 0; i < this.cardCount(); i++) {
            int x = this.cardX(i);
            if (mouseX >= x
                    && mouseX < x + this.cardW
                    && mouseY >= this.cardY - 4
                    && mouseY < this.cardY + this.cardH + 4) {
                return i;
            }
        }

        return -1;
    }

    private int cardCount() {
        return this.page == 0 ? 2 : HudSettings.UiStyle.values().length;
    }

    private int cardX(int index) {
        int total = this.cardW * this.cardCount() + this.gap * (this.cardCount() - 1);
        int x0 = 480 - total / 2;
        return x0 + index * (this.cardW + this.gap);
    }
}
