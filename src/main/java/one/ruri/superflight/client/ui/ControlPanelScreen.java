package one.ruri.superflight.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.survival.ClientFeedback;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.survival.SurvivalFeedback;

public final class ControlPanelScreen extends Screen {
    private static final float HEAD_H = 46.0F;
    private static final float FOOT_TOP = 368.0F;
    private static final float CONTENT_X = 14.0F;
    private static final float CONTENT_TOP = 57.0F;
    private static final float COL_UP_X = 14.0F;
    private static final float COL_UP_W = 202.0F;
    private static final float COL_CORE_X = 228.0F;
    private static final float COL_CORE_W = 214.0F;
    private static final float COL_SYS_X = 454.0F;
    private static final float COL_SYS_W = 252.0F;
    private static final float LADDER_ROW = 29.0F;
    private final List<PanelHit> hits = new ArrayList<>();
    private final PanelButtons buttons = new PanelButtons(this.hits);
    private final PanelHeader header = new PanelHeader(this, this.buttons);
    private final UpgradeColumn upgrades = new UpgradeColumn(this.hits, this.buttons);
    private final CoreColumn core = new CoreColumn(this.buttons);
    private final SystemsColumn systems = new SystemsColumn(this.buttons);
    int page = 1;
    static final int LAST_PAGE = 5;
    private final long openedAt = System.currentTimeMillis();
    private int lastHovered = -1;
    private static String localHintText = "";
    private static long localHintExpires;
    private SurvivalFeedback lastFeedback;
    private static String version = "";
    private static boolean open;

    public ControlPanelScreen() {
        super(Component.literal("Superflight Control Panel"));
    }

    public static boolean isOpen() {
        return open;
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected void init() {
        super.init();
        open = true;
        ThemeColorBox.resetEditorState();
        TuningPage.resetState();
        PanelSounds.open();
    }

    public void removed() {
        SliderInput.cancel();
        ConfigStore.resumeSaves();
        open = false;
        super.removed();
    }

    public void onClose() {
        open = false;
        PanelSounds.close();
        super.onClose();
    }

    private static String version() {
        if (version.isEmpty()) {
            version = FabricLoader.getInstance()
                    .getModContainer("superflight")
                    .map(container -> container.getMetadata().getVersion().getFriendlyString())
                    .orElse("");
        }

        return version;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        PanelDraw.begin(graphics, this.width, this.height, mouseX, mouseY, this.openedAt);

        try {
            this.hits.clear();
            float time = PanelDraw.animSeconds();
            int scrim = PanelPalette.vanilla() ? -1072689136 : 1510082059;
            float scrimFade = PanelPalette.vanilla() ? Math.min(1.0F, time / 0.05F) : Math.min(1.0F, time / 0.1F);
            graphics.fill(0, 0, this.width, this.height, PanelDraw.withAlpha(scrim, scrimFade));
            PanelDraw.pushPanel(PanelDraw.block(0.0F, 0.18F));
            PanelImages.panelShadow();
            PanelShapes.gradientV(0.0F, 0.0F, 720.0F, 393.0F, PanelPalette.PAPER, PanelPalette.PAPER_BOTTOM);
            PanelImages.watermark();
            this.panelBorder();
            if (PanelDraw.pushBlock(PanelDraw.block(0.05F, 0.16F), 8.0F)) {
                this.header.header();
                PanelDraw.popBlock();
            }

            if (this.page == 1) {
                this.pageOne(graphics);
            } else if (this.page == 2) {
                SettingsPage.render(graphics, this.hits);
            } else if (this.page == 3) {
                EffectsPage.render(graphics, this.hits);
            } else if (this.page == 4) {
                FlightLogPage.render(graphics);
            } else if (this.page == 5) {
                TuningPage.render(graphics, this.hits);
            }

            if (PanelDraw.pushBlock(PanelDraw.block(0.26F, 0.16F), 6.0F)) {
                this.footer();
                PanelDraw.popBlock();
            }

            this.updateHoverSound();
            this.updateFeedbackSound();
            PanelDraw.popPanel();
        } finally {
            PanelDraw.end();
        }
    }

    void changePage(int next) {
        if (next >= 1 && next <= LAST_PAGE && next != this.page) {
            this.page = next;
            this.hits.clear();
            this.lastHovered = -1;
            PanelDraw.resetPageAnim();
            PanelSounds.switchValue();
        }
    }

    static void showHint(String text) {
        localHintText = text == null ? "" : text;
        localHintExpires = System.currentTimeMillis() + 3000L;
    }

    private static String activeHint() {
        return System.currentTimeMillis() < localHintExpires ? localHintText : "";
    }

    private void updateHoverSound() {
        if (!(PanelDraw.animSeconds() < 0.45F)) {
            float logicalX = PanelDraw.mouseX();
            float logicalY = PanelDraw.mouseY();
            int hovered = -1;

            for (int i = 0; i < this.hits.size(); i++) {
                PanelHit hit = this.hits.get(i);
                if (hit.contains(logicalX, logicalY)) {
                    hovered = i;
                    break;
                }
            }

            if (hovered != this.lastHovered) {
                this.lastHovered = hovered;
                if (hovered >= 0) {
                    PanelSounds.hover();
                }
            }
        }
    }

    private void updateFeedbackSound() {
        SurvivalFeedback feedback = ClientFeedback.get();
        if (feedback != this.lastFeedback) {
            this.lastFeedback = feedback;
            if (feedback != null) {
                if (feedback.success()) {
                    PanelSounds.ok();
                } else {
                    PanelSounds.deny();
                }
            }
        }
    }

    private void panelBorder() {
        if (PanelPalette.vanilla()) {
            float t = 1.0F;
            PanelShapes.hline(0.0F, 0.0F, 720.0F, -6645094);
            PanelShapes.vline(0.0F, 0.0F, 393.0F, -6645094);
            PanelShapes.hline(0.0F, 393.0F - t, 720.0F, -12961222);
            PanelShapes.vline(720.0F - t, 0.0F, 393.0F, -12961222);
            PanelShapes.stroke(0.0F, 0.0F, 720.0F, 393.0F, -16777216);
        } else {
            PanelShapes.stroke(0.0F, 0.0F, 720.0F, 393.0F, PanelPalette.LINE_BLUE);
            PanelDraw.fill(0.0F, 0.0F, 15.0F, 2.0F, PanelPalette.BLUE);
            PanelDraw.fill(0.0F, 0.0F, 2.0F, 15.0F, PanelPalette.BLUE);
            PanelDraw.fill(705.0F, 0.0F, 15.0F, 2.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(718.0F, 0.0F, 2.0F, 15.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(0.0F, 391.0F, 15.0F, 2.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(0.0F, 378.0F, 2.0F, 15.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(705.0F, 391.0F, 15.0F, 2.0F, PanelPalette.BLUE);
            PanelDraw.fill(718.0F, 378.0F, 2.0F, 15.0F, PanelPalette.BLUE);
        }
    }

    private void footer() {
        if (PanelPalette.vanilla()) {
            PanelShapes.hline(0.0F, 367.0F, 720.0F, -11908534);
            PanelShapes.hline(0.0F, 368.0F, 720.0F, -16777216);
            PanelDraw.fill(0.0F, 369.0F, 720.0F, 23.0F, PanelPalette.tone().footer());
        } else {
            PanelShapes.hline(0.0F, 368.0F, 720.0F, PanelPalette.LINE);
            PanelDraw.fill(0.0F, 369.0F, 720.0F, 24.0F, PanelPalette.tone().footer());
        }

        float baseline = 383.0F;
        SurvivalFeedback feedback = ClientFeedback.get();
        String feedbackText = PanelText.feedback(feedback);
        String hintText = activeHint();
        String line = !hintText.isEmpty() ? hintText : feedbackText;
        String hint = "R / ESC CLOSE";
        int feedbackColor = !hintText.isEmpty()
                ? PanelPalette.OK
                : (feedback == null ? PanelPalette.FAINT : (feedback.success() ? PanelPalette.BLUE : PanelPalette.BAD));
        PanelDraw.text(
                line.isEmpty() ? hint : line,
                12.0F,
                baseline,
                5.8F,
                line.isEmpty() ? PanelPalette.FAINT : feedbackColor,
                0.12F);
        String right = "SUPERFLIGHT" + (version().isEmpty() ? "" : " · " + version());
        PanelDraw.textRight(right, 708.0F, baseline, 5.8F, PanelPalette.FAINT, 0.16F);
    }

    private void pageOne(GuiGraphicsExtractor graphics) {
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.09F, 0.18F), 10.0F)) {
            this.upgrades.upgradeColumn();
            PanelDraw.popBlock();
        }

        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.12F, 0.18F), 10.0F)) {
            this.core.coreColumn(graphics);
            PanelDraw.popBlock();
        }

