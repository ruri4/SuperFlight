package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import java.util.function.Function;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;

final class TuningToggleRows {
    private TuningToggleRows() {}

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
        float switchRight = editable && changed ? rightX - TuningWidgets.DEF_W - 6.0F : rightX;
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
            TuningWidgets.chip(
                    rightX - TuningWidgets.DEF_W,
                    rowTop + 3.5F,
                    TuningWidgets.DEF_W,
                    12.0F,
                    "DEF",
                    4.4F,
                    PanelPalette.BLUE,
                    () -> cfg.set(def),
                    hits);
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
}
