package one.ruri.superflight.client.ui.effect;

import java.util.ArrayList;
import java.util.List;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.render.effect.*;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.client.ui.panel.PanelChrome;

/** Effect parameter slider rows and drag state for page three. */
final class EffectParamRows {
    static int draggingRow = -1;
    private static double draggingMin;
    private static double draggingMax;
    private static int draggingComponent;
    private static float draggingLeft;
    private static float draggingWidth;

    private EffectParamRows() {}

    static List<EffectParamRows.Row> rowsFor(String id) {
        List<EffectParamRows.Row> rows = new ArrayList<>(6);
        rows.add(new EffectParamRows.Row(
                "LEFT / RIGHT",
                0,
                EffectOffsetDefaults.componentMin(id, 0),
                EffectOffsetDefaults.componentMax(id, 0),
                "%+.2f"));
        rows.add(new EffectParamRows.Row(
                "FRONT / BACK",
                1,
                EffectOffsetDefaults.componentMin(id, 1),
                EffectOffsetDefaults.componentMax(id, 1),
                "%+.2f"));
        rows.add(new EffectParamRows.Row(
                "UP / DOWN",
                2,
                EffectOffsetDefaults.componentMin(id, 2),
                EffectOffsetDefaults.componentMax(id, 2),
                "%+.2f"));
        if (EffectOffsets.scalable(id)) {
            rows.add(new EffectParamRows.Row(
                    "SIZE",
                    3,
                    EffectOffsetDefaults.componentMin(id, 3),
                    EffectOffsetDefaults.componentMax(id, 3),
                    "%.2f"));
        }

        if (EffectOffsets.lengthAdjustable(id)) {
            rows.add(new EffectParamRows.Row(
                    "LENGTH",
                    4,
                    EffectOffsetDefaults.componentMin(id, 4),
                    EffectOffsetDefaults.componentMax(id, 4),
                    "%.2f"));
        }

        if (EffectOffsets.spacingAdjustable(id)) {
            rows.add(new EffectParamRows.Row(
                    "SPACING",
                    5,
                    EffectOffsetDefaults.componentMin(id, 5),
                    EffectOffsetDefaults.componentMax(id, 5),
                    "%.2f"));
        }

        return rows;
    }

