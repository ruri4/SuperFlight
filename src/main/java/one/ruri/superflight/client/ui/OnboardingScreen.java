package one.ruri.superflight.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.OnboardingHandler;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.HudSettings;

public class OnboardingScreen extends Screen {
    private static final int LOGO_W = 1024;
    private static final int LOGO_H = 591;
    private static final int NEBULA_W = 1280;
    private static final int NEBULA_H = 720;
    private static final int INK = -1510657;
    private static final int DIM = -7362876;
    private static final int FAINT = -11638132;
    private static final int LINE = -13877412;
    private static final int ACCENT = -13058568;
    private static final int GOLD = -673470;
    private static final int OK_GREEN = -11020636;
    private static final int PANEL = -234154976;
    private static final int PANEL_HOVER = -233166016;
    private static final long BOOT_MS = 5200L;
    private static final long BOOM_MS = 1200L;
    private static final long OPEN_MS = 430L;
    private static final long CLOSE_MS = 320L;
    private static final float BOOM_SOUND_AT = 0.58F;
    private static final int SW = 960;
    private static final int SH = 540;
    private static final int STAR_COUNT = 190;
    Boolean skipChoice;
    long choiceAt = -1L;
    private int setupPage;
    private long pageAt = -1L;
    HudSettings.UiStyle styleChoice;
    private long bootStart = -1L;
    private long openedAt = -1L;
    private long closingAt = -1L;
    private boolean continueClicked;
    private long boomAt = -1L;
    private boolean boomPlayed;
    private float uiScale = 1.0F;
    private float originX;
    private float originY;
    private int lastHover = -1;
    int cardW;
    int cardH;
    private int cardY;
    private int gap;
    private final float[] hover = new float[3];
    OnboardingText texts;
    private final OnboardingBackdrop backdrop = new OnboardingBackdrop();
    private final OnboardingCards cards = new OnboardingCards(this);
    private final OnboardingBoot boot = new OnboardingBoot(this);
    private final OnboardingSounds sounds = new OnboardingSounds();

    public OnboardingScreen() {
        super(Component.literal("Superflight"));
    }

    protected void init() {
        this.texts = new OnboardingText(this.font);
        this.gap = Math.max(14, 18);
        this.cardW = Math.min(236, (960 - this.gap * 3) / 2);
        this.cardH = Math.min(310, (int) (this.cardW * 0.62F) + 128);
        this.cardY = 270 - this.cardH / 2 + 26;
        this.setupPage = 0;
        this.pageAt = -1L;
        this.styleChoice = null;
        this.lastHover = -1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mouseX = g.mouseX();
        int mouseY = g.mouseY();
        float partialTick = g.partialTicks();
        this.uiScale = Math.min(this.width / 960.0F, this.height / 540.0F);
        this.originX = (this.width - 960.0F * this.uiScale) * 0.5F;
        this.originY = (this.height - 540.0F * this.uiScale) * 0.5F;
        g.fill(0, 0, this.width, this.height, -16579061);
        g.pose().pushMatrix();
        g.pose().translate(this.originX, this.originY);
        g.pose().scale(this.uiScale, this.uiScale);

        try {
            this.renderStage(
                    g, (mouseX - this.originX) / this.uiScale, (mouseY - this.originY) / this.uiScale, partialTick);
        } finally {
            g.pose().popMatrix();
        }
    }

