package one.ruri.superflight.client.ui.onboarding;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import one.ruri.superflight.client.flight.OnboardingHandler;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.*;

public final class OnboardingScreen extends Screen {

    Boolean skipChoice;
    long choiceAt = -1L;
    HudSettings.UiStyle styleChoice;
    private long bootStart = -1L;
    private long openedAt = -1L;
    private long closingAt = -1L;
    private boolean continueClicked;
    private long boomAt = -1L;

    private float uiScale = 1.0F;
    private float originX;
    private float originY;
    private int lastHover = -1;
    OnboardingText texts;
    private final OnboardingBackdrop backdrop = new OnboardingBackdrop();
    final OnboardingSetup setup = new OnboardingSetup(this.backdrop, new OnboardingCards(this));
    private final OnboardingBoot boot = new OnboardingBoot(this);
    private final OnboardingSounds sounds = new OnboardingSounds();

    public OnboardingScreen() {
        super(Component.literal("Superflight"));
    }

    @Override
    protected void init() {
        this.texts = new OnboardingText(this.font);
        this.setup.init();
        this.styleChoice = null;
        this.lastHover = -1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mouseX = g.mouseX();
        int mouseY = g.mouseY();

        this.uiScale = Math.min(this.width / 960.0F, this.height / 540.0F);
        this.originX = (this.width - 960.0F * this.uiScale) * 0.5F;
        this.originY = (this.height - 540.0F * this.uiScale) * 0.5F;
        g.fill(0, 0, this.width, this.height, -16579061);
        g.pose().pushMatrix();
        g.pose().translate(this.originX, this.originY);
        g.pose().scale(this.uiScale, this.uiScale);

        try {
            this.renderStage(g, (mouseX - this.originX) / this.uiScale, (mouseY - this.originY) / this.uiScale);
        } finally {
            g.pose().popMatrix();
        }
    }

    private void renderStage(GuiGraphicsExtractor g, float mouseX, float mouseY) {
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
            this.setup.render(g, this.texts, mouseX, mouseY, open, close, this.boomAt);
        }
    }

    private boolean bootRunning() {
        return this.bootStart >= 0L && OnboardingEase.progress(this.bootStart, 5200L) < 1.0F;
    }

    private void skipBoot() {
        if (this.bootRunning()) {
            this.bootStart = Util.getMillis() - 5200L;
            this.openedAt = Util.getMillis();

            this.boomAt = -1L;
        }
    }

    // Card index matches the UiStyle declaration order.
    @SuppressWarnings("EnumOrdinal")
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

            this.boomAt = Util.getMillis();
            this.sounds.playBoom();
            return true;
        }

        if (this.closingAt < 0L && event.isLeftMouse()) {
            double stageX = (mouseX - this.originX) / Math.max(0.001F, this.uiScale);
            double stageY = (mouseY - this.originY) / Math.max(0.001F, this.uiScale);
            int index = this.setup.cardAt(stageX, stageY);
            if (index < 0) {
                return super.mouseClicked(event, doubleClick);
            }

            if (this.setup.page() == 0) {
                this.sounds.playClick();
                this.skipChoice = index == 0;
                this.choiceAt = Util.getMillis();
                this.setup.showPage(1);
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

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (this.continueClicked && this.closingAt < 0L) {
            boolean selectable = this.setup.page() == 0 || this.styleChoice == null;
            double stageX = (mouseX - this.originX) / Math.max(0.001F, this.uiScale);
            double stageY = (mouseY - this.originY) / Math.max(0.001F, this.uiScale);
            int index = selectable ? this.setup.cardAt(stageX, stageY) : -1;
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

                if (this.setup.page() > 0) {
                    this.setup.showPage(0);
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

                this.boomAt = Util.getMillis();
                this.sounds.playBoom();
            }

            return true;
        }
    }

    @Override
    public void onClose() {
        this.beginClose();
    }

    @Override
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

        ConfigStore.set(GeneralSettings.FLIGHT_CONTROL_MODE, GeneralSettings.FlightControlMode.REALISTIC);
        ConfigStore.save();
    }
}
