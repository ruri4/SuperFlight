package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import java.util.Locale;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.ui.draw.*;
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
    static final float DEF_W = 22.0F;

    private TuningWidgets() {}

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

    static void chip(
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
}
