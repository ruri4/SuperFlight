package one.ruri.superflight.client.ui.settings;

import java.util.List;
import java.util.function.DoubleConsumer;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.config.ConfigStore;

/** Slider widgets and drag state for the settings page. */
public final class SettingsSliders {
    static boolean draggingSlider;
    private static DoubleConsumer draggingSetter;
    private static double draggingMin;
    private static double draggingMax = 1.0;
    private static float sliderLeft;
    private static float sliderWidth;

    private SettingsSliders() {}

    static void slider(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double min,
            double max,
            String valueText,
            DoubleConsumer setter,
            double defaultValue) {
        float rightX = boxX + boxWidth - 9.0F;
        float chip = 26.0F;
        float valueWidth = 40.0F;
        float width = 88.0F;
        float left = rightX - chip - 4.0F - valueWidth - 6.0F - width;
        double span = Math.max(1.0E-4, max - min);
        float ratio = (float) Math.max(0.0, Math.min(1.0, (value - min) / span));
        float trackY = rowTop + 9.5F;
        PanelDraw.fill(left, trackY, width, 2.0F, PanelPalette.TRACK_SOFT);
        PanelDraw.fill(left, trackY, width * ratio, 2.0F, PanelPalette.BLUE);
        PanelShapes.box(left + width * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelPalette.BLUE, 1.0F);
        PanelDraw.textRight(valueText, rightX - chip - 4.0F, rowTop + 12.5F, 6.0F, PanelPalette.INK2, 0.04F);
        float fLeft = left;
        float fWidth = width;
        double fMin = min;
        double fSpan = span;
        hits.add(new PanelHit(left - 4.0F, rowTop + 1.0F, width + 8.0F, 17.0F, () -> {
            draggingSlider = true;
            draggingSetter = setter;
            draggingMin = fMin;
            draggingMax = fSpan;
            sliderLeft = fLeft;
            sliderWidth = fWidth;
            drag(PanelDraw.mouseX());
        }));
        SettingsWidgets.resetChip(rightX, rowTop, hits, () -> {
            draggingSetter = null;
            draggingSlider = false;
            setter.accept(defaultValue);
        });
    }

    public static void thirdPersonVolumeRow(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double max,
            DoubleConsumer setter,
            Runnable preview) {
        volumeRow(boxX, boxWidth, rowTop, hits, key, value, max, setter, preview);
    }

    static void volumeRow(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double max,
            DoubleConsumer setter,
            Runnable preview) {
        sliderWithPreview(
                boxX,
                boxWidth,
                rowTop,
                hits,
                key,
                value,
                0.0,
                max,
                String.format("%.2f", value),
                v -> {
                    setter.accept(v);
                    ConfigStore.save();
                },
                1.0,
                preview);
    }

    private static void sliderWithPreview(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double min,
            double max,
            String valueText,
            DoubleConsumer setter,
            double defaultValue,
            Runnable preview) {
        float labelX = boxX + 9.0F;
        PanelDraw.text(SettingsWidgets.labelName(key), labelX, rowTop + 13.0F, 6.2F, PanelPalette.INK2, 0.06F);
        float rightX = boxX + boxWidth - 9.0F;
        float chip = 22.0F;
        float previewWidth = 24.0F;
        float valueWidth = 34.0F;
        float width = 70.0F;
        float previewX = rightX - chip - 4.0F - previewWidth;
        float valueRight = previewX - 4.0F;
        float left = valueRight - valueWidth - 6.0F - width;
        double span = Math.max(1.0E-4, max - min);
        float ratio = (float) Math.max(0.0, Math.min(1.0, (value - min) / span));
        float trackY = rowTop + 9.5F;
        PanelDraw.fill(left, trackY, width, 2.0F, PanelPalette.TRACK_SOFT);
        PanelDraw.fill(left, trackY, width * ratio, 2.0F, PanelPalette.BLUE);
        PanelShapes.box(left + width * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelPalette.BLUE, 1.0F);
        PanelDraw.textRight(valueText, valueRight, rowTop + 12.5F, 5.6F, PanelPalette.INK2, 0.02F);
        SettingsWidgets.previewMini(previewX, rowTop, hits, preview);
        float fLeft = left;
        float fWidth = width;
        double fMin = min;
        double fSpan = span;
        hits.add(new PanelHit(left - 4.0F, rowTop + 1.0F, width + 8.0F, 17.0F, () -> {
            draggingSlider = true;
            draggingSetter = setter;
            draggingMin = fMin;
            draggingMax = fSpan;
            sliderLeft = fLeft;
            sliderWidth = fWidth;
            drag(PanelDraw.mouseX());
        }));
        SettingsWidgets.resetChip(rightX, rowTop, hits, () -> {
            draggingSetter = null;
            draggingSlider = false;
            setter.accept(defaultValue);
        });
    }

    public static boolean isDraggingSlider() {
        return draggingSlider || ThemeColorBox.draggingThemeSlider >= 0;
    }

    public static void drag(float logicalX) {
        if (ThemeColorBox.draggingThemeSlider >= 0) {
            ThemeColorBox.themeDrag(logicalX);
        } else if (draggingSlider && !(sliderWidth <= 0.0F)) {
            double ratio = Math.max(0.0, Math.min(1.0, (logicalX - sliderLeft) / sliderWidth));
            double value = draggingMin + ratio * draggingMax;
            value = Math.round(value / 0.02) * 0.02;
            if (draggingSetter != null) {
                draggingSetter.accept(value);
                ConfigStore.save();
            }
        }
    }

    public static void release() {
        draggingSlider = false;
        if (ThemeColorBox.draggingThemeSlider >= 0) {
            ThemeColorBox.draggingThemeSlider = -1;
            UiSkin.save();
        }
    }
}