    private void renderStage(GuiGraphicsExtractor g, float mouseX, float mouseY, float partialTick) {
        if (this.bootStart < 0L) {
            if (this.minecraft.gui.overlay() != null) {
                g.fill(0, 0, 960, 540, -16579061);
                return;
            }

            this.bootStart = Util.getMillis();
            this.sounds.startWind();
            this.openedAt = this.bootStart + 5200L;
        }

        float boot = OnboardingEase.progress(this.bootStart, 5200L);
        if (boot < 1.0F) {
            this.backdrop.renderBackdrop(g, 0.25F + 1.25F * OnboardingEase.smooth(boot / 0.28F), 1.0F);
            this.boot.renderBoot(g, boot);
        } else if (!this.continueClicked) {
            this.backdrop.renderBackdrop(g, -0.3F, 0.9F);
            this.boot.renderReady(g);
        } else if (this.closingAt >= 0L && OnboardingEase.progress(this.closingAt, 320L) >= 1.0F) {
            this.finish();
        } else {
            float open = OnboardingEase.easeOut(OnboardingEase.progress(this.openedAt, 430L));
            float close =
                    this.closingAt < 0L ? 0.0F : OnboardingEase.easeIn(OnboardingEase.progress(this.closingAt, 320L));
            float alpha = open * (1.0F - close);
            float warp = -0.35F;
            if (this.boomAt > 0L) {
                float blend = OnboardingEase.smooth(Math.min(1.0F, (float) (Util.getMillis() - this.boomAt) / 700.0F));
                warp = 1.6F + -1.95F * blend;
            }

            this.backdrop.renderBackdrop(g, warp, 0.85F);
            g.fill(0, 0, 960, 540, 1711276032);
            if (this.boomAt > 0L) {
                long elapsed = Util.getMillis() - this.boomAt;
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

            float headY = 62.100002F;
            int centerX = 480;
            this.texts.textCenteredTracked(
                    g, "FIRST-TIME SETUP", centerX, headY, 17.0F, OnboardingEase.withAlpha(-1510657, alpha), 0.1F);
            this.texts.textCentered(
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
            if (this.setupPage == 0) {
                this.texts.textCentered(
                        g,
                        "Choose Chunk Skip Mode",
                        centerX,
                        headY + 42.0F,
                        11.0F,
                        OnboardingEase.withAlpha(-1510657, alpha * 0.95F));
                this.texts.textCentered(
                        g,
                        "Skip chunk loading at high speed for higher FPS; turn off to load real chunks one by one",
                        centerX,
                        headY + 58.0F,
                        7.0F,
                        OnboardingEase.withAlpha(-7362876, alpha * 0.9F));
            } else {
                this.texts.textCentered(
                        g,
                        "Choose Interface Style",
                        centerX,
                        headY + 42.0F,
                        11.0F,
                        OnboardingEase.withAlpha(-1510657, alpha * 0.95F));
                this.texts.textCentered(
                        g,
                        "Control panel and HUD look with identical features; switch anytime in the top right of the panel",
                        centerX,
                        headY + 58.0F,
                        7.0F,
                        OnboardingEase.withAlpha(-7362876, alpha * 0.9F));
            }

            long now = Util.getMillis();
            float openPage =
                    this.setupPage == 0 ? open : OnboardingEase.easeOut(OnboardingEase.progress(this.pageAt, 320L));
            float cardAlphaBase = 1.0F - close;
            int indexHover = this.cardAt(mouseX, mouseY);

            for (int i = 0; i < this.cardCount(); i++) {
                float stagger = OnboardingEase.smooth((openPage - i * 0.12F) / 0.55F);
                if (!(stagger <= 0.0F)) {
                    int x = this.cardX(i);
                    int y = this.cardY + (int) ((1.0F - stagger) * 26.0F) + (int) (close * 18.0F);
                    float hovTarget = indexHover == i ? 1.0F : 0.0F;
                    this.hover[i] = this.hover[i] + (hovTarget - this.hover[i]) * 0.18F;
                    if (this.setupPage == 0) {
                        this.cards.drawCard(g, i, x, y, alpha * stagger * cardAlphaBase, this.hover[i], now);
                    } else {
                        this.cards.drawStyleCard(g, i, x, y, alpha * stagger * cardAlphaBase, this.hover[i], now);
                    }
                }
            }

            float footerY = this.cardY + this.cardH + 44.0F;
            String hint = this.setupPage == 0 ? "Click a card to continue" : "Click a card to finish setup";
            this.texts.textCentered(g, hint, centerX, footerY, 8.2F, OnboardingEase.withAlpha(-1510657, alpha * 0.75F));
            String pageLine = this.setupPage + 1 + " / 2" + (this.setupPage > 0 ? "    ·    ESC to go back" : "");
            this.texts.textCentered(
                    g, pageLine, centerX, footerY + 14.0F, 6.4F, OnboardingEase.withAlpha(-7362876, alpha * 0.7F));
        }
    }

    private int cardCount() {
        return this.setupPage == 0 ? 2 : HudSettings.UiStyle.values().length;
    }

    private int cardX(int index) {
        int total = this.cardW * this.cardCount() + this.gap * (this.cardCount() - 1);
        int x0 = 480 - total / 2;
        return x0 + index * (this.cardW + this.gap);
    }

    private boolean bootRunning() {
        return this.bootStart >= 0L && OnboardingEase.progress(this.bootStart, 5200L) < 1.0F;
    }

    private void skipBoot() {
        if (this.bootRunning()) {
            this.bootStart = Util.getMillis() - 5200L;
            this.openedAt = Util.getMillis();
            this.boomPlayed = true;
            this.boomAt = -1L;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (this.bootRunning()) {
            this.skipBoot();
            return true;
        }

        if (!this.continueClicked && event.isLeftMouse()) {
            this.continueClicked = true;
            this.openedAt = Util.getMillis();
            this.sounds.playClick();
            this.sounds.stopWind();
            this.boomPlayed = true;
            this.boomAt = Util.getMillis();
            this.sounds.playBoom();
            return true;
        }

        if (this.closingAt < 0L && event.isLeftMouse()) {
            double stageX = (mouseX - this.originX) / Math.max(0.001F, this.uiScale);
            double stageY = (mouseY - this.originY) / Math.max(0.001F, this.uiScale);
            int index = this.cardAt(stageX, stageY);
            if (index < 0) {
                return super.mouseClicked(event, doubleClick);
            }

            if (this.setupPage == 0) {
                this.sounds.playClick();
                this.skipChoice = index == 0;
                this.choiceAt = Util.getMillis();
                this.setupPage = 1;
                this.pageAt = Util.getMillis();
                Arrays.fill(this.hover, 0.0F);
                return true;
            }

            if (this.styleChoice != null) {
                return true;
            }

            this.sounds.playClick();
            this.styleChoice = HudSettings.UiStyle.values()[index];
            this.choiceAt = Util.getMillis();
            this.beginClose();
            return true;
        } else {
            return super.mouseClicked(event, doubleClick);
        }
    }

    public void mouseMoved(double mouseX, double mouseY) {
        if (this.continueClicked && this.closingAt < 0L) {
            boolean selectable = this.setupPage == 0 || this.styleChoice == null;
            double stageX = (mouseX - this.originX) / Math.max(0.001F, this.uiScale);
            double stageY = (mouseY - this.originY) / Math.max(0.001F, this.uiScale);
            int index = selectable ? this.cardAt(stageX, stageY) : -1;
            if (index != this.lastHover) {
                this.lastHover = index;
                if (index >= 0) {
                    this.sounds.playHover();
                }
            }

            super.mouseMoved(mouseX, mouseY);
        } else {
            this.lastHover = -1;
            super.mouseMoved(mouseX, mouseY);
        }
    }

    private int cardAt(double mouseX, double mouseY) {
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

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (this.bootRunning()) {
            this.skipBoot();
            return true;
        }

        if (this.continueClicked) {
            if (keyCode == InputConstants.KEY_ESCAPE) {
                if (this.closingAt >= 0L) {
                    return true;
                }

                if (this.setupPage > 0) {
                    this.setupPage = 0;
                    this.pageAt = Util.getMillis();
                    Arrays.fill(this.hover, 0.0F);
                    this.sounds.playClick();
                } else {
                    this.beginClose();
                }

                return true;
            } else {
                return super.keyPressed(event);
            }
        } else {
            if (keyCode == InputConstants.KEY_ESCAPE
                    || keyCode == InputConstants.KEY_SPACE
                    || keyCode == InputConstants.KEY_RETURN) {
                this.continueClicked = true;
                this.openedAt = Util.getMillis();
                this.sounds.playClick();
                this.sounds.stopWind();
                this.boomPlayed = true;
                this.boomAt = Util.getMillis();
                this.sounds.playBoom();
            }

            return true;
        }
    }

    public void onClose() {
        this.beginClose();
    }

    public void removed() {
        this.sounds.stopWind();
        super.removed();
    }

    private void beginClose() {
        if (this.closingAt < 0L) {
            this.closingAt = Util.getMillis();
        }
    }

    private void finish() {
        this.sounds.stopWind();
        this.applyChoices();
        OnboardingHandler.markCompleted();
        this.minecraft.gui.setScreen(new TitleScreen());
    }

    private void applyChoices() {
        if (this.skipChoice != null) {
            ChunkSkipSettings.setChunkSkipForAll(this.skipChoice);
        }

        if (this.styleChoice != null) {
            UiSkin.set(this.styleChoice);
        }

        FxConfig.setValue(GeneralSettings.FLIGHT_CONTROL_MODE, GeneralSettings.FlightControlMode.REALISTIC);
        FxConfig.saveClient();
    }
}
