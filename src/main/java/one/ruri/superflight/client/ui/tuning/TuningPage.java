package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.client.ui.draw.PanelDraw;
import one.ruri.superflight.client.ui.draw.PanelHit;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.survival.OperatorCheat;

public final class TuningPage {
    private static final float VISIBLE_TOP = 49.0F;
    private static final float VISIBLE_BOTTOM = 364.0F;
    static final int SPEED_ROWS = 9;
    static final int PHYSICS_ROWS = 7;
    static final int HOVER_ROWS = 5;
    static final int OVERDRIVE_ROWS = 9;
    static final int HANDLING_ROWS = 6;
    static final int CAMERA_ROWS = 6;
    static final int SURVIVAL_ROWS = 8;
    static final int CHUNK_SKIP_ROWS = 2;
    static final int RADAR_ROWS = 10;
    static final int HORIZON_ROWS = 9;
    static final int CHEAT_ROWS = OperatorCheat.values().length;

    private TuningPage() {}

    public static void render(GuiGraphicsExtractor graphics, List<PanelHit> hits) {
        float leftBottom = OperatorClientState.operator()
                ? columnBottom(CHEAT_ROWS, SPEED_ROWS, PHYSICS_ROWS, HOVER_ROWS, CHUNK_SKIP_ROWS, RADAR_ROWS)
                : columnBottom(SPEED_ROWS, PHYSICS_ROWS, HOVER_ROWS, CHUNK_SKIP_ROWS, RADAR_ROWS);
        float contentBottom = Math.max(
                        leftBottom,
                        columnBottom(OVERDRIVE_ROWS, HANDLING_ROWS, CAMERA_ROWS, HORIZON_ROWS, SURVIVAL_ROWS))
                + 6.0F;
        TuningScroll.updateMaxScroll(contentBottom);
        int hitStart = hits.size();
        float sy = TuningScroll.scrollY();
        graphics.enableScissor(
                (int) Math.floor(PanelDraw.sx(0.0F)), (int) Math.floor(PanelDraw.sy(VISIBLE_TOP)),
                (int) Math.ceil(PanelDraw.sx(720.0F)), (int) Math.ceil(PanelDraw.sy(VISIBLE_BOTTOM)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, -sy * PanelDraw.scale());

        try {
            renderLeft(hits);
            renderRight(hits);
        } finally {
            graphics.pose().popMatrix();
            graphics.disableScissor();
        }

        cropHits(hits, hitStart, sy);
        TuningScroll.drawScrollbar(hits);
    }

    private static float columnBottom(int... rows) {
        float bottom = TuningWidgets.TOP;
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) {
                bottom += TuningWidgets.SECTION_GAP;
            }

            bottom += TuningWidgets.boxHeight(rows[i]);
        }

        return bottom;
    }

    private static void renderLeft(List<PanelHit> hits) {
        float top = TuningWidgets.TOP;
        if (OperatorClientState.operator()) {
            top = TuningSystemBoxes.cheats(hits, top) + TuningWidgets.SECTION_GAP;
        }
        top = TuningThrustBoxes.speedStages(hits, top) + TuningWidgets.SECTION_GAP;
        top = TuningThrustBoxes.thrustPhysics(hits, top) + TuningWidgets.SECTION_GAP;
        top = TuningThrustBoxes.hoverLaunch(hits, top) + TuningWidgets.SECTION_GAP;
        top = TuningSystemBoxes.chunkSkip(hits, top) + TuningWidgets.SECTION_GAP;
        TuningSystemBoxes.radar(hits, top);
    }

    private static void renderRight(List<PanelHit> hits) {
        float top = TuningWidgets.TOP;
        top = TuningSystemBoxes.overdrive(hits, top) + TuningWidgets.SECTION_GAP;
        top = TuningHandlingBoxes.handlingBrakes(hits, top) + TuningWidgets.SECTION_GAP;
        top = TuningHandlingBoxes.cameraFov(hits, top) + TuningWidgets.SECTION_GAP;
        top = TuningHandlingBoxes.horizon(hits, top) + TuningWidgets.SECTION_GAP;
        TuningSurvivalBox.survival(hits, top);
    }

    static Runnable tuningReset(ConfigSpec.ConfigValue<?>... values) {
        return OperatorClientState.tuningLocked() ? null : () -> resetAll(values);
    }

    private static void cropHits(List<PanelHit> hits, int hitStart, float sy) {
        int write = hitStart;

        for (int i = hitStart; i < hits.size(); i++) {
            PanelHit hit = hits.get(i);
            float y = hit.y() - sy;
            if (y + hit.height() <= VISIBLE_TOP || y >= VISIBLE_BOTTOM) {
                continue;
            }

            hits.set(write++, new PanelHit(hit.x(), y, hit.width(), hit.height(), hit.action()));
        }

        while (hits.size() > write) {
            hits.remove(hits.size() - 1);
        }
    }

    static void resetAll(ConfigSpec.ConfigValue<?>... values) {
        for (ConfigSpec.ConfigValue<?> value : values) {
            resetOne(value);
        }
    }

    private static <T> void resetOne(ConfigSpec.ConfigValue<T> cfg) {
        cfg.set(cfg.getDefault());
    }

    public static void scrollBy(double delta) {
        TuningScroll.scrollBy(delta);
    }

    public static boolean isScrollDragging() {
        return TuningScroll.isScrollDragging();
    }

    public static void dragScrollTo(float logicalY) {
        TuningScroll.dragScrollTo(logicalY);
    }

    public static void releaseScroll() {
        TuningScroll.releaseScroll();
    }

    public static boolean isDragging() {
        return TuningSliders.isDragging();
    }

    public static void drag(float logicalX) {
        TuningSliders.drag(logicalX);
    }

    public static void release() {
        TuningSliders.release();
    }

    public static void resetState() {
        TuningScroll.reset();
        TuningSliders.reset();
        SliderInput.cancel();
    }
}
