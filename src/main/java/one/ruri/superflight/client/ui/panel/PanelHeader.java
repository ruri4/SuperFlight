package one.ruri.superflight.client.ui.panel;

import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.config.client.HudSettings;

/** Header bar, page navigation, and skin selector for the control panel. */
final class PanelHeader {
    private final ControlPanelScreen screen;
    private final PanelButtons buttons;

    PanelHeader(ControlPanelScreen screen, PanelButtons buttons) {
        this.screen = screen;
        this.buttons = buttons;
    }

    void header() {
        if (PanelPalette.vanilla()) {
            PanelDraw.fill(1.0F, 1.0F, 718.0F, 43.0F, PanelPalette.tone().headerTop());
            PanelShapes.hline(0.0F, 44.0F, 720.0F, -11908534);
            PanelShapes.hline(0.0F, 45.0F, 720.0F, -16777216);
            String title = "CONTROL PANEL";
            PanelDraw.text(title, 12.0F, 27.5F, 11.0F, PanelPalette.INK, 0.1F);
            float chipX = 12.0F + PanelDraw.textWidth(title, 11.0F, 0.1F) + 12.0F;
            PanelParts.chip(
                    chipX,
                    15.5F,
                    PanelText.mk(SurvivalClientState.displayMk()),
                    7.5F,
                    PanelPalette.BLUE,
                    PanelPalette.PALE,
                    PanelPalette.LINE_BLUE,
                    0.22F);
            this.headerControls();
        } else {
            PanelShapes.gradientV(
                    1.0F,
                    1.0F,
                    718.0F,
                    44.0F,
                    PanelPalette.tone().headerTop(),
                    PanelPalette.tone().headerBottom());
            PanelShapes.hline(0.0F, 45.0F, 720.0F, PanelPalette.LINE);
            PanelImages.logo();
            float x = 91.3F;
            String title = "CONTROL PANEL";
            PanelDraw.text(title, x, 27.5F, 11.0F, PanelPalette.INK, 0.2F);
            float dividerX = x + PanelDraw.textWidth(title, 11.0F, 0.2F) + 10.0F;
            PanelShapes.vline(dividerX, 15.0F, 16.0F, PanelPalette.LINE);
            float chipX = dividerX + 1.0F + 12.0F;
            PanelParts.chip(
                    chipX,
                    15.5F,
                    PanelText.mk(SurvivalClientState.displayMk()),
                    7.5F,
                    PanelPalette.BLUE,
                    PanelPalette.PALE,
                    PanelPalette.LINE_BLUE,
                    0.22F);
            this.headerControls();
        }
    }

    private void headerControls() {
        float right = 708.0F;
        float closeSize = 20.0F;
        float buttonY = 13.0F;
        float closeX = right - closeSize;
        this.buttons.navButton(closeX, buttonY, closeSize, "X", 9.0F, true, this.screen::onClose);
        float nextX = closeX - 8.0F - closeSize;
        this.buttons.navButton(
                nextX,
                buttonY,
                closeSize,
                ">",
                9.0F,
                this.screen.page < ControlPanelScreen.LAST_PAGE,
                () -> this.screen.changePage(this.screen.page + 1));
        String pageNo = String.format("%02d / %02d", this.screen.page, ControlPanelScreen.LAST_PAGE);
        float pageNoRight = nextX - 8.0F;
        PanelDraw.textRight(pageNo, pageNoRight, 27.5F, 6.5F, PanelPalette.FAINT, 0.2F);
        float pageNoLeft = pageNoRight - PanelDraw.textWidth(pageNo, 6.5F, 0.2F);
        float prevX = pageNoLeft - 8.0F - closeSize;
        this.buttons.navButton(
                prevX,
                buttonY,
                closeSize,
                "<",
                9.0F,
                this.screen.page > 1,
                () -> this.screen.changePage(this.screen.page - 1));
        float segH = 20.0F;
        float stylesW = 0.0F;
        for (HudSettings.UiStyle style : HudSettings.UiStyle.values()) {
            stylesW += PanelButtons.styleCellWidth(style);
        }

        float styleX = prevX - 8.0F - stylesW;
        PanelShapes.box(styleX, buttonY, stylesW, segH, 0.0F, PanelPalette.SURFACE, PanelPalette.LINE_BLUE, 1.0F);
        float cellX = styleX;
        for (HudSettings.UiStyle style : HudSettings.UiStyle.values()) {
            float cellW = PanelButtons.styleCellWidth(style);
            this.buttons.styleCell(cellX, buttonY, cellW, segH, style);
            cellX += cellW;
        }

        PanelDraw.textRight("SKIN", styleX - 6.0F, 27.5F, 6.2F, PanelPalette.FAINT, 0.12F);
    }
}
