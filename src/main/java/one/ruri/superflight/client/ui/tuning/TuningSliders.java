package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import java.util.function.DoubleConsumer;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;

final class TuningSliders {
    private static final float TRACK_W = 80.0F;
    private static final float VALUE_W = 54.0F;
    private static boolean draggingSlider;
    private static double sliderMin;
    private static double sliderMax;
    private static double sliderPower = 1.0;
    private static float sliderLeft;
    private static float sliderWidth;
    private static DoubleConsumer sliderSetter;

    private TuningSliders() {}

    static boolean isDragging() {
        return draggingSlider;
    }

    static void drag(float logicalX) {
        if (!draggingSlider || sliderWidth <= 0.0F || sliderSetter == null) {
            return;
        }

        double t = clamp01((logicalX - sliderLeft) / sliderWidth);
        sliderSetter.accept(sliderMin + Math.pow(t, sliderPower) * (sliderMax - sliderMin));
    }

    static void release() {
        if (draggingSlider) {
            draggingSlider = false;
            sliderSetter = null;
            ConfigStore.save();
        }
    }

    static void reset() {
        draggingSlider = false;
        sliderSetter = null;
    }

    static void doubleSlider(
            float boxX,
            float boxW,
            float rowTop,
            String label,
            ConfigSpec.DoubleValue cfg,
            double power,
            SliderFormat fmt,
            List<PanelHit> hits,
            boolean editable) {
        double def = cfg.getDefault();
        boolean changed = Math.abs(cfg.get() - def) > Math.max(1.0E-5, Math.abs(def) * 1.0E-4);
        sliderRow(
                boxX,
                boxW,
                rowTop,
                label,
                def,
                power,
                changed,
                new SliderInput.Target(cfg, fmt, cfg.min(), cfg.max(), cfg::get, cfg::set),
                hits,
                editable);
    }

    static void intSlider(
            float boxX,
            float boxW,
            float rowTop,
            String label,
            ConfigSpec.IntValue cfg,
            double power,
            SliderFormat fmt,
            List<PanelHit> hits,
            boolean editable) {
        int def = cfg.getDefault();
        sliderRow(
                boxX,
                boxW,
                rowTop,
                label,
                def,
                power,
                cfg.get() != def,
                new SliderInput.Target(cfg, fmt, cfg.min(), cfg.max(), cfg::get, v -> cfg.set((int) Math.round(v))),
                hits,
                editable);
    }

    private static void sliderRow(
            float boxX,
            float boxW,
            float rowTop,
            String label,
            double def,
            double power,
            boolean changed,
            SliderInput.Target target,
            List<PanelHit> hits,
            boolean editable) {
        PanelDraw.text(label, boxX + 9.0F, rowTop + 12.5F, 5.7F, PanelPalette.INK2, 0.05F);
        float rightX = boxX + boxW - 9.0F;
        double value = target.getter().getAsDouble();
        String valueText = target.format().show(value);
        if (!editable) {
            PanelDraw.textRight(valueText, rightX, rowTop + 12.5F, 6.0F, PanelPalette.MUTED, 0.04F);
            if (SliderInput.isEditing(target.id())) {
                SliderInput.cancel();
            }
            return;
        }

        float valRight = rightX - TuningWidgets.DEF_W - 4.0F;
        drawTrack(
                valRight - VALUE_W - 6.0F - TRACK_W,
                rowTop,
                value,
                target.min(),
                target.max(),
                power,
                target.setter(),
                hits);
        drawValue(valRight, rowTop, valueText, changed ? PanelPalette.BLUE_BRIGHT : PanelPalette.INK2, target, hits);
        TuningWidgets.chip(
                rightX - TuningWidgets.DEF_W,
                rowTop + 3.5F,
                TuningWidgets.DEF_W,
                12.0F,
                "DEF",
                4.4F,
                PanelPalette.BLUE,
                () -> target.setter().accept(def),
                hits);
    }

    private static void drawValue(
            float right, float rowTop, String text, int color, SliderInput.Target target, List<PanelHit> hits) {
        if (SliderInput.isEditing(target.id())) {
            SliderInput.draw(right, rowTop, VALUE_W);
        } else {
            float width = PanelDraw.textWidth(text, 6.0F, 0.04F);
            PanelDraw.textRight(text, right, rowTop + 12.5F, 6.0F, color, 0.04F);
            PanelShapes.hline(right - width, rowTop + 14.5F, width, PanelPalette.LINE_BLUE);
        }
        hits.add(new PanelHit(right - VALUE_W, rowTop + 1.0F, VALUE_W, 17.0F, () -> SliderInput.begin(target)));
    }

    private static void drawTrack(
            float left,
            float rowTop,
            double value,
            double min,
            double max,
            double power,
            DoubleConsumer setter,
            List<PanelHit> hits) {
        double span = max - min;
        double norm = span > 0.0 ? clamp01((value - min) / span) : 0.0;
        double shaped = power > 1.0 ? Math.pow(norm, 1.0 / power) : norm;
        float ratio = (float) shaped;
        float trackY = rowTop + 9.5F;
        PanelDraw.fill(left, trackY, TRACK_W, 2.0F, PanelPalette.TRACK_SOFT);
        PanelDraw.fill(left, trackY, TRACK_W * ratio, 2.0F, PanelPalette.BLUE);
        PanelShapes.box(left + TRACK_W * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelPalette.BLUE, 1.0F);
        hits.add(new PanelHit(left - 4.0F, rowTop + 1.0F, TRACK_W + 8.0F, 17.0F, () -> {
            draggingSlider = true;
            sliderMin = min;
            sliderMax = max;
            sliderPower = power;
            sliderLeft = left;
            sliderWidth = TRACK_W;
            sliderSetter = setter;
            drag(PanelDraw.mouseX());
        }));
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
