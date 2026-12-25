package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import one.ruri.superflight.client.ui.draw.*;

final class TuningScroll {
    private static final float TRACK_TOP = 51.0F;
    private static final float MIN_THUMB_H = 30.0F;
    private static float scrollY;
    private static float maxScroll;
    private static boolean scrollDragging;

    private TuningScroll() {}

    static float scrollY() {
        return scrollY;
    }

    static void updateMaxScroll(float contentBottom) {
        maxScroll = Math.max(0.0F, contentBottom - TuningWidgets.VISIBLE_BOTTOM);
        scrollY = Math.max(0.0F, Math.min(scrollY, maxScroll));
    }

    static void drawScrollbar(List<PanelHit> hits) {
        if (maxScroll <= 0.0F) {
            return;
        }

        float trackH = TuningWidgets.VISIBLE_BOTTOM - 2.0F - TRACK_TOP;
        float thumbH = Math.max(MIN_THUMB_H, trackH * (trackH / (trackH + maxScroll)));
        float thumbTop = TRACK_TOP + (trackH - thumbH) * (scrollY / maxScroll);
        int track = PanelPalette.tone().scrollTrack();
        int thumb = PanelPalette.tone().scrollThumb();
        PanelDraw.fill(TuningWidgets.SCROLLBAR_X, TRACK_TOP, TuningWidgets.SCROLLBAR_W, trackH, track);
        PanelDraw.fill(TuningWidgets.SCROLLBAR_X, thumbTop, TuningWidgets.SCROLLBAR_W, thumbH, thumb);
        hits.add(new PanelHit(
                TuningWidgets.SCROLLBAR_X - 4.0F,
                TRACK_TOP,
                TuningWidgets.SCROLLBAR_W + 8.0F,
                trackH,
                () -> scrollDragging = true));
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

        float trackH = TuningWidgets.VISIBLE_BOTTOM - 2.0F - TRACK_TOP;
        float thumbH = Math.max(MIN_THUMB_H, trackH * (trackH / (trackH + maxScroll)));
        float travel = Math.max(1.0F, trackH - thumbH);
        float ratio = (logicalY - TRACK_TOP - thumbH * 0.5F) / travel;
        scrollY = Math.max(0.0F, Math.min(maxScroll, ratio * maxScroll));
    }

    static void releaseScroll() {
        scrollDragging = false;
    }

    static void reset() {
        scrollY = 0.0F;
        maxScroll = 0.0F;
        scrollDragging = false;
    }
}
