package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import java.util.Locale;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.client.ui.draw.PanelDraw;
import one.ruri.superflight.client.ui.draw.PanelHit;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.config.client.*;
import one.ruri.superflight.survival.network.SurvivalNetwork;
import one.ruri.superflight.survival.operator.OperatorCheat;
import one.ruri.superflight.survival.operator.OperatorControls;

/** Renders the cheats, chunk skip, radar, and overdrive sections on the tuning page. */
final class TuningSystemBoxes {
    private TuningSystemBoxes() {}

    // Ordinal is the row index and the offset from TOGGLE_CHEAT for the action code.
    @SuppressWarnings("EnumOrdinal")
    static float cheats(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.CHEAT_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.01F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float row = TuningWidgets.box(x, top, w, height, "OPERATOR CHEATS", "UNTIL LOGOUT", null, hits);
        for (OperatorCheat cheat : OperatorCheat.values()) {
            TuningToggleRows.switchRow(
                    x,
                    w,
                    row + cheat.ordinal() * TuningWidgets.ROW_H,
                    cheat.title().toUpperCase(Locale.ROOT),
                    OperatorClientState.cheat(cheat),
                    () -> ClientNetwork.sendToServer(
                            new SurvivalNetwork.Action(OperatorControls.TOGGLE_CHEAT + cheat.ordinal())),
                    hits);
        }
        PanelDraw.popBlock();
        return top + height;
    }

