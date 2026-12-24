package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.Locale;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.survival.OperatorCheat;
import one.ruri.superflight.survival.OperatorControls;
import one.ruri.superflight.survival.SurvivalNetwork;

/** Renders the cheats, chunk skip, radar, and overdrive sections on the tuning page. */
final class TuningSystemBoxes {
    private TuningSystemBoxes() {}

    static float cheats(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.CHEAT_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.01F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float row = TuningWidgets.box(x, top, w, height, "OPERATOR CHEATS", "UNTIL LOGOUT", null, hits);
        for (OperatorCheat cheat : OperatorCheat.values()) {
            TuningWidgets.switchRow(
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
                () -> TuningPage.resetAll(FxConfig.CHUNK_SKIP_EXIT_SPEED, FxConfig.CHUNK_SKIP_EXIT_HOLD_TICKS),
                hits);
        TuningWidgets.doubleSlider(
                x,
                w,
                row,
                "SKIP EXIT SPEED",
                FxConfig.CHUNK_SKIP_EXIT_SPEED,
                1.0,
                new SliderFormat.Speed("OFF", SliderFormat.KMH),
                hits,
                true);
        TuningWidgets.intSlider(
                x,
                w,
                row + step,
                "SKIP EXIT DELAY",
                FxConfig.CHUNK_SKIP_EXIT_HOLD_TICKS,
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
                        FxConfig.ENABLE_RADAR,
                        FxConfig.RADAR_ALWAYS_SHOW,
                        FxConfig.RADAR_CORNER,
                        FxConfig.RADAR_SIZE,
                        FxConfig.RADAR_OPACITY,
                        FxConfig.RADAR_RANGE_SCALE,
                        FxConfig.RADAR_TERRAIN,
                        FxConfig.RADAR_BLIPS,
                        FxConfig.RADAR_COORDINATES,
                        FxConfig.RADAR_RANGE_LABEL),
                hits);
        TuningWidgets.toggleRow(x, w, row, "RADAR", FxConfig.ENABLE_RADAR, hits, true);
        TuningWidgets.toggleRow(x, w, row + step, "ON GROUND", FxConfig.RADAR_ALWAYS_SHOW, hits, true);
        TuningWidgets.enumRow(
                x,
                w,
                row + 2 * step,
                "CORNER",
                FxConfig.RADAR_CORNER,
                corner -> switch (corner) {
                    case TOP_RIGHT -> "TOP RIGHT";
                    case TOP_LEFT -> "TOP LEFT";
                    case BOTTOM_RIGHT -> "BTM RIGHT";
                    case BOTTOM_LEFT -> "BTM LEFT";
                },
                hits,
                true);
        TuningWidgets.intSlider(
                x, w, row + 3 * step, "SIZE", FxConfig.RADAR_SIZE, 1.0, v -> (int) v + "px", hits, true);
        TuningWidgets.doubleSlider(
                x, w, row + 4 * step, "OPACITY", FxConfig.RADAR_OPACITY, 1.0, SliderFormat.PERCENT, hits, true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "RANGE SCALE",
                FxConfig.RADAR_RANGE_SCALE,
                1.2,
                v -> String.format(Locale.ROOT, "%.2fx", v),
                hits,
                true);
        TuningWidgets.toggleRow(x, w, row + 6 * step, "TERRAIN TAWS", FxConfig.RADAR_TERRAIN, hits, true);
        TuningWidgets.toggleRow(x, w, row + 7 * step, "PILOT BLIPS", FxConfig.RADAR_BLIPS, hits, true);
        TuningWidgets.toggleRow(x, w, row + 8 * step, "COORDINATES", FxConfig.RADAR_COORDINATES, hits, true);
        TuningWidgets.toggleRow(x, w, row + 9 * step, "RANGE LABEL", FxConfig.RADAR_RANGE_LABEL, hits, true);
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
                        FxConfig.STAGE3_ACCEL_KMH_PER_SEC,
                        FxConfig.STAGE3_DURATION,
                        FxConfig.STAGE3_COOLDOWN,
                        FxConfig.STAGE3_CANCEL_COOLDOWN,
                        FxConfig.COAST_DRAG_MULTIPLIER,
                        FxConfig.AIR_THINNING_BLOCKS,
                        FxConfig.AIR_THINNING_START,
                        FxConfig.AIR_MIN_DENSITY,
                        FxConfig.BORDER_DASH),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "OD ACCEL", FxConfig.STAGE3_ACCEL_KMH_PER_SEC, 2.2, TuningWidgets::fmtKmhS, hits, editable);
        TuningWidgets.intSlider(
                x, w, row + step, "OD DURATION", FxConfig.STAGE3_DURATION, 2.0, SliderFormat.SECONDS, hits, editable);
        TuningWidgets.intSlider(
                x,
                w,
                row + 2 * step,
                "OD COOLDOWN",
                FxConfig.STAGE3_COOLDOWN,
                2.0,
                SliderFormat.SECONDS,
                hits,
                editable);
        TuningWidgets.intSlider(
                x,
                w,
                row + 3 * step,
                "CANCEL COOLDOWN",
                FxConfig.STAGE3_CANCEL_COOLDOWN,
                2.0,
                SliderFormat.SECONDS,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "COAST DRAG",
                FxConfig.COAST_DRAG_MULTIPLIER,
                2.0,
                v -> v <= 0.001 ? "OFF" : TuningWidgets.fmtMult(v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "AIR THINNING",
                FxConfig.AIR_THINNING_BLOCKS,
                2.0,
                v -> v < 0.5 ? "OFF" : fmtBlocks(v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 6 * step,
                "THIN AIR STARTS",
                FxConfig.AIR_THINNING_START,
                2.5,
                TuningSystemBoxes::fmtBlocks,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 7 * step,
                "THINNEST AIR",
                FxConfig.AIR_MIN_DENSITY,
                2.0,
                SliderFormat.PERCENT_FINE,
                hits,
                editable);
        TuningWidgets.toggleRow(x, w, row + 8 * step, "BORDER DASH", FxConfig.BORDER_DASH, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }

    private static String fmtBlocks(double v) {
        return String.format(Locale.ROOT, "%.0f blk", v);
    }
}
