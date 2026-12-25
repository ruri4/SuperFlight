package one.ruri.superflight.client.ui.onboarding;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** Renders the boot sequence and ready prompt for the onboarding screen. */
final class OnboardingBoot {
    private static final String[] BOOT_LINES = new String[] {
        "FLY-BY-WIRE ONLINE", "PROPULSION UNIT CALIBRATED", "CHUNK STREAMER SELF-TEST", "COCKPIT HUD ONLINE"
    };
    private final OnboardingScreen screen;

    OnboardingBoot(OnboardingScreen screen) {
        this.screen = screen;
    }

    void renderBoot(GuiGraphicsExtractor g, float t) {
        int cx = 480;
        float fade = 1.0F - OnboardingEase.smooth((t - 0.88F) / 0.12F);
        float in = OnboardingEase.smooth(t / 0.18F);
        OnboardingLogo.drawLogo(g, 1.0F + 0.2F * (1.0F - in), in * fade, 2.0F * OnboardingEase.breathe(), 216.0F);
        this.screen.texts.textCenteredTracked(
                g,
                "Superflight · Supersonic Flight System",
                cx,
                312.0F,
                9.0F,
                OnboardingEase.withAlpha(-7362876, fade * in),
                0.16F);
        int logY = 367;
        int lines = 0;

        for (int i = 0; i < BOOT_LINES.length; i++) {
            float lineIn = OnboardingEase.smooth((t - 0.16F - i * 0.14F) / 0.1F);
            if (!(lineIn <= 0.0F)) {
                lines++;
                String prefix = "> ";
                String s = prefix + BOOT_LINES[i];
                String typed = s.substring(0, Math.max(1, (int) (s.length() * Math.min(1.0F, lineIn * 1.6F))));
                this.screen.texts.text(
                        g,
                        typed,
                        cx - 150.0F,
                        logY + i * 13.0F,
                        7.0F,
                        OnboardingEase.withAlpha(i == BOOT_LINES.length - 1 ? -11020636 : -7362876, fade * 0.95F));
            }
        }

        if (lines == 0) {
            this.screen.texts.text(
                    g, "> INITIALIZING", cx - 150.0F, logY, 7.0F, OnboardingEase.withAlpha(-7362876, fade));
        }

        float barP = OnboardingEase.smooth((t - 0.1F) / 0.7F);
        int barY = logY + BOOT_LINES.length * 13 + 14;
        int barW = 300;
        g.fill(cx - barW / 2, barY, cx + barW / 2, barY + 2, OnboardingEase.withAlpha(-13877412, fade * 0.9F));
        int filled = (int) (barW * barP);
        if (filled > 0) {
            g.fill(
                    cx - barW / 2,
                    barY,
                    cx - barW / 2 + filled,
                    barY + 2,
                    OnboardingEase.withAlpha(-13058568, fade * 0.95F));
            g.fill(
                    cx - barW / 2 + filled - 2,
                    barY - 2,
                    cx - barW / 2 + filled,
                    barY + 4,
                    OnboardingEase.withAlpha(-1510657, fade));
        }

        this.screen.texts.textCentered(
                g,
                (int) (barP * 100.0F) + "%",
                cx,
                barY + 16.0F,
                6.4F,
                OnboardingEase.withAlpha(-7362876, fade * 0.9F));
        this.screen.texts.textCentered(
                g,
                "Click to skip",
                cx,
                478.0F,
                6.6F,
                OnboardingEase.withAlpha(-7362876, 0.45F + 0.25F * (float) Math.sin(Util.getMillis() / 340.0)));
    }

    void renderReady(GuiGraphicsExtractor g) {
        int cx = 480;
        float breath = OnboardingEase.breathe();
        OnboardingLogo.drawLogo(g, 1.0F + 0.012F * breath, 1.0F, 3.0F * breath, 226.79999F);
        this.screen.texts.textCenteredTracked(
                g,
                "Superflight · Supersonic Flight System",
                cx,
                322.8F,
                9.5F,
                OnboardingEase.withAlpha(-7362876, 0.95F),
                0.16F);
        float pulse = 0.5F + 0.5F * (float) Math.sin(Util.getMillis() / 300.0);
        this.screen.texts.textCenteredTracked(
                g,
                "Click to continue",
                cx,
                399.6F,
                10.0F,
                OnboardingEase.withAlpha(-673470, 0.55F + 0.45F * pulse),
                0.1F);
        g.fill(
                cx - (int) (40.0F * (0.4F + 0.6F * pulse)),
                408,
                cx + (int) (40.0F * (0.4F + 0.6F * pulse)),
                409,
                OnboardingEase.withAlpha(-673470, 0.25F + 0.25F * pulse));
    }
}
