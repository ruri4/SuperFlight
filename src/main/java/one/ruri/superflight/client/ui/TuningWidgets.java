package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;

final class TuningWidgets {
    static final float COL_A_X = 14.0F;
    static final float COL_B_X = 366.0F;
    static final float COL_W = 340.0F;
    static final float TOP = 57.0F;
    static final float ROW_H = 19.0F;
    static final float HEADER_H = 16.0F;
    static final float PAD_BOTTOM = 5.0F;
    static final float VISIBLE_BOTTOM = 364.0F;
    static final float SCROLLBAR_X = 710.0F;
    static final float SCROLLBAR_W = 4.0F;
    static final float SECTION_GAP = 6.0F;
    private static final float TRACK_TOP = 51.0F;
    private static final float MIN_THUMB_H = 30.0F;
    private static final float TRACK_W = 80.0F;
    private static final float VALUE_W = 54.0F;
    private static final float DEF_W = 22.0F;
    private static float scrollY;
    private static float maxScroll;
    private static boolean scrollDragging;
    private static boolean draggingSlider;
    private static double sliderMin;
    private static double sliderMax;
    private static double sliderPower = 1.0;
    private static float sliderLeft;
    private static float sliderWidth;
    private static DoubleConsumer sliderSetter;

    private TuningWidgets() {}

    static float scrollY() {
        return scrollY;
    }

    static void updateMaxScroll(float contentBottom) {
        maxScroll = Math.max(0.0F, contentBottom - VISIBLE_BOTTOM);
        scrollY = Math.max(0.0F, Math.min(scrollY, maxScroll));
    }

    static void drawScrollbar(List<PanelHit> hits) {
        if (maxScroll <= 0.0F) {
            return;
        }

        float trackH = VISIBLE_BOTTOM - 2.0F - TRACK_TOP;
        float thumbH = Math.max(MIN_THUMB_H, trackH * (trackH / (trackH + maxScroll)));
        float thumbTop = TRACK_TOP + (trackH - thumbH) * (scrollY / maxScroll);
        int track = PanelPalette.tone().scrollTrack();
        int thumb = PanelPalette.tone().scrollThumb();
        PanelDraw.fill(SCROLLBAR_X, TRACK_TOP, SCROLLBAR_W, trackH, track);
        PanelDraw.fill(SCROLLBAR_X, thumbTop, SCROLLBAR_W, thumbH, thumb);
        hits.add(new PanelHit(SCROLLBAR_X - 4.0F, TRACK_TOP, SCROLLBAR_W + 8.0F, trackH, () -> scrollDragging = true));
    }

    static void scrollBy(double delta) {
        if (maxScroll <= 0.0F) {
            return;
        }

        scrollY = Math.max(0.0F, Math.min(maxScroll, scrollY - (float) delta * 24.0F));
    }

    static boolean isScrollDragging() {
        return scrollDragging;
    }

    static void dragScrollTo(float logicalY) {
        if (maxScroll <= 0.0F) {
            return;
        }

        float trackH = VISIBLE_BOTTOM - 2.0F - TRACK_TOP;
        float thumbH = Math.max(MIN_THUMB_H, trackH * (trackH / (trackH + maxScroll)));
        float travel = Math.max(1.0F, trackH - thumbH);
        float ratio = (logicalY - TRACK_TOP - thumbH * 0.5F) / travel;
        scrollY = Math.max(0.0F, Math.min(maxScroll, ratio * maxScroll));
    }

    static void releaseScroll() {
        scrollDragging = false;
    }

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

    static void resetState() {
        scrollY = 0.0F;
        maxScroll = 0.0F;
        scrollDragging = false;
        draggingSlider = false;
        sliderSetter = null;
        SliderInput.cancel();
    }

    static float boxHeight(int rows) {
        return HEADER_H + rows * ROW_H + PAD_BOTTOM;
    }