    static void renderParams(List<PanelHit> hits) {
        String id = EffectsPage.selected;
        List<EffectParamRows.Row> rows = rowsFor(id);
        float height = boxHeight(rows.size() + 1);
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.06F, 0.18F), 8.0F)) {
            PanelShapes.box(230.0F, 57.0F, 476.0F, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
            header(230.0F, 57.0F, 476.0F, "PARAMETERS", "LEFT/RIGHT · FRONT/BACK · UP/DOWN");
            float firstTop = 57.0F + boxRowStart();

            for (int i = 0; i < rows.size(); i++) {
                EffectParamRows.Row row = rows.get(i);
                sliderRow(230.0F, 476.0F, firstTop + i * 21.0F, hits, row, id);
            }

            float resetTop = firstTop + rows.size() * 21.0F;
            button(
                    697.0F,
                    resetTop,
                    "RESET EFFECT",
                    hits,
                    () -> {
                        for (int component = 0; component <= 5; component++) {
                            EffectOffsets.setComponent(
                                    id, component, EffectOffsetDefaults.componentDefault(id, component));
                        }

                        EffectOffsetStore.flush();
                        PanelChrome.showHint("Effect placement reset");
                    },
                    88.0F);
            button(599.0F, resetTop, "EDIT", hits, () -> EffectEditScreen.open(EffectsPage.selected), 88.0F);
            PanelDraw.text(
                    "POSITION / SIZE / LENGTH / SPACING", 239.0F, resetTop + 14.0F, 6.2F, PanelPalette.MUTED, 0.06F);
            PanelDraw.popBlock();
        }
    }

    private static void sliderRow(
            float boxX, float boxWidth, float rowTop, List<PanelHit> hits, EffectParamRows.Row row, String id) {
        float labelX = boxX + 9.0F;
        PanelDraw.text(row.label(), labelX, rowTop + 14.0F, 6.9F, PanelPalette.INK2, 0.08F);
        float rightX = boxX + boxWidth - 9.0F;
        double value = EffectOffsets.component(id, row.component());
        double span = Math.max(1.0E-4, row.max() - row.min());
        float ratio = (float) Math.max(0.0, Math.min(1.0, (value - row.min()) / span));
        float valueWidth = 40.0F;
        float chip = 20.0F;
        float trackWidth = 150.0F;
        float trackLeft = rightX - chip - 5.0F - valueWidth - 5.0F - trackWidth;
        float trackY = rowTop + 9.5F;
        PanelDraw.fill(trackLeft, trackY, trackWidth, 2.0F, PanelPalette.TRACK_SOFT);
        PanelDraw.fill(trackLeft, trackY, trackWidth * ratio, 2.0F, PanelPalette.BLUE);
        PanelShapes.box(
                trackLeft + trackWidth * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelPalette.BLUE, 1.0F);
        PanelDraw.textRight(
                String.format(row.format(), value),
                rightX - chip - 5.0F,
                rowTop + 12.5F,
                6.2F,
                PanelPalette.INK2,
                0.04F);
        resetChip(rightX, rowTop, hits, () -> {
            EffectOffsets.setComponent(id, row.component(), EffectOffsetDefaults.componentDefault(id, row.component()));
            EffectOffsetStore.flush();
        });
        float fLeft = trackLeft;
        float fWidth = trackWidth;
        double fMin = row.min();
        double fSpan = span;
        int component = row.component();
        hits.add(new PanelHit(trackLeft - 4.0F, rowTop + 1.0F, trackWidth + 8.0F, 18.0F, () -> {
            draggingRow = component;
            draggingComponent = component;
            draggingMin = fMin;
            draggingMax = fSpan;
            draggingLeft = fLeft;
            draggingWidth = fWidth;
            drag(PanelDraw.mouseX(), id);
        }));
    }

    static void resetChip(float rightX, float rowTop, List<PanelHit> hits, Runnable action) {
        float width = 20.0F;
        float x = rightX - width;
        float y = rowTop + 3.0F;
        boolean hover = PanelDraw.inside(x, y, width, 13.0F);
        PanelShapes.box(
                x,
                y,
                width,
                13.0F,
                2.0F,
                hover ? PanelPalette.PALE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        PanelDraw.textCenter("DEF", x + width * 0.5F, y + 9.0F, 4.6F, PanelPalette.BLUE, 0.02F);
        hits.add(new PanelHit(x, y, width, 13.0F, () -> {
            PanelSounds.switchValue();
            action.run();
        }));
    }

    private static void button(
            float rightX, float rowTop, String label, List<PanelHit> hits, Runnable action, float width) {
        float height = 16.0F;
        float x = rightX - width;
        float y = rowTop + 2.5F;
        boolean hover = PanelDraw.inside(x, y, width, height);
        PanelShapes.box(
                x,
                y,
                width,
                height,
                0.0F,
                hover ? PanelPalette.PALE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        PanelDraw.textCenter(label, x + width * 0.5F, y + 10.5F, 5.8F, PanelPalette.BLUE, 0.08F);
        hits.add(new PanelHit(x, y, width, height, () -> {
            PanelSounds.click();
            action.run();
        }));
    }

    static void header(float x, float top, float width, String label, String right) {
        float pixelSize = 6.2F;
        float tracking = 0.26F;
        PanelDraw.text(label, x + 9.0F, top + 4.0F + 8.0F, pixelSize, PanelPalette.MUTED, tracking);
        float left = x + 9.0F + PanelDraw.textWidth(label, pixelSize, tracking) + 6.0F;
        float rightEdge = x + width - 9.0F;
        if (right != null) {
            PanelDraw.textRight(right, x + width - 9.0F, top + 4.0F + 8.0F, 5.2F, PanelPalette.FAINT, 0.04F);
            rightEdge -= PanelDraw.textWidth(right, 5.2F, 0.04F) + 6.0F;
        }

        if (rightEdge > left) {
            PanelShapes.hline(left, top + 4.0F + 6.0F, rightEdge - left, PanelPalette.LINE);
        }
    }

    static float boxHeight(int rows) {
        return 16.0F + rows * 21.0F + 5.0F;
    }

    static float boxRowStart() {
        return 16.0F;
    }

    static void drag(float logicalX, String id) {
        if (draggingRow >= 0 && !(draggingWidth <= 0.0F)) {
            float ratio = (float) Math.max(0.0, Math.min(1.0, (logicalX - draggingLeft) / draggingWidth));
            double value = draggingMin + ratio * draggingMax;
            EffectOffsets.setComponent(id, draggingComponent, value);
        }
    }

    record Row(String label, int component, double min, double max, String format) {}
}