        this.systems.systemsColumn();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.isLeftMouse()) {
            ConfigStore.holdSaves();
            SliderInput.commit();
            float logicalX = PanelDraw.logicalX(mouseX);
            float logicalY = PanelDraw.logicalY(mouseY);

            for (PanelHit hit : this.hits) {
                if (hit.contains(logicalX, logicalY)) {
                    PanelSounds.click();
                    hit.action().run();
                    return true;
                }
            }

            if (logicalX < -8.0F || logicalY < -8.0F || logicalX > 728.0F || logicalY > 401.0F) {
                this.onClose();
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.page == 2) {
            SettingsPage.scrollBy(scrollY);
            return true;
        } else if (this.page == 3) {
            EffectsPage.scrollBy(scrollY);
            return true;
        } else if (this.page == 5) {
            TuningPage.scrollBy(scrollY);
            return true;
        } else {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (this.page == 2 && SettingsPage.isScrollDragging()) {
            SettingsPage.dragScrollTo(PanelDraw.logicalY(mouseY));
            return true;
        } else if (this.page == 2 && SettingsSliders.isDraggingSlider()) {
            SettingsSliders.drag(PanelDraw.logicalX(mouseX));
            return true;
        } else if (this.page == 3 && EffectsPage.isScrollDragging()) {
            EffectsPage.dragScrollTo(PanelDraw.logicalY(mouseY));
            return true;
        } else if (this.page == 3 && EffectsPage.isDragging()) {
            EffectsPage.dragOnPage(PanelDraw.logicalX(mouseX));
            return true;
        } else if (this.page == 5 && TuningPage.isScrollDragging()) {
            TuningPage.dragScrollTo(PanelDraw.logicalY(mouseY));
            return true;
        } else if (this.page == 5 && TuningPage.isDragging()) {
            TuningPage.drag(PanelDraw.logicalX(mouseX));
            return true;
        } else {
            return super.mouseDragged(event, dragX, dragY);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        SettingsPage.releaseScroll();
        SettingsSliders.release();
        EffectsPage.releaseScroll();
        EffectsPage.release();
        TuningPage.releaseScroll();
        TuningPage.release();
        ConfigStore.resumeSaves();
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (SliderInput.isActive()) {
            SliderInput.key(event);
            return true;
        }

        if (!ControlPanelKey.KEY.matches(event) && event.key() != InputConstants.KEY_ESCAPE) {
            return super.keyPressed(event);
        }

        ControlPanelKey.suppressReopen();
        this.onClose();
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (SliderInput.isActive()) {
            SliderInput.type(event.codepoint());
            return true;
        }

        return super.charTyped(event);
    }
}