    static float chunkSkip(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.CHUNK_SKIP_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.10F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "CHUNK SKIP",
                null,
                () -> TuningPage.resetAll(
                        ChunkSkipSettings.CHUNK_SKIP_EXIT_SPEED, ChunkSkipSettings.CHUNK_SKIP_EXIT_HOLD_TICKS),
                hits);
        TuningSliders.doubleSlider(
                x,
                w,
                row,
                "SKIP EXIT SPEED",
                ChunkSkipSettings.CHUNK_SKIP_EXIT_SPEED,
                1.0,
                new SliderFormat.Speed("OFF", SliderFormat.KMH),
                hits,
                true);
        TuningSliders.intSlider(
                x,
                w,
                row + step,
                "SKIP EXIT DELAY",
                ChunkSkipSettings.CHUNK_SKIP_EXIT_HOLD_TICKS,
                1.5,
                SliderFormat.SECONDS,
                hits,
                true);
        PanelDraw.popBlock();
        return top + height;
    }

    static float radar(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.RADAR_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.12F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "RADAR HSD",
                null,
                () -> TuningPage.resetAll(
                        RadarSettings.ENABLE_RADAR,
                        RadarSettings.RADAR_ALWAYS_SHOW,
                        RadarSettings.RADAR_CORNER,
                        RadarSettings.RADAR_SIZE,
                        RadarSettings.RADAR_OPACITY,
                        RadarSettings.RADAR_RANGE_SCALE,
                        RadarSettings.RADAR_TERRAIN,
                        RadarSettings.RADAR_BLIPS,
                        RadarSettings.RADAR_COORDINATES,
                        RadarSettings.RADAR_RANGE_LABEL),
                hits);
        TuningToggleRows.toggleRow(x, w, row, "RADAR", RadarSettings.ENABLE_RADAR, hits, true);
        TuningToggleRows.toggleRow(x, w, row + step, "ON GROUND", RadarSettings.RADAR_ALWAYS_SHOW, hits, true);
        TuningToggleRows.enumRow(
                x,
                w,
                row + 2 * step,
                "CORNER",
                RadarSettings.RADAR_CORNER,
                corner -> switch (corner) {
                    case TOP_RIGHT -> "TOP RIGHT";
                    case TOP_LEFT -> "TOP LEFT";
                    case BOTTOM_RIGHT -> "BTM RIGHT";
                    case BOTTOM_LEFT -> "BTM LEFT";
                },
                hits,
                true);
        TuningSliders.intSlider(
                x, w, row + 3 * step, "SIZE", RadarSettings.RADAR_SIZE, 1.0, v -> (int) v + "px", hits, true);
        TuningSliders.doubleSlider(
                x, w, row + 4 * step, "OPACITY", RadarSettings.RADAR_OPACITY, 1.0, SliderFormat.PERCENT, hits, true);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 5 * step,
                "RANGE SCALE",
                RadarSettings.RADAR_RANGE_SCALE,
                1.2,
                v -> String.format(Locale.ROOT, "%.2fx", v),
                hits,
                true);
        TuningToggleRows.toggleRow(x, w, row + 6 * step, "TERRAIN TAWS", RadarSettings.RADAR_TERRAIN, hits, true);
        TuningToggleRows.toggleRow(x, w, row + 7 * step, "PILOT BLIPS", RadarSettings.RADAR_BLIPS, hits, true);
        TuningToggleRows.toggleRow(x, w, row + 8 * step, "COORDINATES", RadarSettings.RADAR_COORDINATES, hits, true);
        TuningToggleRows.toggleRow(x, w, row + 9 * step, "RANGE LABEL", RadarSettings.RADAR_RANGE_LABEL, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }

    static float overdrive(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.OVERDRIVE_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.03F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_B_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        boolean editable = !OperatorClientState.tuningLocked();
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "OVERDRIVE",
                editable ? null : TuningThrustBoxes.LOCKED,
                TuningPage.tuningReset(
                        Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC,
                        Stage3Settings.STAGE3_DURATION,
                        CountdownSettings.STAGE3_COOLDOWN,
                        CountdownSettings.STAGE3_CANCEL_COOLDOWN,
                        PhysicsSettings.COAST_DRAG_MULTIPLIER,
                        PhysicsSettings.AIR_THINNING_BLOCKS,
                        PhysicsSettings.AIR_THINNING_START,
                        PhysicsSettings.AIR_MIN_DENSITY,
                        ChunkSkipSettings.BORDER_DASH),
                hits);
        TuningSliders.doubleSlider(
                x,
                w,
                row,
                "OD ACCEL",
                Stage3Settings.STAGE3_ACCEL_KMH_PER_SEC,
                2.2,
                TuningWidgets::fmtKmhS,
                hits,
                editable);
        TuningSliders.intSlider(
                x,
                w,
                row + step,
                "OD DURATION",
                Stage3Settings.STAGE3_DURATION,
                2.0,
                SliderFormat.SECONDS,
                hits,
                editable);
        TuningSliders.intSlider(
                x,
                w,
                row + 2 * step,
                "OD COOLDOWN",
                CountdownSettings.STAGE3_COOLDOWN,
                2.0,
                SliderFormat.SECONDS,
                hits,
                editable);
        TuningSliders.intSlider(
                x,
                w,
                row + 3 * step,
                "CANCEL COOLDOWN",
                CountdownSettings.STAGE3_CANCEL_COOLDOWN,
                2.0,
                SliderFormat.SECONDS,
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 4 * step,
                "COAST DRAG",
                PhysicsSettings.COAST_DRAG_MULTIPLIER,
                2.0,
                v -> v <= 0.001 ? "OFF" : TuningWidgets.fmtMult(v),
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 5 * step,
                "AIR THINNING",
                PhysicsSettings.AIR_THINNING_BLOCKS,
                2.0,
                v -> v < 0.5 ? "OFF" : fmtBlocks(v),
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 6 * step,
                "THIN AIR STARTS",
                PhysicsSettings.AIR_THINNING_START,
                2.5,
                TuningSystemBoxes::fmtBlocks,
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 7 * step,
                "THINNEST AIR",
                PhysicsSettings.AIR_MIN_DENSITY,
                2.0,
                SliderFormat.PERCENT_FINE,
                hits,
                editable);
        TuningToggleRows.toggleRow(x, w, row + 8 * step, "BORDER DASH", ChunkSkipSettings.BORDER_DASH, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }

    private static String fmtBlocks(double v) {
        return String.format(Locale.ROOT, "%.0f blk", v);
    }
}
