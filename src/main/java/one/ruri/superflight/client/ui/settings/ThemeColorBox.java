package one.ruri.superflight.client.ui.settings;

import java.util.List;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.theme.Hsv;
import one.ruri.superflight.client.ui.draw.*;

/** Collapsible theme colour editor box and HSV drag state. */
public final class ThemeColorBox {
    static boolean colorOpen;
    private static int colorTarget;
    static int draggingThemeSlider = -1;
    private static float themeSliderLeft;
    private static float themeSliderWidth;
    private static final float[] themeHue = new float[2];
    private static final float[] themeSat = new float[2];
    private static final float[] themeVal = new float[2];
    private static final int[] themeApplied = new int[2];
    private static boolean themeFieldsSynced;

    private ThemeColorBox() {}

    static void colorBox(float x, float top, float width, List<PanelHit> hits) {
        if (!themeFieldsSynced) {
            syncThemeFields();
        }

        int rows = colorOpen ? 4 : 0;
        float height = 16.0F + rows * 21.0F + 5.0F;
        PanelShapes.box(x, top, width, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
        float fontSize = 6.2F;
        float tracking = 0.26F;
        String title = "COLOUR";
        PanelDraw.text(title, x + 9.0F, top + 4.0F + 8.0F, fontSize, PanelPalette.MUTED, tracking);
        float labelWidth = PanelDraw.textWidth(title, fontSize, tracking);
        float ruleLeft = x + 9.0F + labelWidth + 6.0F;
        float arrowX = x + width - 9.0F - 9.0F;
        float textSwatchX = arrowX - 19.0F;
        float mainSwatchX = textSwatchX - 19.0F;
        float resetX = mainSwatchX - 48.0F;
        PanelShapes.hline(ruleLeft, top + 4.0F + 6.0F, resetX - 6.0F - ruleLeft, PanelPalette.LINE);
        themeSwatch(mainSwatchX, top + 4.0F + 1.5F, UiSkin.mainRgb(), colorTarget == 0);
        themeSwatch(textSwatchX, top + 4.0F + 1.5F, UiSkin.textRgb(), colorTarget == 1);
        hits.add(new PanelHit(mainSwatchX - 2.0F, top + 4.0F - 1.0F, 19.0F, 14.0F, () -> {
            PanelSounds.switchValue();
            colorTarget = 0;
            colorOpen = true;
        }));
        hits.add(new PanelHit(textSwatchX - 2.0F, top + 4.0F - 1.0F, 19.0F, 14.0F, () -> {
            PanelSounds.switchValue();
            colorTarget = 1;
            colorOpen = true;
        }));
        String reset = "DEF";
        float resetSize = 5.4F;
        float resetWidth = PanelDraw.textWidth(reset, resetSize, 0.08F) + 8.0F;
        PanelShapes.box(
                resetX, top + 4.0F + 1.0F, resetWidth, 10.0F, 2.0F, PanelPalette.SURFACE, PanelPalette.LINE_BLUE, 1.0F);
        PanelDraw.textCenter(reset, resetX + resetWidth * 0.5F, top + 4.0F + 8.6F, resetSize, PanelPalette.BLUE, 0.08F);
        hits.add(new PanelHit(resetX, top + 4.0F, resetWidth, 12.0F, () -> {
            PanelSounds.switchValue();
            UiSkin.resetColors();
            themeFieldsSynced = false;
        }));
        PanelDraw.text(colorOpen ? "v" : ">", arrowX, top + 4.0F + 8.0F, 7.0F, PanelPalette.BLUE, 0.0F);
        hits.add(new PanelHit(x, top, width, 16.0F, () -> {
            colorOpen = !colorOpen;
            PanelSounds.switchValue();
        }));
        if (colorOpen) {
            float rowTop = top + SettingsWidgets.boxRowStart();
            float innerX = x + 9.0F;
            float innerWidth = width - 18.0F;
            float gap = 6.0F;
            float cellWidth = (innerWidth - gap) * 0.5F;
            themeChoice(
                    innerX, rowTop, cellWidth, "MAIN", UiSkin.mainRgb(), colorTarget == 0, hits, () -> colorTarget = 0);
            themeChoice(
                    innerX + cellWidth + gap,
                    rowTop,
                    cellWidth,
                    "TEXT",
                    UiSkin.textRgb(),
                    colorTarget == 1,
                    hits,
                    () -> colorTarget = 1);
            float sliderTop = rowTop + 21.0F;
            themeSlider(sliderTop, 0, "HUE", hits);
            themeSlider(sliderTop + 21.0F, 1, "SATURATION", hits);
            themeSlider(sliderTop + 42.0F, 2, "BRIGHTNESS", hits);
        }
    }

    private static void themeChoice(
            float x,
            float rowTop,
            float width,
            String label,
            int rgb,
            boolean active,
            List<PanelHit> hits,
            Runnable action) {
        float y = rowTop + 2.5F;
        float height = 16.0F;
        PanelShapes.box(
                x,
                y,
                width,
                height,
                0.0F,
                active ? PanelPalette.BLUE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        PanelShapes.box(
                x + 5.0F,
                y + 3.0F,
                18.0F,
                10.0F,
                2.0F,
                0xFF000000 | rgb & 16777215,
                active ? -1 : PanelPalette.LINE,
                1.0F);
        PanelDraw.text(
                label, x + 29.0F, y + 10.5F, 6.2F, active ? PanelPalette.tone().onAccent() : PanelPalette.BLUE, 0.1F);
        PanelDraw.textRight(
                String.format("%06X", rgb & 16777215),
                x + width - 5.0F,
                y + 10.5F,
                5.2F,
                active ? PanelPalette.tone().onAccent() : PanelPalette.FAINT,
                0.03F);
        hits.add(new PanelHit(x, y, width, height, () -> {
            PanelSounds.switchValue();
            action.run();
        }));
    }

    private static void themeSwatch(float x, float y, int rgb, boolean active) {
        PanelShapes.box(
                x,
                y,
                15.0F,
                9.0F,
                2.0F,
                0xFF000000 | rgb & 16777215,
                active ? PanelPalette.BLUE : PanelPalette.LINE,
                active ? 2.0F : 1.0F);
    }

    private static void syncThemeFields() {
        for (int i = 0; i < 2; i++) {
            syncThemeColor(i);
        }

        themeFieldsSynced = true;
    }

    private static void syncThemeColor(int i) {
        int rgb = i == 0 ? UiSkin.mainRgb() : UiSkin.textRgb();
        themeHue[i] = Hsv.hue(rgb);
        themeSat[i] = Hsv.saturation(rgb);
        themeVal[i] = Hsv.brightness(rgb);
        themeApplied[i] = rgb;
    }

    private static void refreshThemeFields() {
        for (int i = 0; i < 2; i++) {
            int rgb = i == 0 ? UiSkin.mainRgb() : UiSkin.textRgb();
            if (!themeFieldsSynced || rgb != themeApplied[i]) {
                syncThemeColor(i);
            }
        }

        themeFieldsSynced = true;
    }

    public static void resetEditorState() {
        colorOpen = false;
        colorTarget = 0;
        SettingsSliders.draggingSlider = false;
        draggingThemeSlider = -1;
        refreshThemeFields();
    }

    private static void themeSlider(float rowTop, int index, String label, List<PanelHit> hits) {
        int target = colorTarget;
        float ratio;
        String valueText;
        switch (index) {
            case 0:
                ratio = themeHue[target] / 360.0F;
                valueText = String.format("%d°", (int) Math.min(359.0F, Math.round(themeHue[target])));
                break;
            case 1:
                ratio = themeSat[target];
                valueText = String.format("%.0f%%", themeSat[target] * 100.0F);
                break;
            default:
                ratio = themeVal[target];
                valueText = String.format("%.0f%%", themeVal[target] * 100.0F);
        }

        float labelX = 23.0F;
        float labelSize = 6.9F;
        float tracking = 0.08F;
        PanelDraw.text(label, labelX, rowTop + 14.0F, labelSize, PanelPalette.INK2, tracking);
        float valueWidth = Math.max(34.0F, PanelDraw.textWidth(valueText, 6.6F, 0.04F) + 6.0F);
        float right = 345.0F;
        float trackLeft = labelX + Math.max(54.0F, PanelDraw.textWidth(label, labelSize, tracking) + 10.0F);
        float trackWidth = Math.max(40.0F, right - valueWidth - 8.0F - trackLeft);
        float clamped = Math.max(0.0F, Math.min(1.0F, ratio));
        float trackY = rowTop + 10.0F;
        PanelDraw.fill(trackLeft, trackY, trackWidth, 2.0F, PanelPalette.TRACK_SOFT);
        PanelDraw.fill(trackLeft, trackY, trackWidth * clamped, 2.0F, PanelPalette.BLUE);
        PanelShapes.box(
                trackLeft + trackWidth * clamped - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelPalette.BLUE, 1.0F);
        PanelDraw.textRight(valueText, right, rowTop + 14.0F, 6.6F, PanelPalette.INK2, 0.04F);
        float fLeft = trackLeft;
        float fWidth = trackWidth;
        hits.add(new PanelHit(trackLeft - 4.0F, rowTop + 2.0F, trackWidth + 8.0F, 18.0F, () -> {
            draggingThemeSlider = index;
            themeSliderLeft = fLeft;
            themeSliderWidth = fWidth;
            themeDrag(PanelDraw.mouseX());
        }));
    }

    static void themeDrag(float logicalX) {
        if (draggingThemeSlider >= 0 && !(themeSliderWidth <= 0.0F)) {
            float ratio = (float) Math.max(0.0, Math.min(1.0, (logicalX - themeSliderLeft) / themeSliderWidth));
            int target = colorTarget;
            switch (draggingThemeSlider) {
                case 0:
                    themeHue[target] = Math.min(359.9F, ratio * 360.0F);
                    break;
                case 1:
                    themeSat[target] = ratio;
                    break;
                default:
                    themeVal[target] = ratio;
            }

            UiSkin.setHsv(target == 1, themeHue[target], themeSat[target], themeVal[target]);
            themeApplied[target] = target == 1 ? UiSkin.textRgb() : UiSkin.mainRgb();
        }
    }
}