    static float box(
            float x,
            float top,
            float width,
            float height,
            String title,
            String badge,
            Runnable resetAction,
            List<PanelHit> hits) {
        PanelShapes.box(x, top, width, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
        String heading = title.toUpperCase(Locale.ROOT);
        PanelDraw.text(heading, x + 9.0F, top + 12.0F, 6.2F, PanelPalette.MUTED, 0.26F);
        float ruleLeft = x + 9.0F + PanelDraw.textWidth(heading, 6.2F, 0.26F) + 6.0F;
        float ruleRight;
        if (resetAction != null) {
            float chipX = x + width - 9.0F - 34.0F;
            chip(chipX, top + 3.0F, 34.0F, 11.0F, "RESET", 5.0F, PanelPalette.INK2, resetAction, hits);
            ruleRight = chipX - 6.0F;
        } else if (badge != null && !badge.isEmpty()) {
            PanelDraw.textRight(badge, x + width - 9.0F, top + 11.5F, 5.2F, PanelPalette.WARN, 0.1F);
            ruleRight = x + width - 9.0F - PanelDraw.textWidth(badge, 5.2F, 0.1F) - 6.0F;
        } else {
            ruleRight = x + width - 9.0F;
        }

        PanelShapes.hline(ruleLeft, top + 10.0F, Math.max(0.0F, ruleRight - ruleLeft), PanelPalette.LINE);
        return top + HEADER_H;
    }

    private static void chip(
            float x,
            float y,
            float width,
            float height,
            String text,
            float size,
            int color,
            Runnable action,
            List<PanelHit> hits) {
        PanelShapes.box(x, y, width, height, 2.0F, PanelPalette.SURFACE, PanelPalette.LINE_BLUE, 1.0F);
        PanelDraw.textCenter(text, x + width * 0.5F, PanelDraw.centeredBaseline(y, height, size), size, color, 0.05F);
        hits.add(new PanelHit(x, y, width, height, () -> {
            PanelSounds.switchValue();
            action.run();
            ConfigStore.save();
        }));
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

        float valRight = rightX - DEF_W - 4.0F;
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
        chip(
                rightX - DEF_W,
                rowTop + 3.5F,
                DEF_W,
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

    static void toggleRow(
            float boxX,
            float boxW,
            float rowTop,
            String label,
            ConfigSpec.BooleanValue cfg,
            List<PanelHit> hits,
            boolean editable) {
        boolean on = cfg.get();
        boolean def = cfg.getDefault();
        boolean changed = on != def;
        PanelDraw.text(label, boxX + 9.0F, rowTop + 12.5F, 5.7F, PanelPalette.INK2, 0.05F);
        float rightX = boxX + boxW - 9.0F;
        float switchRight = editable && changed ? rightX - DEF_W - 6.0F : rightX;
        float switchX = switchRight - 24.0F;
        int stateColor = editable
                ? (changed ? PanelPalette.INK2 : (on ? PanelPalette.BLUE_BRIGHT : PanelPalette.MUTED))
                : PanelPalette.MUTED;
        PanelDraw.textRight(on ? "ON" : "OFF", switchX - 6.0F, rowTop + 12.5F, 5.6F, stateColor, 0.12F);
        PanelShapes.box(
                switchX,
                rowTop + 6.0F,
                24.0F,
                12.0F,
                0.0F,
                on ? PanelPalette.BLUE : PanelPalette.SURFACE,
                editable ? PanelPalette.LINE_BLUE : PanelPalette.LINE,
                1.0F);
        PanelDraw.fill(switchX + (on ? 13.0F : 1.0F), rowTop + 7.0F, 8.0F, 10.0F, on ? -1 : PanelPalette.FAINT);
        if (!editable) {
            return;
        }

        hits.add(new PanelHit(boxX + 9.0F, rowTop + 1.0F, switchRight - boxX - 9.0F, 17.0F, () -> {
            PanelSounds.switchValue();
            cfg.set(!on);
            ConfigStore.save();
        }));
        if (changed) {
            chip(rightX - DEF_W, rowTop + 3.5F, DEF_W, 12.0F, "DEF", 4.4F, PanelPalette.BLUE, () -> cfg.set(def), hits);
        }
    }

    static void switchRow(
            float boxX, float boxW, float rowTop, String label, boolean on, Runnable action, List<PanelHit> hits) {
        PanelDraw.text(label, boxX + 9.0F, rowTop + 12.5F, 5.7F, PanelPalette.INK2, 0.05F);
        float switchX = boxX + boxW - 9.0F - 24.0F;
        PanelDraw.textRight(
                on ? "ON" : "OFF",
                switchX - 6.0F,
                rowTop + 12.5F,
                5.6F,
                on ? PanelPalette.BLUE_BRIGHT : PanelPalette.MUTED,
                0.12F);
        PanelShapes.box(
                switchX,
                rowTop + 6.0F,
                24.0F,
                12.0F,
                0.0F,
                on ? PanelPalette.BLUE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        PanelDraw.fill(switchX + (on ? 13.0F : 1.0F), rowTop + 7.0F, 8.0F, 10.0F, on ? -1 : PanelPalette.FAINT);
        hits.add(new PanelHit(boxX + 9.0F, rowTop + 1.0F, boxW - 18.0F, 17.0F, () -> {
            PanelSounds.switchValue();
            action.run();
        }));
    }

    // Ordinal cycles to the next constant in the enum's declaration order.
    @SuppressWarnings("EnumOrdinal")
    static <E extends Enum<E>> void enumRow(
            float boxX,
            float boxW,
            float rowTop,
            String label,
            ConfigSpec.EnumValue<E> cfg,
            Function<E, String> fmt,
            List<PanelHit> hits,
            boolean editable) {
        E current = cfg.get();
        PanelDraw.text(label, boxX + 9.0F, rowTop + 12.5F, 5.7F, PanelPalette.INK2, 0.05F);
        float chipW = 72.0F;
        float chipH = 12.0F;
        float chipX = boxX + boxW - 9.0F - chipW;
        float chipY = rowTop + 3.5F;
        PanelShapes.box(
                chipX,
                chipY,
                chipW,
                chipH,
                2.0F,
                PanelPalette.SURFACE,
                editable ? PanelPalette.LINE_BLUE : PanelPalette.LINE,
                1.0F);
        PanelDraw.textCenter(
                fmt.apply(current),
                chipX + chipW * 0.5F,
                PanelDraw.centeredBaseline(chipY, chipH, 5.0F),
                5.0F,
                editable ? PanelPalette.BLUE_BRIGHT : PanelPalette.MUTED,
                0.05F);
        if (!editable) {
            return;
        }
        hits.add(new PanelHit(chipX, chipY, chipW, chipH, () -> {
            PanelSounds.switchValue();
            E cur = cfg.get();
            E[] values = cfg.enumType().getEnumConstants();
            cfg.set(values[(cur.ordinal() + 1) % values.length]);
            ConfigStore.save();
        }));
    }

    static String fmtMult(double v) {
        return String.format(Locale.ROOT, "%.2fx", v);
    }

    static String fmtKmhS(double v) {
        return v >= 10000.0
                ? String.format(Locale.ROOT, "%.1fk/s", v / 1000.0)
                : String.format(Locale.ROOT, "%.0f/s", v);
    }

    static String fmtNewton(double v) {
        return v >= 10000.0
                ? String.format(Locale.ROOT, "%.1fkN", v / 1000.0)
                : String.format(Locale.ROOT, "%.0f N", v);
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
